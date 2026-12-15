# Moduły dodatkowe — Sprint 4

Sprint 4 (30.11–6.12) dodaje moduły P2: kalkulatory, kalendarz z przypomnieniami, statystyki, udostępnianie planów i dashboard. Status zadań i raport: [SPRINTY.md](SPRINTY.md#sprint-4-3011612--moduły-dodatkowe).

## Publikacja — 5 grudnia 2026

Zadania **S4-01–S4-07** z [PR-a #1](https://github.com/Aplikacja-trenerska-studia/Aplikacja_trenerska/pull/1) scalono do `main` commitem [7091252](https://github.com/Aplikacja-trenerska-studia/Aplikacja_trenerska/commit/70912527539053fe3a15ca00bbe6d150826387f7) i opublikowano w produkcji. Frontend i backend Vercela mają status **READY** dla `main`:

- frontend: [aplikacja-trenerska.vercel.app](https://aplikacja-trenerska.vercel.app), ostatni sprawdzony redeploy `dpl_D958HmTyZcvdvsczVwPK2eETyZjr`;
- API: [aplikacja-trenerska-api.vercel.app](https://aplikacja-trenerska-api.vercel.app), ostatni sprawdzony redeploy `dpl_8NZaZGG1NBcPXPbQ2hLMJQ9AxNgW`.

Frontend używa `VITE_API_URL=https://aplikacja-trenerska-api.vercel.app` jako zmiennej typu **Config** w **Production**. W Supabase Flyway wykonał **V8 → V10**: log z **5.12.2026, 19:19:01 czasu polskiego** potwierdza dwie migracje w **0,141 s**. Kolejny start rozpoznał wersję **10**, bez nowych migracji.

Online sprawdzono routing publicznych stron i adres API w paczce frontendu, `/api/health` (`UP`), CORS dla frontendu i odrzucenie obcego originu (`403`), ochronę prywatnych endpointów (`401`) oraz przekierowanie niezalogowanego użytkownika z kalendarza i panelu administratora do logowania. Próba logowania fikcyjnymi, niepoprawnymi danymi zwróciła standardową odpowiedź API bez błędów JavaScript i CORS.

Pełne operacje po zalogowaniu i zapisy na produkcji wymagają jeszcze odbioru na osobnym koncie testowym. Końcowy test na telefonie **S4-08 pozostaje otwarty**. Szczegóły konfiguracji środowisk: [DEPLOYMENT.md](DEPLOYMENT.md).

## Korzystanie z aplikacji

- **Strona główna po zalogowaniu** (`/`): dashboard z listą „Dziś do zrobienia”, zaległymi treningami z ostatnich 14 dni, najbliższym treningiem, podsumowaniem bieżącego tygodnia i trzema ostatnimi treningami.
- **Kalendarz** (`/kalendarz?miesiac=2026-12&dzien=2026-12-03`): widok miesiąca od poniedziałku, planowanie dnia z własnego planu, notatka, edycja, oznaczanie wykonania i usuwanie. „Rozpocznij” otwiera formularz treningu z wybranym planem i dniem. Po zapisaniu wyników wpis w kalendarzu zostaje automatycznie oznaczony jako wykonany. Przycisk „Zaplanuj” w szczegółach planu otwiera kalendarz z wybranym planem.
- **Statystyki** (`/statystyki?tygodnie=12`): treningi, serie, powtórzenia i objętość w zakresie 4, 12, 26 lub 52 tygodni, wykres objętości tygodniowej z tabelą danych oraz rekordy w ćwiczeniach z całej historii.
- **Kalkulatory** (`/kalkulatory`): szacowane 1RM z tabelą ciężarów procentowych oraz zapotrzebowanie kaloryczne z podziałem na makroskładniki.
- **Udostępnianie**: w szczegółach planu przycisk „Udostępnij link” tworzy link `/udostepnione/{token}`. Zalogowany odbiorca widzi plan i może zapisać jego niezależną kopię. Wyłączenie udostępniania unieważnia link; ponowne udostępnienie tworzy nowy. Na liście planów udostępnione plany mają oznaczenie.

Przypomnienia działają w wersji prostej (S4-04): lista na dashboardzie. Wysyłka e-maili przez `@Scheduled` jest opcjonalna i nie została wdrożona; backend na Vercelu nie działa stale, więc zadanie cykliczne nie byłoby niezawodne.

## API

Wszystkie endpointy wymagają aktywnej sesji JWT (rola `USER`, `TRAINER` lub `ADMIN`). Właściciel danych wynika z sesji. Cudze i nieistniejące zasoby zwracają `404`.

### Kalkulatory

| Metoda | Endpoint | Działanie |
|---|---|---|
| GET | `/api/calc/1rm?weight=100&reps=5` | Epley (wynik główny), Brzycki, Lombardi i tabela 100–50% |
| GET | `/api/calc/calories?sex=&age=&heightCm=&weightKg=&activity=&goal=` | PPM, CPM, cel kaloryczny i makroskładniki |

- 1RM: ciężar `>0` i `≤2000` kg, maksymalnie dwa miejsca po przecinku; powtórzenia 1–20. Dla jednego powtórzenia wszystkie wzory zwracają podany ciężar. Szacunki są zaokrąglane do 0,1 kg, ciężary w tabeli do 0,5 kg; liczba powtórzeń w tabeli wynika z odwróconego wzoru Epleya.
- Kalorie: `sex` = `MALE`/`FEMALE`, wiek 15–100, wzrost 100–250 cm, masa 30–300 kg. `activity`: `SEDENTARY` (1,2), `LIGHT` (1,375), `MODERATE` (1,55), `ACTIVE` (1,725), `VERY_ACTIVE` (1,9). `goal`: `LOSE` (−15% CPM), `MAINTAIN`, `GAIN` (+10% CPM).
- PPM wg Mifflina-St Jeora: `10·masa + 6,25·wzrost − 5·wiek + 5` (mężczyźni) lub `− 161` (kobiety). Białko: 2,0 g/kg przy redukcji, 1,6 g/kg przy utrzymaniu, 1,8 g/kg przy budowie masy; tłuszcze 25% kalorii; reszta to węglowodany.

Odpowiedź 1RM: `weight`, `reps`, `epley`, `brzycki`, `lombardi`, `percentages[] {percent, weight, reps}`. Odpowiedź kalorii: `bmr`, `tdee`, `targetCalories`, `calorieChange`, `activityFactor`, `macros {proteinG, fatG, carbsG, proteinKcal, fatKcal, carbsKcal}`.

### Kalendarz i przypomnienia

| Metoda | Endpoint | Działanie |
|---|---|---|
| GET | `/api/schedule?from=2026-12-01&to=2026-12-31` | Wpisy w zakresie (włącznie), maks. 92 dni |
| GET | `/api/schedule/agenda?date=2026-12-10` | `today`, `overdue` (14 dni wstecz, niewykonane), `upcoming` (7 dni, tylko niewykonane, maks. 10) |
| POST | `/api/schedule` | `{date, planId, planDayId, note?}` → `201` + `Location` |
| PUT | `/api/schedule/{id}` | Zmiana daty, planu, dnia lub notatki; stan wykonania zostaje |
| POST / DELETE | `/api/schedule/{id}/complete` | Oznaczenie wykonania (idempotentne) / cofnięcie |
| DELETE | `/api/schedule/{id}` | Usunięcie wpisu → `204` |

Odpowiedź: `id`, `date`, `planId`, `planDayId`, `planName`, `dayName`, `note`, `completed`, `completedAt`. Daty są dniami kalendarzowymi bez strefy czasowej; frontend przekazuje lokalną datę użytkownika. Dozwolony zakres 1.01.2000–31.12.2100, maks. 10 wpisów na dzień (`409`), notatka do 500 znaków.

Wpis zapamiętuje plan, **pozycję dnia** w planie oraz nazwy. Edycja planu zastępuje rekordy dni, dlatego odpowiedź wskazuje aktualny dzień o tej samej pozycji. Nazwy zapisane przy wpisach są aktualizowane w transakcji edycji planu. Po usunięciu dnia lub planu zachowują ostatnią widoczną wartość; po usunięciu planu `planId` i `planDayId` mają `null`.

Automatyczne oznaczenie po zapisie wyników wysyła do `POST /api/schedule/{id}/complete` body `{expectedPlanId, expectedPlanDayId}`. Backend sprawdza aktualny plan i dzień pod blokadą użytkownika; zmiana wpisu w innej karcie lub usunięcie dnia zwraca `409` bez oznaczania wykonania. Wyniki treningu pozostają zapisane. Zmiana dnia w formularzu nie kończy pierwotnego wpisu, a „Zapisz kolejny trening” nie przejmuje poprzedniego powiązania. Ręczne oznaczanie działa bez body.

### Statystyki

| Metoda | Endpoint | Działanie |
|---|---|---|
| GET | `/api/stats/summary?weeks=12&zone=Europe/Warsaw` | Podsumowanie, tygodnie i rekordy; `weeks` 1–52 |
| GET | `/api/stats/sessions?limit=5` | Ostatnie treningi, od najnowszych; `limit` 1–20 |

- **Trening (sesja)** to jeden zapis z `POST /api/results`; backend nadaje wszystkim jego seriom wspólny UUID `sessionId`. Osobne zapisy o identycznym czasie, także tego samego planu i dnia, pozostają osobnymi sesjami. `sessionId` jest zwracane w wynikach oraz w ostatnich treningach.
- **Objętość** to suma `powtórzenia × ciężar`. Ćwiczenia z ciężarem 0 kg zwiększają liczbę serii i powtórzeń, ale nie objętość.
- **Tygodnie** trwają od poniedziałku do niedzieli w strefie `zone` (domyślnie `Europe/Warsaw`, frontend wysyła strefę przeglądarki). Ostatni element to bieżący tydzień; tygodnie bez treningów mają zera.
- Zapytanie grupuje serie po sesji w bazie (agregaty JPQL), a przypisanie sesji do tygodnia odbywa się w serwisie w strefie użytkownika. Ten sam kod działa w H2, Supabase PostgreSQL 17 i lokalnej TimescaleDB; nie korzystamy z `time_bucket`, bo `date_trunc` po stronie bazy liczyłby granice tygodnia w UTC.
- **Rekordy** obejmują całą historię: największy ciężar (przy remisie więcej powtórzeń) z datą pierwszego osiągnięcia, szacowane 1RM wg Epleya, największą liczbę powtórzeń w serii, liczbę serii i datę ostatniego wykonania. Dla ćwiczeń bez obciążenia ciężar i 1RM mają `null`. Po poprawce S5 szacunek 1RM uwzględnia wyłącznie dodatni ciężar i 1–20 powtórzeń, zgodnie z zakresem kalkulatora; bez kwalifikującej serii jest `null`. Serie z większą liczbą powtórzeń pozostają w faktycznych rekordach i objętości.

Odpowiedź `summary`: `from`, `to`, `zone`, `summary {sessions, sets, reps, volume, activeWeeks, averageSessionsPerWeek}`, `weeks[] {weekStart, sessions, sets, reps, volume}`, `records[]`. Odpowiedź `sessions[]`: `sessionId`, `time`, `planName`, `dayName`, `exercises`, `sets`, `reps`, `volume`.

### Udostępnianie planów

| Metoda | Endpoint | Działanie |
|---|---|---|
| POST | `/api/plans/{id}/share` | Włącza udostępnianie właściciela; ponowne wywołanie zwraca ten sam link |
| DELETE | `/api/plans/{id}/share` | Wyłącza udostępnianie i unieważnia link → `204` |
| GET | `/api/shared-plans/{token}` | Podgląd: nazwa, opis, autor, dni i ćwiczenia, `own` |
| POST | `/api/shared-plans/{token}/copy` | Niezależna kopia na koncie wywołującego → `201` + `Location` |

- Token ma 43 znaki base64url (32 losowe bajty z `SecureRandom`) i jest unikalny. Link działa tylko, gdy `is_shared = true` i token się zgadza; ustawiony sam znacznik `is_shared` niczego nie udostępnia.
- Podgląd nie zawiera identyfikatora planu, tokenu ani identyfikatora autora. Plan zablokowanego lub niepotwierdzonego autora jest niedostępny.
- Podgląd pokazuje bieżącą wersję planu. Kopia jest migawką: późniejsza edycja, wyłączenie udostępniania, usunięcie planu źródłowego lub konta autora jej nie zmienia. Kopia nie jest udostępniona.
- Kopiowanie blokuje konta autora i odbiorcy w kolejności ID, wspólnej z innymi zapisami. Źródło i ważność linku są odczytywane ponownie po uzyskaniu blokad. Równoczesna edycja nie może zapisać kopii z pustymi dniami, a wzajemne kopiowanie nie odwraca kolejności blokowania.
- `GET /api/plans` i `GET /api/plans/{id}` zwracają dodatkowo `shared`; szczegóły planu także `shareToken` (tylko właścicielowi). Edycja planu (`PUT`) zachowuje stan udostępniania i token.

## Baza i migracje

**V9** (`V9__plan_sharing_and_schedule.sql`):

- `workout_plans.share_token VARCHAR(43)` z ograniczeniem `UNIQUE`; istniejące plany pozostają prywatne.
- `scheduled_workouts`: `user_id` (kaskada przy usunięciu konta), `plan_id` (`SET NULL` przy usunięciu planu), `day_index`, migawki nazw planu i dnia, `scheduled_date`, `note`, `completed_at`, `created_at`, indeks `(user_id, scheduled_date, id)`.

**V10** (`V10__workout_session_identity.sql`) dodaje `exercise_results.session_id UUID` i uzupełnia dotychczasowe dane, grupując je po użytkowniku, czasie, nazwie planu i dnia. Jeden istniejący UUID wyniku staje się identyfikatorem całej takiej grupy. Migracja zachowuje pozostałe dane, klucz główny i hypertabele.

Historycznych osobnych zapisów o identycznych wszystkich tych polach nie da się już rozróżnić — stary model nie przechowywał ich tożsamości. Nowe zapisy zawsze dostają osobne UUID. Kolumna pozostaje nullable, aby poprzednia wersja backendu mogła zapisywać po wycofaniu wdrożenia; takie wpisy korzystają ze wspólnego deterministycznego identyfikatora zastępczego w obu odpowiedziach API.

Następna wolna wersja migracji to **V11**. V9 i V10 wykonał Flyway przy starcie wdrożenia z 5.12.2026; w Supabase nie uruchamiamy migracji ręcznie. V9 nie została zmieniona przez poprawki review.

## Testy

| Plik | Zakres |
|---|---|
| `CalculatorApiIntegrationTests` | Wzory i zaokrąglenia, wszystkie role, walidacja, brak parametrów, sesja |
| `ScheduleApiIntegrationTests` | CRUD, agenda, wykonanie, limity, dopasowanie po pozycji dnia, usunięcie planu i konta, izolacja kont |
| `StatsApiIntegrationTests` | Grupowanie tygodni w strefie czasowej, podsumowanie, rekordy z całej historii, ostatnie sesje, walidacja |
| `PlanSharingApiIntegrationTests` | Udostępnianie, podgląd, kopia, niezależność kopii, unieważnienie linku, nieaktywny autor, sesja |
| `PlanSharingConcurrencyIntegrationTests` | Kopiowanie podczas edycji, ponowna kontrola linku i aktywności kont po blokadzie, kolejność blokad przy wzajemnym kopiowaniu |
| `Sprint4MigrationIntegrationTests` | Aktualizacja V8 → V9 na PostgreSQL z zachowaniem danych i kaskadami (pomijany na H2) |
| `WorkoutSessionMigrationIntegrationTests` | Aktualizacja V8/V9 → V10, grupowanie istniejących serii, zachowanie danych i hypertabeli, zapis starszego runtime |
| `frontend/tests/sprint4.test.mjs` | Walidacja formularzy kalkulatorów, siatka miesiąca, daty lokalne, linki do treningu, pomocnicze funkcje statystyk i linków |
| `tests/smoke-sprint4-regressions-ui.mjs` | Dwa równoczesne logowania, usunięcie danych starej sesji i anulowanie żądań, zmiana dnia i edycja kalendarza w drugiej karcie, błędy zapisu i kolejne treningi |

Weryfikacja lokalna z 5.12.2026 zakończyła się **PASS**: testy backendu na H2, **367 testów na PostgreSQL 17** i **367 na TimescaleDB**, **42 testy frontendu**, lint i build frontendu, regresje UI oraz smoke profilu produkcyjnego. Te wyniki nie zastępują odbioru zapisów na koncie produkcyjnym ani końcowego testu na telefonie.

```powershell
cd backend; .\mvnw.cmd test
cd ..\frontend; npm test; npm run lint; npm run build
pwsh -NoProfile -File tests/test-sprint3-databases.ps1 -Database postgres
pwsh -NoProfile -File tests/test-sprint3-databases.ps1 -Database timescale
```

Test UI wymaga działającego lokalnego frontendu i Playwright dostępnego przez `NODE_PATH` lub lokalną instalację. Uruchom `node tests/smoke-sprint4-regressions-ui.mjs`; opcjonalnie ustaw `APP_URL` (domyślnie `http://localhost:5173`) i `UI_CHROME_PATH`. Wszystkie żądania API są w tym teście mockowane. Dashboard jest odtwarzany po zmianie JWT i anuluje żądania poprzedniej sesji.

`tests/smoke-deployment.ps1` oczekuje dziesięciu migracji (V1–V10).
