# Ocena struktury planu — S5-01

`GET /api/plans/{id}/assessment?goal=GENERAL_FITNESS` analizuje **jeden pełny cykl zapisanego planu**. Każdy dzień liczymy raz. Indeksy dni oznaczają kolejność sesji, nie daty ani tydzień, więc wynik nie opisuje objętości tygodniowej, częstotliwości ani czasu na regenerację. Odczyt nie zmienia planu, nie zapisuje oceny i nie wykonuje automatycznych poprawek.

Endpoint wymaga aktualnego JWT i roli `USER`, `TRAINER` lub `ADMIN`. Ocenę otrzymuje wyłącznie właściciel: cudzy i nieistniejący plan zwracają to samo `404`. Nieznana wartość `goal` daje `400` z błędem pola `goal`. Brak sesji daje `401`, brak odpowiedniej roli — `403`. Udostępniony plan można najpierw skopiować na własne konto i ocenić kopię.

## Interpretacja i źródła

Wersja algorytmu: `1.0`. Wynik `0–100` jest jawną, deterministyczną **heurystyką aplikacji do porównania struktury**, a nie pomiarem skuteczności, bezpieczeństwa czy dopasowania treningu do konkretnej osoby. Cel specjalistycznego planu może uzasadniać brak obszaru albo nierówną proporcję ruchów. Nie wprowadzamy progów typu „dobry plan od 80 punktów”.

Ogólna inspiracja pochodzi z aktualizacji [ACSM z 17.03.2026](https://acsm.org/resistance-training-guidelines-update-2026/): regularność, różne formy oporu i dostosowanie planu do celu mają znaczenie; sam rodzaj sprzętu nie uzasadnia wyższej oceny. Dlatego ćwiczenia domowe i ciężar `0 kg` nie tracą punktów.

[Przegląd ACSM 2026](https://pmc.ncbi.nlm.nih.gov/articles/PMC12965823/) rozróżnia czynniki związane z siłą, hipertrofią i mocą oraz uwzględnia wiele sposobów treningu. W kontekście siły wskazuje również znaczenie wcześniejszego miejsca ćwiczenia w sesji. **Publikacja nie waliduje poniższego score, wag, proporcji 1:1 ani zakresów profili.** Nie przeliczamy tygodniowych zaleceń publikacji na pojedynczy cykl bez znajomości harmonogramu. Nie znamy 1RM użytkownika, bliskości upadku, tempa, przerw, stażu ani masy ciała.

## Cztery składniki — razem maksymalnie 100 punktów

Każdy wynik ułamkowy zaokrąglamy matematycznie do najbliższej liczby całkowitej (`HALF_UP`).

| Kod | Maksimum | Jawna reguła |
|---|---:|---|
| `COVERAGE` | 35 | 5 punktów za każdy z 7 obszarów z co najmniej jednym wpisem. Liczymy wyłącznie główną grupę katalogową. |
| `PUSH_PULL` | 25 | `round(25 × min(serie push, serie pull) / max(...))`. Liczymy tylko rozpoznane wielostawowe ruchy wyciskania/przyciągania górnej części ciała. Gdy nie ma żadnego z tych ruchów: 25 punktów neutralnych i jawna informacja, że brak podstaw do porównania. |
| `PRESCRIPTION` | 25 | `round(25 × (wpisy z seriami w zakresie + wpisy z powtórzeniami w zakresie) / (2 × liczba wpisów))`. Każdy wpis ma równą wagę. |
| `RECORDABILITY` | 15 | `round(15 × wpisy zgodne z limitami dziennika / liczba wpisów)`. Patrz limity poniżej. |

Obszary pokrycia:

| Obszar | Główne grupy wystarczające do jego odnotowania |
|---|---|
| klatka piersiowa | `CHEST` |
| plecy | `BACK` |
| barki | `SHOULDERS` |
| ramiona i przedramiona | dowolna z `BICEPS`, `TRICEPS`, `FOREARMS` |
| nogi | dowolna z `QUADRICEPS`, `HAMSTRINGS`, `CALVES` |
| pośladki | `GLUTES` |
| tułów | `CORE` |

To uproszczona informacja o obecności głównych obszarów, nie potwierdzenie pełnego zaangażowania każdego mięśnia. `FULL_BODY` pozostaje osobną kategorią i nie wypełnia automatycznie wszystkich siedmiu obszarów. Także mięśnie pomocnicze ćwiczeń wielostawowych nie są dopisywane.

Metadane ruchu pochodzą z dokładnego dopasowania nazwy, typu i głównej grupy do [exercise-guides.json](../backend/src/main/resources/exercise-guides.json). Push: `HORIZONTAL_PUSH`/`VERTICAL_PUSH`; pull: `HORIZONTAL_PULL`/`VERTICAL_PULL`; dodatkowo wymagamy `compound=true`. Izolacje barków, łokci, nadgarstków oraz nogi, tułów i ruchy całego ciała trafiają do `otherSets`. Własne lub nieznane ćwiczenie bez dokładnego dopasowania trafia do `unknownSets`; aplikacja nie zgaduje wzorca z nazwy. Balans przy niepełnych metadanych dotyczy tylko rozpoznanej części.

Profile aplikacji (oba końce przedziałów włącznie):

| `goal` | Serie na wpis | Powtórzenia na serię |
|---|---:|---:|
| `GENERAL_FITNESS` — domyślny | 1–4 | 6–20 |
| `STRENGTH` | 2–6 | 1–6 dla ćwiczeń ze znanym poradnikiem `compound=true`; 6–20 dla izolacji i ćwiczeń bez metadanych |
| `HYPERTROPHY` | 2–6 | 5–30 |

Te szerokie profile służą porównaniu zapisanych wartości. Wyjście poza zakres powoduje sugestię, nie odmowę zapisu ani stwierdzenie, że trening nie może działać. Szczególnie zakres hipertrofii nie jest ograniczony do 8–12 powtórzeń. Serie i powtórzenia nie zastępują danych o względnym ciężarze i wysiłku.

Profil siłowy pozostawia szerszy zakres powtórzeń ćwiczeniom pomocniczym: np. 12 powtórzeń uginania ramion nie jest z tego powodu traktowane jako niezgodne z planem siłowym. Nieznanych ćwiczeń nie uznajemy domyślnie za wielostawowe.

Dwie dodatkowe sugestie **nie zmieniają punktów**. Przy celu `STRENGTH` ćwiczenie z `compound=true` po co najmniej dwóch wcześniej zapisanych izolacjach wywołuje `STRENGTH_PRIORITY_ORDER`: jeśli jest priorytetem siłowym, można rozważyć przesunięcie go wcześniej. Nie znamy priorytetu poszczególnych ćwiczeń, więc nie wymuszamy kolejności. `DUPLICATE_PRESCRIPTION` dotyczy co najmniej dwóch wpisów tego samego ćwiczenia z identycznymi powtórzeniami i liczbowo równym ciężarem; liczba serii może się różnić. Można je scalić, gdy są przypadkowym powieleniem. Celowe oddzielenie rozgrzewki lub bloków jest dopuszczalne; wpisy o różnych powtórzeniach lub ciężarze nie wywołują tej reguły.

Wpis jest zgodny z dziennikiem tylko wtedy, gdy jednocześnie:

- jego dzień ma nie więcej niż **500 serii**;
- wszystkie wpisy tego samego ćwiczenia w tym dniu mają razem nie więcej niż **100 serii**;
- wpis ma nie więcej niż **1000 powtórzeń** oraz **2000 kg**.

Plan nadal może zawierać większe wartości zgodnie z dotychczasowym API. Ocena ostrzega o rzeczywistym ograniczeniu formularza i API wyników; niczego po cichu nie obcina. W przekroczonym dniu wszystkie wpisy tracą zgodność z pełnym zapisem tego dnia; przy przekroczeniu 100 serii ćwiczenia tracą ją wszystkie jego wpisy.

## Dane odpowiedzi

Najwyższy poziom: `algorithmVersion`, `goal`, `scope="PLAN_CYCLE"`, `score`, `maxScore=100`, `summary`, `assumptions`, `totals`, `components`, `muscleGroups`, `days`, `movementBalance`, `findings`.

- `totals`: `days`, `exerciseEntries`, `distinctExercises`, `sets`, `reps`, `externalLoadVolume`.
- `components[]`: `code`, `title`, `score`, `maxScore`, `explanation`.
- `muscleGroups[]`: wszystkie 12 wartości `MuscleGroup` w kolejności enum, `sets`, `days`, `exerciseEntries`. Każdą serię przypisujemy dokładnie raz do głównej grupy.
- `days[]`: `dayId`, `dayIndex`, `name`, `exerciseEntries`, `sets`, `reps`, `externalLoadVolume`, w kolejności planu.
- `movementBalance`: `pushSets`, `pullSets`, `otherSets`, `unknownSets`; suma równa się `totals.sets`.
- `findings[]`: `code`, `severity` (`INFO`, `SUGGESTION`, `WARNING`), `title`, `description`, `observed`, `target`, opcjonalne `dayId`, `exerciseIds[]`, `suggestedExercises[]`.

`externalLoadVolume` to suma `serie × powtórzenia × dodatkowy ciężar` w kg, z dwoma miejscami po przecinku. Nie jest porównaniem wysiłku różnych ćwiczeń; nie uwzględnia masy ciała. Liczba serii używa `long`, liczba powtórzeń — `BigInteger`, a objętość — `BigDecimal`. Także plan z kilkoma wpisami `Integer.MAX_VALUE` nie przepełnia sum. JSON zachowuje liczby; klient JavaScript powinien unikać prezentowania sum większych od `Number.MAX_SAFE_INTEGER` jako dokładnych liczb.

Podpowiedzi zwracają maksymalnie trzy **rzeczywiście istniejące wpisy katalogu** ze sprawdzonymi metadanymi. Preferują ćwiczenia nieobecne w planie, następnie sortują po stabilnym kluczu poradnika i ID jako rozstrzygnięciu remisu. Nie dopasowują sprzętu do dostępności użytkownika, ponieważ aplikacja nie przechowuje takiej informacji. Sugerowane wpisy zawierają standardowe [ExerciseResponse](EXERCISES_API.md), w tym `guide`.

Stabilne kody reguł:

| Kod | Poziom | Znaczenie |
|---|---|---|
| `MISSING_AREA_{CHEST,BACK,SHOULDERS,ARMS,LEGS,HIPS,CORE}` | `SUGGESTION` | Brak głównej grupy obszaru; propozycje katalogowe. |
| `PUSH_PULL_IMBALANCE` | `SUGGESTION` | Mniej reprezentowany kierunek ma mniej niż połowę serii drugiego. Punktacja dąży do 1:1; sugestia jest heurystyką. |
| `GOAL_SETS_OUTSIDE_RANGE` | `SUGGESTION` | Jeden lub więcej wpisów dnia ma serie poza profilem. |
| `GOAL_REPS_OUTSIDE_RANGE` | `SUGGESTION` | Jeden lub więcej wpisów dnia ma powtórzenia poza profilem. |
| `STRENGTH_PRIORITY_ORDER` | `SUGGESTION` | Rozpoznany ruch wielostawowy po co najmniej 2 izolacjach; rozważ wcześniejsze miejsce, jeśli jest priorytetem siłowym. Bez kary punktowej. |
| `DUPLICATE_PRESCRIPTION` | `SUGGESTION` | Powtórzone ćwiczenie/powtórzenia/ciężar w jednym dniu; rozważ scalenie, jeśli podział nie jest celowy. Bez kary punktowej. |
| `LOG_EXERCISE_SETS_EXCEEDED` | `WARNING` | Suma serii ćwiczenia w dniu przekracza 100. |
| `LOG_DAY_SETS_EXCEEDED` | `WARNING` | Suma serii dnia przekracza 500. |
| `LOG_REPS_EXCEEDED` | `WARNING` | Wpis ma ponad 1000 powtórzeń. |
| `LOG_WEIGHT_EXCEEDED` | `WARNING` | Wpis ma ponad 2000 kg. |
| `NO_COMPARABLE_PUSH_PULL` | `INFO` | Składnik push/pull jest neutralny z braku porównywalnych ruchów. |
| `UNKNOWN_MOVEMENT_METADATA` | `INFO` | Brak dokładnie dopasowanego poradnika; podano ID ćwiczeń. |
| `FULL_BODY_COUNTED_SEPARATELY` | `INFO` | Objaśnienie sposobu liczenia kategorii całego ciała. |

Kolejność odpowiedzi jest powtarzalna: ustalenia dnia w kolejności dni, następnie brakujące obszary w kolejności tabeli, porównanie push/pull oraz informacje o metadanych. Ocena nie zależy od czasu, losowości, kont innych osób ani numerów początkowych katalogu.

## Weryfikacja

`PlanAssessmentApiIntegrationTests` sprawdzają role i własność, niezmienność danych oraz wyniku, rozpoznane izolacje, rzeczywiste podpowiedzi, brakujące metadane, `FULL_BODY`, cele i szerszy zakres akcesoriów siłowych, kolejność bez kary, celowo rozróżniane duplikaty, dokładne granice dziennika i sumy przekraczające `long`. `ExerciseApiIntegrationTests` sprawdzają dopasowanie wszystkich 48 poradników i brak zgadywania. `StatsApiIntegrationTests` sprawdzają także poprawkę S5: serie z ponad 20 powtórzeniami pozostają w faktycznych rekordach i objętości, lecz nie zawyżają szacowanego 1RM poza zakresem kalkulatora.

Z katalogu `backend` (JDK 21):

```powershell
./mvnw.cmd test
```

Powtarzalne testy na tymczasowych bazach oraz pełne polecenia uruchomienia projektu są opisane w [README](../README.md) i [SPRINT4.md](SPRINT4.md). Testy nie wymagają danych ani dostępu do produkcji.
