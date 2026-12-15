package com.studia.aplikacja_trenerska.workout.service;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studia.aplikacja_trenerska.workout.dto.AssessmentGoal;
import com.studia.aplikacja_trenerska.workout.dto.ExerciseGuideResponse;
import com.studia.aplikacja_trenerska.workout.dto.ExerciseResponse;
import com.studia.aplikacja_trenerska.workout.dto.PlanAssessmentResponse;
import com.studia.aplikacja_trenerska.workout.dto.PlanAssessmentResponse.Component;
import com.studia.aplikacja_trenerska.workout.dto.PlanAssessmentResponse.DayLoad;
import com.studia.aplikacja_trenerska.workout.dto.PlanAssessmentResponse.Finding;
import com.studia.aplikacja_trenerska.workout.dto.PlanAssessmentResponse.GroupLoad;
import com.studia.aplikacja_trenerska.workout.dto.PlanAssessmentResponse.MovementBalance;
import com.studia.aplikacja_trenerska.workout.dto.PlanAssessmentResponse.Severity;
import com.studia.aplikacja_trenerska.workout.dto.PlanAssessmentResponse.Totals;
import com.studia.aplikacja_trenerska.workout.dto.WorkoutPlanResponse;
import com.studia.aplikacja_trenerska.workout.entity.MovementPattern;
import com.studia.aplikacja_trenerska.workout.entity.MuscleGroup;
import com.studia.aplikacja_trenerska.workout.mapper.ExerciseMapper;
import com.studia.aplikacja_trenerska.workout.repository.ExerciseRepository;

/** A reproducible structural comparison of one saved plan cycle. Never writes or changes the plan. */
@Service
@Transactional(readOnly = true)
public class PlanAssessmentService {
    private static final BigDecimal MAX_LOG_WEIGHT = new BigDecimal("2000");
    private static final Set<MovementPattern> PUSH = EnumSet.of(MovementPattern.HORIZONTAL_PUSH, MovementPattern.VERTICAL_PUSH);
    private static final Set<MovementPattern> PULL = EnumSet.of(MovementPattern.HORIZONTAL_PULL, MovementPattern.VERTICAL_PULL);
    private static final List<Area> AREAS = List.of(
            new Area("CHEST", "klatka piersiowa", EnumSet.of(MuscleGroup.CHEST)),
            new Area("BACK", "plecy", EnumSet.of(MuscleGroup.BACK)),
            new Area("SHOULDERS", "barki", EnumSet.of(MuscleGroup.SHOULDERS)),
            new Area("ARMS", "ramiona i przedramiona", EnumSet.of(MuscleGroup.BICEPS, MuscleGroup.TRICEPS, MuscleGroup.FOREARMS)),
            new Area("LEGS", "nogi", EnumSet.of(MuscleGroup.QUADRICEPS, MuscleGroup.HAMSTRINGS, MuscleGroup.CALVES)),
            new Area("HIPS", "pośladki", EnumSet.of(MuscleGroup.GLUTES)),
            new Area("CORE", "tułów", EnumSet.of(MuscleGroup.CORE)));

    private final WorkoutPlanService plans;
    private final ExerciseRepository catalog;
    private final ExerciseMapper mapper;

    public PlanAssessmentService(WorkoutPlanService plans, ExerciseRepository catalog, ExerciseMapper mapper) {
        this.plans = plans;
        this.catalog = catalog;
        this.mapper = mapper;
    }

    public PlanAssessmentResponse assess(String email, Long id, AssessmentGoal goal) {
        // Resolve ownership before consulting the shared catalog, even for ADMIN/TRAINER.
        WorkoutPlanResponse plan = plans.get(email, id);
        var candidates = catalog.findAll().stream().map(mapper::toResponse)
                .filter(exercise -> exercise.guide() != null)
                .sorted(Comparator.comparing((ExerciseResponse exercise) -> exercise.guide().key()).thenComparing(ExerciseResponse::id))
                .toList();
        return evaluate(plan, goal, candidates);
    }

    PlanAssessmentResponse evaluate(WorkoutPlanResponse plan, AssessmentGoal goal, List<ExerciseResponse> candidates) {
        List<DayLoad> days = new ArrayList<>();
        List<Finding> findings = new ArrayList<>();
        Map<MuscleGroup, GroupCounter> groups = new EnumMap<>(MuscleGroup.class);
        for (MuscleGroup group : MuscleGroup.values()) groups.put(group, new GroupCounter());
        Set<Long> exerciseIds = new LinkedHashSet<>();
        Set<Long> unknownGuides = new LinkedHashSet<>();
        Set<Long> fullBodyIds = new LinkedHashSet<>();
        long totalSets = 0, pushSets = 0, pullSets = 0, otherSets = 0, unknownSets = 0;
        BigInteger totalReps = BigInteger.ZERO;
        BigDecimal totalVolume = BigDecimal.ZERO;
        int entryCount = 0, matchingSets = 0, matchingReps = 0, recordableEntries = 0;

        for (var day : plan.days()) {
            long daySets = 0;
            BigInteger dayReps = BigInteger.ZERO;
            BigDecimal dayVolume = BigDecimal.ZERO;
            Map<Long, Long> setsByExercise = new LinkedHashMap<>();
            Map<Prescription, Integer> prescriptions = new LinkedHashMap<>();
            for (var entry : day.exercises()) setsByExercise.merge(entry.exercise().id(), (long) entry.sets(), Long::sum);
            List<Long> tooManySets = setsByExercise.entrySet().stream().filter(entry -> entry.getValue() > 100)
                    .map(Map.Entry::getKey).toList();
            List<Long> badReps = new ArrayList<>(), badSets = new ArrayList<>(), unloggableReps = new ArrayList<>(), unloggableWeight = new ArrayList<>();
            List<Long> latePriorityMovements = new ArrayList<>();
            int precedingIsolations = 0;
            for (var entry : day.exercises()) {
                ExerciseResponse exercise = entry.exercise();
                exerciseIds.add(exercise.id());
                entryCount++;
                daySets += entry.sets();
                // Both inputs are positive ints, but even three valid entries can exceed a long in aggregate.
                BigInteger repetitions = BigInteger.valueOf(entry.sets()).multiply(BigInteger.valueOf(entry.reps()));
                dayReps = dayReps.add(repetitions);
                dayVolume = dayVolume.add(new BigDecimal(repetitions).multiply(entry.weight()));
                GroupCounter counter = groups.get(exercise.muscleGroup());
                counter.sets += entry.sets();
                counter.days.add(day.dayIndex());
                counter.entries++;
                ExerciseGuideResponse guide = exercise.guide();
                prescriptions.merge(new Prescription(exercise.id(), entry.reps(), entry.weight().stripTrailingZeros()), 1, Integer::sum);
                if (goal == AssessmentGoal.STRENGTH && guide != null) {
                    if (guide.compound() && precedingIsolations >= 2) latePriorityMovements.add(exercise.id());
                    if (!guide.compound()) precedingIsolations++;
                }
                if (guide == null) {
                    unknownSets += entry.sets();
                    unknownGuides.add(exercise.id());
                } else if (isPush(guide)) pushSets += entry.sets();
                else if (isPull(guide)) pullSets += entry.sets();
                else otherSets += entry.sets();
                if (exercise.muscleGroup() == MuscleGroup.FULL_BODY) fullBodyIds.add(exercise.id());
                if (entry.sets() >= goal.minSets() && entry.sets() <= goal.maxSets()) matchingSets++;
                else badSets.add(exercise.id());
                AssessmentGoal repetitionProfile = repetitionProfile(goal, guide);
                if (entry.reps() >= repetitionProfile.minReps() && entry.reps() <= repetitionProfile.maxReps()) matchingReps++;
                else badReps.add(exercise.id());
                if (entry.reps() > 1000) unloggableReps.add(exercise.id());
                if (entry.weight().compareTo(MAX_LOG_WEIGHT) > 0) unloggableWeight.add(exercise.id());
            }
            for (var entry : day.exercises()) {
                if (daySets <= 500 && setsByExercise.get(entry.exercise().id()) <= 100
                        && entry.reps() <= 1000 && entry.weight().compareTo(MAX_LOG_WEIGHT) <= 0) recordableEntries++;
            }
            totalSets += daySets;
            totalReps = totalReps.add(dayReps);
            totalVolume = totalVolume.add(dayVolume);
            days.add(new DayLoad(day.id(), day.dayIndex(), day.name(), day.exercises().size(), daySets, dayReps, scale(dayVolume)));
            if (!tooManySets.isEmpty()) findings.add(finding("LOG_EXERCISE_SETS_EXCEEDED", Severity.WARNING,
                    "Za dużo serii jednego ćwiczenia do zapisu", "Zmniejsz liczbę serii lub podziel dzień na osobne treningi. Powtórzone wpisy tego samego ćwiczenia sumujemy.",
                    tooManySets.stream().map(exerciseId -> day.exercises().stream().filter(entry -> entry.exercise().id().equals(exerciseId))
                            .findFirst().orElseThrow().exercise().name() + ": " + setsByExercise.get(exerciseId)).collect(java.util.stream.Collectors.joining(", ")),
                    "Do 100 serii jednego ćwiczenia w zapisie treningu", day.id(), tooManySets, List.of()));
            if (daySets > 500) findings.add(finding("LOG_DAY_SETS_EXCEEDED", Severity.WARNING,
                    "Dzień przekracza limit zapisu treningu", "Podziel ten dzień na mniejsze jednostki albo usuń nadmiarowe serie.",
                    Long.toString(daySets), "Do 500 serii w jednym zapisie treningu", day.id(), ids(day.exercises()), List.of()));
            if (!unloggableReps.isEmpty()) findings.add(finding("LOG_REPS_EXCEEDED", Severity.WARNING,
                    "Powtórzenia przekraczają limit dziennika", "Popraw liczbę powtórzeń przed wykonaniem treningu.",
                    "Wpisy z ponad 1000 powtórzeń: " + unloggableReps.size(), "1–1000 powtórzeń w serii", day.id(), unloggableReps, List.of()));
            if (!unloggableWeight.isEmpty()) findings.add(finding("LOG_WEIGHT_EXCEEDED", Severity.WARNING,
                    "Ciężar przekracza limit dziennika", "Sprawdź jednostkę i wartość ciężaru w planie.",
                    "Wpisy z ciężarem ponad 2000 kg: " + unloggableWeight.size(), "0–2000 kg", day.id(), unloggableWeight, List.of()));
            if (!badSets.isEmpty()) findings.add(finding("GOAL_SETS_OUTSIDE_RANGE", Severity.SUGGESTION,
                    "Porównaj liczbę serii z wybranym profilem", "Rozważ dostosowanie tych wpisów do zakresu profilu lub zachowaj świadomy wyjątek dla celu planu. To umowny zakres aplikacji, nie indywidualne zalecenie.",
                    "Wpisy poza zakresem: " + badSets.size(), goal.minSets() + "–" + goal.maxSets() + " serii na wpis", day.id(), badSets, List.of()));
            if (!badReps.isEmpty()) findings.add(finding("GOAL_REPS_OUTSIDE_RANGE", Severity.SUGGESTION,
                    "Porównaj powtórzenia z wybranym profilem", "Rozważ zmianę zakresu powtórzeń albo wybierz profil zgodny z intencją planu. Sam zakres nie opisuje wysiłku ani skuteczności treningu.",
                    "Wpisy poza zakresem: " + badReps.size(), repetitionTarget(goal), day.id(), badReps, List.of()));
            if (!latePriorityMovements.isEmpty()) findings.add(finding("STRENGTH_PRIORITY_ORDER", Severity.SUGGESTION,
                    "Rozważ wcześniejsze miejsce ruchu głównego", "Jeśli te ćwiczenia są priorytetem siłowym, rozważ wykonanie ich wcześniej. Występują po co najmniej dwóch wpisach izolowanych. Celowa kolejność akcesoriów może być uzasadniona; nie zmieniamy planu ani punktacji.",
                    "Ćwiczenia wielostawowe po co najmniej 2 izolacjach: " + latePriorityMovements.stream().distinct().count(),
                    "Ruch priorytetowy wcześniej, jeśli odpowiada to celowi sesji", day.id(), latePriorityMovements, List.of()));
            List<Long> duplicatePrescriptions = prescriptions.entrySet().stream().filter(entry -> entry.getValue() > 1)
                    .map(entry -> entry.getKey().exerciseId()).distinct().toList();
            if (!duplicatePrescriptions.isEmpty()) findings.add(finding("DUPLICATE_PRESCRIPTION", Severity.SUGGESTION,
                    "Sprawdź powtórzone wpisy ćwiczenia", "To samo ćwiczenie ma w tym dniu oddzielne wpisy o identycznych powtórzeniach i ciężarze. Rozważ połączenie ich serii, jeśli to niezamierzone powielenie. Jeśli rozdzielasz rozgrzewkę lub bloki, możesz zachować wpisy. Nie obniżamy za to punktów.",
                    "Ćwiczenia z powtórzonym przepisem: " + duplicatePrescriptions.size(),
                    "Scal tylko niezamierzone duplikaty; zachowaj celowy podział", day.id(), duplicatePrescriptions, List.of()));
        }

        int covered = 0;
        for (Area area : AREAS) {
            boolean present = area.groups.stream().anyMatch(group -> groups.get(group).sets > 0);
            if (present) covered++;
            else findings.add(finding("MISSING_AREA_" + area.code, Severity.SUGGESTION, "Brak głównej grupy: " + area.title,
                    "Jeśli to plan całego ciała, rozważ dodanie ćwiczenia na ten obszar. Uwzględniamy wyłącznie główną grupę z katalogu; praca pomocnicza innych mięśni nie jest policzona.",
                    "0 serii przypisanych do tego obszaru", "Co najmniej jeden wpis na obszar w cyklu planu", null, List.of(),
                    suggestions(candidates, exercise -> area.groups.contains(exercise.muscleGroup()), exerciseIds)));
        }
        long comparedSets = pushSets + pullSets;
        int balanceScore = comparedSets == 0 ? 25 : roundedFraction(25, Math.min(pushSets, pullSets), Math.max(pushSets, pullSets));
        if (comparedSets == 0) {
            findings.add(finding("NO_COMPARABLE_PUSH_PULL", Severity.INFO, "Brak porównywalnych ruchów push/pull",
                    "Ten składnik jest neutralny. Balans porównuje tylko opisane wielostawowe ruchy przyciągania i wyciskania górnej części ciała; izolacje i ruchy całego ciała są osobno.",
                    "0 rozpoznanych serii push/pull", "Brak wymaganego stosunku dla planu bez takich ruchów", null, List.of(), List.of()));
        } else if (Math.min(pushSets, pullSets) * 2 < Math.max(pushSets, pullSets)) {
            boolean missingPull = pullSets < pushSets;
            findings.add(finding("PUSH_PULL_IMBALANCE", Severity.SUGGESTION, "Przewaga jednego kierunku ruchu",
                    "Dla ogólnego planu górnej części ciała porównaj serie przyciągania i wyciskania. Rozważ dodanie ruchu w mniej reprezentowanym kierunku lub redukcję nadmiarowych serii; proporcja jest heurystyką aplikacji.",
                    "Push: " + pushSets + ", pull: " + pullSets, "Porównanie punktowe dąży do 1:1; sugestia poniżej 1:2", null, List.of(),
                    suggestions(candidates, exercise -> missingPull ? isPull(exercise.guide()) : isPush(exercise.guide()), exerciseIds)));
        }
        if (!unknownGuides.isEmpty()) findings.add(finding("UNKNOWN_MOVEMENT_METADATA", Severity.INFO,
                "Brakuje opisu ruchu części ćwiczeń", "Dla tych ćwiczeń znamy główną grupę, ale nie przypisujemy ruchu push/pull na podstawie nazwy. Balans obejmuje tylko rozpoznaną część planu.",
                "Serie bez metadanych: " + unknownSets, "Przejrzane metadane ćwiczenia", null, new ArrayList<>(unknownGuides), List.of()));
        if (!fullBodyIds.isEmpty()) findings.add(finding("FULL_BODY_COUNTED_SEPARATELY", Severity.INFO,
                "Ćwiczenia całego ciała są liczone osobno", "Kategoria FULL_BODY nie uzupełnia automatycznie każdego obszaru mięśniowego. Zobacz te ćwiczenia podczas interpretacji brakujących obszarów.",
                "Serie FULL_BODY: " + groups.get(MuscleGroup.FULL_BODY).sets, "Główna grupa katalogowa, bez domyślnych grup pomocniczych", null, new ArrayList<>(fullBodyIds), List.of()));

        int coverageScore = covered * 5;
        int prescriptionScore = roundedFraction(25, matchingSets + matchingReps, (long) entryCount * 2);
        int recordabilityScore = roundedFraction(15, recordableEntries, entryCount);
        List<Component> components = List.of(
                new Component("COVERAGE", "Pokrycie głównych obszarów", coverageScore, 35,
                        covered + " z 7 obszarów ma co najmniej jeden wpis. Po 5 punktów za obszar; liczymy główną grupę, nie mięśnie pomocnicze."),
                new Component("PUSH_PULL", "Porównanie push/pull", balanceScore, 25,
                        comparedSets == 0 ? "Brak porównywalnych ruchów: 25 punktów neutralnych. Sprawdź pokrycie i dostępność metadanych."
                                : "25 × mniejsza / większa liczba rozpoznanych wielostawowych serii push i pull. Inne ruchy nie zmieniają tego składnika."),
                new Component("PRESCRIPTION", "Serie i powtórzenia profilu", prescriptionScore, 25,
                        "Połowa wyniku za serie " + goal.minSets() + "–" + goal.maxSets() + ", połowa za powtórzenia: " + repetitionTarget(goal)
                                + ". Każdy wpis ma równą wagę. Zakresy profilu są umownymi progami aplikacji."),
                new Component("RECORDABILITY", "Zgodność z dziennikiem", recordabilityScore, 15,
                        recordableEntries + " z " + entryCount + " wpisów mieści się w limitach: 100 serii/ćwiczenie, 500 serii/dzień, 1000 powtórzeń i 2000 kg."));
        int score = coverageScore + balanceScore + prescriptionScore + recordabilityScore;
        List<GroupLoad> loads = groups.entrySet().stream().map(entry -> new GroupLoad(entry.getKey(), entry.getValue().sets,
                entry.getValue().days.size(), entry.getValue().entries)).toList();
        return new PlanAssessmentResponse("1.0", goal, "PLAN_CYCLE", score, 100,
                "Wynik opisuje strukturę jednego pełnego cyklu planu według reguł aplikacji. Sprawdź składniki i sugestie w kontekście swojego celu.",
                List.of("Każdy zapisany dzień oceniamy raz. Dni planu nie są tygodniem; nie wyliczamy objętości tygodniowej ani regeneracji.",
                        "Wynik 0–100 i progi profili są heurystyką aplikacji. Nie mierzą skuteczności, bezpieczeństwa ani dopasowania do konkretnej osoby.",
                        "Pokrycie i liczba serii dotyczą głównych grup z katalogu. FULL_BODY pozostaje osobno; mięśnie pomocnicze nie są dopisywane.",
                        "Nie znamy wysiłku, tempa, przerw, stażu ani masy ciała. 0 kg oznacza brak dodatkowego obciążenia i nie obniża wyniku.",
                        "Objętość zewnętrzna to suma serie × powtórzenia × dodatkowy ciężar w kg; nie porównuje wysiłku różnych ćwiczeń."),
                new Totals(days.size(), entryCount, exerciseIds.size(), totalSets, totalReps, scale(totalVolume)), components,
                loads, List.copyOf(days), new MovementBalance(pushSets, pullSets, otherSets, unknownSets), List.copyOf(findings));
    }

    private static boolean isPush(ExerciseGuideResponse guide) { return guide.compound() && PUSH.contains(guide.movementPattern()); }
    private static boolean isPull(ExerciseGuideResponse guide) { return guide.compound() && PULL.contains(guide.movementPattern()); }

    private static AssessmentGoal repetitionProfile(AssessmentGoal goal, ExerciseGuideResponse guide) {
        return goal == AssessmentGoal.STRENGTH && (guide == null || !guide.compound()) ? AssessmentGoal.GENERAL_FITNESS : goal;
    }

    private static String repetitionTarget(AssessmentGoal goal) {
        return goal == AssessmentGoal.STRENGTH
                ? "Wielostawowe ze znanym poradnikiem: 1–6; izolacje i brak poradnika: 6–20 powtórzeń na serię"
                : goal.minReps() + "–" + goal.maxReps() + " powtórzeń na serię";
    }

    private static List<ExerciseResponse> suggestions(List<ExerciseResponse> candidates, Predicate<ExerciseResponse> matches, Set<Long> existing) {
        // Offer at most three real DB entries with reviewed metadata, preferring exercises absent from the plan.
        return candidates.stream().filter(matches).sorted(Comparator.comparing((ExerciseResponse exercise) -> existing.contains(exercise.id()))
                .thenComparing(exercise -> exercise.guide().key()).thenComparing(ExerciseResponse::id)).limit(3).toList();
    }

    private static List<Long> ids(List<WorkoutPlanResponse.Entry> entries) { return entries.stream().map(entry -> entry.exercise().id()).distinct().toList(); }

    private static Finding finding(String code, Severity severity, String title, String description, String observed,
            String target, Long dayId, List<Long> ids, List<ExerciseResponse> suggestions) {
        return new Finding(code, severity, title, description, observed, target, dayId, ids.stream().distinct().toList(), List.copyOf(suggestions));
    }

    private static int roundedFraction(int maximum, long numerator, long denominator) {
        if (denominator == 0) return 0;
        return BigDecimal.valueOf(numerator).multiply(BigDecimal.valueOf(maximum))
                .divide(BigDecimal.valueOf(denominator), 0, RoundingMode.HALF_UP).intValueExact();
    }

    private static BigDecimal scale(BigDecimal value) { return value.setScale(2, RoundingMode.UNNECESSARY); }
    private record Area(String code, String title, Set<MuscleGroup> groups) { }
    private record Prescription(Long exerciseId, int reps, BigDecimal weight) { }
    private static final class GroupCounter { long sets; int entries; final Set<Integer> days = new java.util.HashSet<>(); }
}
