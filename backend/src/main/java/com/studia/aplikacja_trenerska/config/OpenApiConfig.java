package com.studia.aplikacja_trenerska.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;

/** Documentation only: authorization remains in SecurityConfig, controllers and services. */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {
    private static final String BEARER = "bearerAuth";
    private static final Map<String, Endpoint> ENDPOINTS = endpoints();
    private static final Map<Integer, String> ERRORS = Map.of(
            400, "Nieprawidłowy JSON, parametr, data lub walidacja danych; errors występuje dla błędów pól i parametrów.",
            401, "Brak poprawnego JWT lub aktywnej sesji (token wygasły, konto usunięte, nieaktywne albo sesja unieważniona).",
            403, "Brak wymaganej roli; przy logowaniu także konto niepotwierdzone lub zablokowane.",
            404, "Zasób nie istnieje lub nie jest dostępny dla tego konta; cudze zasoby nie są ujawniane.",
            409, "Konflikt stanu, limit zasobów lub niedozwolona zmiana. Szczegóły w message.",
            503, "Nie udało się dostarczyć wiadomości; transakcja jest wycofywana.");

    @Bean
    OpenAPI trainingOpenApi() {
        Schema<?> error = new Schema<>().type("object").types(Set.of("object"))
                .addProperty("message", new StringSchema().example("Błąd walidacji"))
                .addProperty("errors", new Schema<>().type("object").types(Set.of("object")).additionalProperties(new StringSchema())
                        .description("Opcjonalna mapa pole/parametr → komunikat, np. days[0].exercises[0].sets."))
                .required(List.of("message"));
        return new OpenAPI()
                .info(new Info().title("Aplikacja trenerska — API").version("1.0")
                        .description("Kontrakt backendu. JSON, daty ISO 8601, jednostki kg/cm. JWT podawaj przez Authorize. "
                                + "Role nie są hierarchią: ADMIN nie ma uprawnień TRAINER. "
                                + "Pełna instrukcja i przykłady: docs/API.md w repozytorium. "
                                + "Swagger i /api-docs są wyłączone w profilu prod."))
                .components(new Components().addSchemas("ApiError", error)
                        .addSecuritySchemes(BEARER, new SecurityScheme().type(SecurityScheme.Type.HTTP)
                                .scheme("bearer").bearerFormat("JWT")
                                .description("accessToken z POST /api/auth/login; wpisz sam token bez prefiksu Bearer.")))
                .tags(List.of(tag("Stan", "Publiczna kontrola działania procesu."),
                        tag("Konta", "Rejestracja, wiadomości i jednorazowe tokeny; publiczne operacje konta."),
                        tag("Profil", "Dane zalogowanego konta i żądanie jego usunięcia."),
                        tag("Ćwiczenia", "Wspólny katalog i instrukcje ćwiczeń."),
                        tag("Plany", "Własne plany, dni i ocena struktury planu."),
                        tag("Udostępnianie", "Link do bieżącego planu i niezależne kopie."),
                        tag("Progres", "Własne serie i pomiary; do usuwania potrzebne id oraz time."),
                        tag("Trener", "Wyłącznie TRAINER; własne grupy i progres po akceptacji zaproszenia."),
                        tag("Współpraca", "Zaproszenia, zgoda na dostęp trenera i przypisane kopie planów."),
                        tag("Kalendarz", "Własne terminy i przypomnienia na dashboardzie."),
                        tag("Statystyki", "Agregaty sesji i rekordy zalogowanego konta."),
                        tag("Kalkulatory", "Obliczenia bez zapisu danych."),
                        tag("Administrator", "Wyłącznie ADMIN; konta, role i blokady.")));
    }

    @Bean
    OperationCustomizer trainingOperationDocumentation() {
        return (operation, handler) -> {
            Endpoint doc = ENDPOINTS.get(handler.getBeanType().getSimpleName() + "." + handler.getMethod().getName());
            if (doc == null) return operation;
            operation.setOperationId(handler.getBeanType().getSimpleName().replace("Controller", "")
                    + "_" + handler.getMethod().getName());
            operation.setSummary(doc.summary());
            operation.setDescription(doc.description());
            operation.setTags(List.of(doc.tag()));
            operation.setSecurity(doc.publicAccess() ? List.of() : List.of(new SecurityRequirement().addList(BEARER)));
            ApiResponses responses = operation.getResponses() == null ? new ApiResponses() : operation.getResponses();
            ApiResponse success = responses.remove("200");
            if (success == null) success = responses.get(doc.success());
            if (success == null) success = new ApiResponse();
            success.setDescription(doc.success().equals("204") ? "Operacja wykonana; odpowiedź bez treści." : "Operacja wykonana.");
            if (doc.success().equals("204")) success.setContent(null);
            if (doc.location()) success.addHeaderObject("Location", new io.swagger.v3.oas.models.headers.Header()
                    .description("Względny adres utworzonego zasobu.").schema(new StringSchema()));
            responses.addApiResponse(doc.success(), success);
            List<Integer> errors = new ArrayList<>(doc.errors());
            if (!doc.publicAccess()) { errors.add(401); errors.add(403); }
            errors.stream().distinct().forEach(status -> responses.addApiResponse(status.toString(), new ApiResponse()
                    .description(ERRORS.get(status)).content(new Content().addMediaType("application/json",
                            new io.swagger.v3.oas.models.media.MediaType().schema(new Schema<>().$ref("#/components/schemas/ApiError"))))));
            operation.setResponses(responses);
            return operation;
        };
    }

    private static Tag tag(String name, String description) { return new Tag().name(name).description(description); }
    private record Endpoint(String tag, String summary, String description, String success,
            boolean publicAccess, boolean location, List<Integer> errors) { }

    private static Map<String, Endpoint> endpoints() {
        Map<String, Endpoint> docs = new LinkedHashMap<>();
        add(docs, "HealthController.health", "Stan", "Stan procesu", "Zwraca status UP i bieżący timestamp UTC; nie sprawdza SMTP ani dostępności bazy.", "200", true);
        add(docs, "AuthController.register", "Konta", "Zarejestruj konto USER", "email do 255 znaków, displayName 2–120, hasło 8–72 znaków i maks. 72 bajty UTF-8. Wymaga późniejszego potwierdzenia e-maila; nie zwraca JWT. Błąd SMTP wycofuje rejestrację.", "201", true, 400, 409, 503);
        add(docs, "AuthController.login", "Konta", "Zaloguj aktywne konto", "Zwraca accessToken, tokenType=Bearer, expiresInMs i user. Hasło maks. 72 bajty UTF-8. Brak konta/błędne hasło: 401; niepotwierdzone lub zablokowane konto: 403.", "200", true, 400, 401, 403);
        add(docs, "AuthController.confirm", "Konta", "Potwierdź adres e-mail", "Jednorazowy token z linku; domyślna ważność 24 h. Nie loguje automatycznie. Token niepoprawny, wygasły lub użyty: 400.", "200", true, 400);
        add(docs, "AuthController.resendConfirmation", "Konta", "Zamów nowy link aktywacyjny", "Zawsze neutralny komunikat 200 dla poprawnego e-maila, także przy braku konta i awarii SMTP. Odstęp wiadomości jednego typu: 60 s; nowy token unieważnia poprzedni tego typu.", "200", true, 400);
        add(docs, "AuthController.forgotPassword", "Konta", "Zamów reset hasła", "Neutralne 200 bez ujawniania istnienia konta, także podczas awarii SMTP. Tylko aktywne konta otrzymują link; ważność domyślnie 30 min, odstęp 60 s.", "200", true, 400);
        add(docs, "AuthController.resetPassword", "Konta", "Zmień hasło przez token", "Jednorazowy token; nowe hasło 8–72 znaków i maks. 72 bajty UTF-8. Sukces unieważnia wszystkie wcześniejsze JWT oraz tokeny konta; zaloguj się ponownie.", "200", true, 400);
        add(docs, "AuthController.confirmDeletion", "Konta", "Potwierdź trwałe usunięcie konta", "Jednorazowy token, domyślnie 30 min. Usuwa własne dane i relacje, zachowując cudze niezależne kopie planów. Ochrona ostatniego aktywnego administratora: 409.", "200", true, 400, 409);
        add(docs, "MeController.me", "Profil", "Odczytaj własny profil", "USER, TRAINER lub ADMIN. Zwraca id, email, displayName i aktualną rolę.", "200", false);
        add(docs, "MeController.requestDeletion", "Profil", "Zamów usunięcie własnego konta", "Wymaga bieżącego hasła. Wysyła link potwierdzający; samo żądanie nie usuwa konta. Odstęp 60 s; błąd hasła: 400, SMTP: 503.", "200", false, 400, 503);
        add(docs, "ExerciseController.list", "Ćwiczenia", "Przeszukaj katalog ćwiczeń", "Opcjonalne filtry muscleGroup, type i q łączą się przez AND. q do 160 znaków po strip; wyszukiwanie po nazwie bez rozróżniania wielkości liter, znaki LIKE traktowane dosłownie. Cała lista sortowana po nazwie i id; brak paginacji.", "200", false, 400);
        add(docs, "ExerciseController.get", "Ćwiczenia", "Odczytaj ćwiczenie i instrukcję", "Wspólny katalog. guide może być null dla wpisu bez dopasowanej instrukcji; nieznane ID: 404.", "200", false, 400, 404);
        add(docs, "WorkoutPlanController.list", "Plany", "Lista własnych planów", "Podsumowania od najnowszego createdAt i id; zawierają shared. Brak planów: [].", "200", false);
        add(docs, "WorkoutPlanController.get", "Plany", "Szczegóły własnego planu", "Dni i ćwiczenia w kolejności indeksów od zera; shared i shareToken są widoczne wyłącznie właścicielowi.", "200", false, 400, 404);
        add(docs, "WorkoutPlanController.create", "Plany", "Utwórz własny plan", "Nazwa planu/dnia do 120 znaków, opis do 2000, 1–31 dni, 1–100 ćwiczeń/dzień. sets i reps dodatnie; weight 0–99999.99. Kolejność z tablic. Nieznane ćwiczenie: 400. Atomowy zapis pod blokadą konta.", "201", false, 400);
        add(docs, "WorkoutPlanController.update", "Plany", "Zastąp zawartość własnego planu", "Pełny PUT o regułach jak POST; brak opisu usuwa opis. Zachowuje właściciela, createdAt, shared i shareToken; ID dni/wpisów mogą się zmienić. Ostatni zatwierdzony zapis wygrywa; brak wersjonowania edycji.", "200", false, 400, 404);
        add(docs, "WorkoutPlanController.delete", "Plany", "Usuń własny plan", "Usuwa dni i wpisy ćwiczeń. Zachowuje katalog, historyczne wyniki i niezależne kopie. Terminy kalendarza zachowują nazwy; planId staje się null.", "204", false, 400, 404);
        add(docs, "PlanAssessmentController.assess", "Plany", "Oceń strukturę własnego planu", "goal: GENERAL_FITNESS (domyślnie), STRENGTH lub HYPERTROPHY. scope=PLAN_CYCLE: jeden cykl bez założenia tygodniowej częstotliwości. Jawna heurystyka aplikacji: pokrycie 35, push/pull 25, dobór serii/powtórzeń do celu 25 i zgodność z zapisem wyników 15 punktów. Nie ocenia techniki ani ryzyka urazu. Odczyt bez modyfikacji planu; pełne reguły w docs/PLAN_ASSESSMENT.md.", "200", false, 400, 404);
        add(docs, "PlanSharingController.share", "Udostępnianie", "Włącz link do własnego planu", "Zwraca token 43 znaków base64url. Ponowne wywołanie zachowuje aktywny token. Link wymaga zalogowania odbiorcy.", "200", false, 400, 404);
        add(docs, "PlanSharingController.unshare", "Udostępnianie", "Wyłącz link do własnego planu", "Unieważnia token. Następne udostępnienie utworzy nowy; istniejące kopie pozostają.", "204", false, 400, 404);
        add(docs, "PlanSharingController.view", "Udostępnianie", "Podgląd udostępnionego planu", "Zwraca bieżącą treść, ownerName i own, bez ID autora/planu. Nieaktywny autor, nieważny lub wyłączony token: 404.", "200", false, 404);
        add(docs, "PlanSharingController.copy", "Udostępnianie", "Skopiuj udostępniony plan", "Nowa niezależna prywatna kopia na koncie odbiorcy. Konta blokowane według ID; źródło/link są sprawdzane ponownie po blokadzie. Każde udane żądanie tworzy osobną kopię.", "201", false, 404);
        add(docs, "ResultController.save", "Progres", "Zapisz sesję wykonanych serii", "time od 2000 r. do teraz +5 min; normalizacja do mikrosekund. Własny plan i dzień, 1–500 serii, setNo 1–100, reps 1–1000, weight 0–2000 z 2 miejscami. Ćwiczenie należy do dnia; para exerciseId/setNo unikalna w żądaniu. Atomowy zapis, wspólny nowy sessionId.", "201", false, 400, 404);
        add(docs, "ResultController.list", "Progres", "Własna historia serii", "exerciseId dodatnie; opcjonalne from/to ISO 8601, oba końce włącznie, lata 1–9999. Od najnowszych, maks. 2000 wpisów; dla starszych danych zawęź zakres.", "200", false, 400);
        add(docs, "ResultController.delete", "Progres", "Usuń własną serię", "ID to UUID. Wymagany parametr time z odpowiedzi API (kodowany w URL); obie wartości tworzą klucz. Brak/cudzy wpis: 404.", "204", false, 400, 404);
        add(docs, "BodyMetricController.save", "Progres", "Zapisz wagę lub obwody", "time jak dla wyników; co najmniej jedno z pól: weightKg 10–500, chestCm/waistCm/hipsCm 10–300, armCm 5–150, thighCm 5–200. Maks. 2 miejsca dziesiętne; pozostałe pola null.", "201", false, 400);
        add(docs, "BodyMetricController.list", "Progres", "Własna historia pomiarów", "Opcjonalne from/to ISO 8601, oba końce włącznie, lata 1–9999. Od najnowszego czasu i id; maks. 500 wpisów.", "200", false, 400);
        add(docs, "BodyMetricController.delete", "Progres", "Usuń własny pomiar", "UUID id i wymagany time z odpowiedzi API; brak/cudzy wpis: 404.", "204", false, 400, 404);
        add(docs, "TrainerController.list", "Trener", "Lista własnych grup", "Tylko TRAINER (ADMIN nie dziedziczy tej roli). Grupy od najnowszych; członkowie od najstarszego zaproszenia i userId.", "200", false);
        add(docs, "TrainerController.create", "Trener", "Utwórz grupę", "Nazwa niepusta do 120 znaków, strip przy zapisie. Maks. 50 grup trenera: 409.", "201", false, 400, 409);
        add(docs, "TrainerController.get", "Trener", "Szczegóły własnej grupy", "Zawiera członków, e-maile i status PENDING/ACCEPTED. Cudza grupa: 404.", "200", false, 400, 404);
        add(docs, "TrainerController.delete", "Trener", "Usuń własną grupę", "Usuwa członkostwa i metadane przypisań; niezależne kopie planów i progres podopiecznych pozostają.", "204", false, 400, 404);
        add(docs, "TrainerController.invite", "Trener", "Zaproś użytkownika do grupy", "email aktywnego konta USER do 255 znaków; TRAINER/ADMIN nie są odbiorcami. Maks. 100 członków wraz z oczekującymi. Powtórzenie nie zmienia zaakceptowanej relacji. Zaproszenie w aplikacji, bez e-maila.", "200", false, 400, 404, 409);
        add(docs, "TrainerController.remove", "Trener", "Usuń członkostwo", "Odbiera dostęp do progresu przez tę grupę i usuwa metadane przypisań; kopie należące do podopiecznego pozostają.", "204", false, 400, 404);
        add(docs, "TrainerController.assign", "Trener", "Przypisz kopię planu", "Własny planId, opcjonalny userId; bez userId wszyscy zaakceptowani aktywni członkowie. Brak zgody: 404 dla osoby/409 dla pustej grupy. Ponowienie tego źródła/osoby/grupy zwraca tę samą kopię; po jej usunięciu tworzy nową. Zmiana składu podczas blokowania: 409, odśwież i ponów.", "200", false, 400, 404, 409);
        add(docs, "TrainerController.results", "Trener", "Odczytaj serie podopiecznego po zgodzie", "Własna grupa i aktywne zaakceptowane członkostwo. Filtry exerciseId/from/to i limit 2000 jak w /api/results. Brak zgody/cudza grupa: 404.", "200", false, 400, 404);
        add(docs, "TrainerController.metrics", "Trener", "Odczytaj pomiary podopiecznego po zgodzie", "Własna grupa i aktywne zaakceptowane członkostwo. Filtry from/to i limit 500 jak w /api/body-metrics. Brak zgody/cudza grupa: 404.", "200", false, 400, 404);
        add(docs, "TraineeController.invitations", "Współpraca", "Własne zaproszenia i współpraca", "USER, TRAINER lub ADMIN. Tylko relacje z aktywnym kontem TRAINER; PENDING i ACCEPTED, od najnowszych.", "200", false);
        add(docs, "TraineeController.accept", "Współpraca", "Zaakceptuj własne zaproszenie", "Daje trenerowi dostęp do wyników i pomiarów przez grupę. Ponowienie jest idempotentne. Nieaktywny trener, usunięta grupa/zaproszenie: 404.", "204", false, 400, 404);
        add(docs, "TraineeController.leave", "Współpraca", "Odrzuć zaproszenie lub zakończ współpracę", "Usuwa relację przez tę grupę. Inna zaakceptowana grupa tego trenera nadal daje mu dostęp. Kopie planów pozostają własnością odbiorcy.", "204", false, 400, 404);
        add(docs, "TraineeController.assignments", "Współpraca", "Lista własnych przypisań", "Od najnowszego przypisania. planId wskazuje niezależną kopię lub null, jeśli odbiorca ją usunął.", "200", false);
        add(docs, "ScheduleController.list", "Kalendarz", "Terminy we własnym zakresie dat", "Wymagane from/to YYYY-MM-DD, włącznie, maks. 92 dni. Dozwolone daty 2000-01-01–2100-12-31. Kolejność data/id rosnąco.", "200", false, 400);
        add(docs, "ScheduleController.agenda", "Kalendarz", "Agenda dla wybranego dnia", "Wymagana date YYYY-MM-DD. today: wszystkie z dnia; overdue: niewykonane z poprzednich 14 dni; upcoming: niewykonane z kolejnych 7 dni, maks. 10.", "200", false, 400);
        add(docs, "ScheduleController.create", "Kalendarz", "Zaplanuj dzień własnego planu", "date, własny planId i należący do niego planDayId; note opcjonalna do 500 znaków. Maks. 10 terminów/dzień: 409. Zapamiętuje pozycję dnia i nazwy.", "201", false, 400, 404, 409);
        add(docs, "ScheduleController.update", "Kalendarz", "Zmień własny termin", "Pełne dane jak POST; zachowuje stan wykonania. Aktualny dzień planu jest rozwiązywany po pozycji; po edycji planu ID dni mogą się zmienić.", "200", false, 400, 404, 409);
        add(docs, "ScheduleController.complete", "Kalendarz", "Oznacz termin jako wykonany", "Bez body: ręczne wykonanie. Opcjonalne {expectedPlanId,expectedPlanDayId}: sprawdza pod blokadą, czy skojarzenie nadal aktualne; zmiana/usunięcie dnia: 409. Idempotentne, nie zapisuje wyników ćwiczeń.", "200", false, 400, 404, 409);
        add(docs, "ScheduleController.reopen", "Kalendarz", "Cofnij wykonanie terminu", "Idempotentnie usuwa completedAt i zwraca aktualny wpis.", "200", false, 400, 404);
        add(docs, "ScheduleController.delete", "Kalendarz", "Usuń własny termin", "Usuwa wyłącznie termin, zachowując plan i wyniki.", "204", false, 400, 404);
        add(docs, "StatsController.summary", "Statystyki", "Podsumowanie tygodni i rekordy", "weeks 1–52 (domyślnie 12), zone identyfikator ZoneId (domyślnie Europe/Warsaw). Tygodnie poniedziałek–niedziela, ostatni bieżący, puste zera. Objętość = reps×weight; rekordy obejmują całą historię niezależnie od weeks.", "200", false, 400);
        add(docs, "StatsController.sessions", "Statystyki", "Ostatnie sesje treningowe", "limit 1–20 (domyślnie 5). Jeden POST /api/results to jeden sessionId; osobne zapisy o identycznym czasie są osobnymi sesjami. Od najnowszych.", "200", false, 400);
        add(docs, "CalculatorController.oneRepMax", "Kalkulatory", "Oblicz szacowane 1RM", "Wymagane weight >0–2000 kg z maks. 2 miejscami i reps 1–20. Epley, Brzycki, Lombardi do 0,1 kg; tabela 100–50% co 5 pkt do 0,5 kg. Dla 1 powtórzenia wynik równy ciężarowi.", "200", false, 400);
        add(docs, "CalculatorController.calories", "Kalkulatory", "Oblicz kalorie i makroskładniki", "Wymagane sex MALE/FEMALE, age 15–100, heightCm 100–250, weightKg 30–300 (2 miejsca), activity SEDENTARY/LIGHT/MODERATE/ACTIVE/VERY_ACTIVE, goal LOSE/MAINTAIN/GAIN. Mifflin-St Jeor; cel -15%/0/+10% TDEE; tłuszcz 25% kalorii.", "200", false, 400);
        add(docs, "AdminController.overview", "Administrator", "Zbiorcze liczby aplikacji", "Tylko ADMIN. users/activeUsers/trainers/admins/plans/results/groups; results liczy serie, nie sesje.", "200", false);
        add(docs, "AdminController.users", "Administrator", "Wyszukaj konta", "q do 255 znaków (email lub displayName), role USER/TRAINER/ADMIN, status ACTIVE/PENDING/BLOCKED. Filtry AND. page od 0, size 1–100 (domyślnie 20); page×size ≤ Integer.MAX_VALUE. Sort createdAt/id malejąco.", "200", false, 400);
        add(docs, "AdminController.role", "Administrator", "Zmień rolę konta", "Body {role}. Wymaga potwierdzonego konta, dla nowego ADMIN także braku blokady. Zakaz zmiany własnej roli i odebrania ostatniego aktywnego ADMIN: 409. Rzeczywista zmiana unieważnia JWT konta; powtórzenie jest idempotentne.", "200", false, 400, 404, 409);
        add(docs, "AdminController.block", "Administrator", "Zablokuj lub odblokuj konto", "Body {blocked:boolean}. Zakaz blokowania siebie i ostatniego aktywnego ADMIN: 409. Zachowuje dane; rzeczywista zmiana unieważnia JWT konta. Powtórzenie idempotentne.", "200", false, 400, 404, 409);
        return Map.copyOf(docs);
    }

    private static void add(Map<String, Endpoint> docs, String method, String tag, String summary,
            String description, String success, boolean publicAccess, Integer... errors) {
        boolean location = method.equals("WorkoutPlanController.create") || method.equals("TrainerController.create")
                || method.equals("ScheduleController.create") || method.equals("PlanSharingController.copy");
        docs.put(method, new Endpoint(tag, summary, description, success, publicAccess, location, List.of(errors)));
    }
}
