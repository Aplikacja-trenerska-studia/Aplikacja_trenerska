# Sprinty — aplikacja trenerska

> Uzupełnienie do `PLAN.md`. Sprint = 1 tydzień (pon–nd). Termin oddania projektu: **19.12.2026**.

> **Stan na 19.11.2026:** konta i plany ze Sprintu 2 oraz progres i trener (S3-01–S3-10) są technicznie gotowe i sprawdzone lokalnie. `feat/sprint-3` wypchnięto, scalono do `main` przez `f40d008` i wdrożono w obu projektach Vercela; wykonanie migracji Supabase do V7 potwierdzono 19.11. Publikację i pełny odbiór rozliczamy osobno w [checkliście poniżej](#publikacja-i-odbiór-s3). Terminu Sprintu 3 (**23–29.11**) nie zmieniamy. Pierwsze wdrożenie Vercel/Supabase (S3-11) wykonano wcześniej, 16.11. Szczegóły: [SPRINT3.md](SPRINT3.md), [DEPLOYMENT.md](DEPLOYMENT.md).

> **Stan na 5.12.2026:** S4-01–S4-07 są wykonane, przetestowane i opublikowane. PR #1 scalono do `main` przez `7091252`; oba projekty Vercela mają produkcyjne wdrożenia `READY`, a logi API potwierdzają migracje Supabase do V10. S4-08 (rzeczywisty telefon) oraz pełny odbiór na zalogowanym koncie produkcyjnym pozostają otwarte. Zakres kontroli: [publikacja i odbiór S4](#publikacja-i-odbiór-s4), [SPRINT4.md](SPRINT4.md).

> **Stan S5 na 15.12.2026:** funkcje `66f8565` scalono przez `3fc3257`, a poprawkę logowania `6b57b36` przez [`eca265c`](https://github.com/Aplikacja-trenerska-studia/Aplikacja_trenerska/commit/eca265cb53cb191aa6f4f5cba316a81e680a6676). Oba zweryfikowane produkcyjne wdrożenia Vercela mają **READY** dla kodu `eca265c` i śledzą `main`. API/CORS/ochrona dostępu oraz logi nowego backendu potwierdzają **V10 bez nowych migracji**. Online zaliczono anonimowe widoki 1440/375 px, guardy, wszystkie 100 zasobów, logowanie i odczyt ćwiczeń, własnego planu, ocen dla trzech celów i panelu trenera. Nie zmieniano haseł, planów ani grup i nie przenoszono lokalnych danych. Branch `feat/sprint-5` pozostaje zachowany. Pełny scenariusz produkcyjnego zapisu, fizyczny telefon i review zespołu pozostają do odbioru. [SPRINT5.md](SPRINT5.md), [DEPLOYMENT.md](DEPLOYMENT.md#publikacja-s5--15-grudnia-2026).

> **Kontrole lokalne z 14.12.2026:** zakres obejmuje 48 rysunków z fazami i mięśniami, miniatury i poradniki, oprawę aplikacji, ocenę planów z wyborem celu, poprawki i pełny opis API. Zaliczone: 100 WebP (22,57 MiB), zgodność metadanych, 50/50 testów frontendu, lint, build Docker, wszystkie 48 miniatur i 48 pełnych rysunków oraz widoki przy 1440 i 375 px. Wcześniejsze testy funkcjonalne obejmowały po 386 testów PostgreSQL 17 i TimescaleDB oraz 8/8 scenariuszy z rzeczywistym lokalnym API; podczas publikacji nie powtarzano tych zestawów.

**Legenda:** ✅ / `[x]` — technicznie wykonane i sprawdzone w opisanym zakresie; 🟡 — częściowo; ☐ / `[ ]` — pozostaje do wykonania albo potwierdzenia. Status funkcji nie zastępuje zespołowego review ani całej Definition of Done; scalenie i wdrożenie są raportowane osobno.

## Założenia

- Zespół: 4 osoby, każda ma ok. **6–8 h tygodniowo** (to są studia, są inne przedmioty) → ok. 25–30 h pracy zespołu na sprint.
- **4 sprinty to realny plan.** Po sprincie 4 mają być gotowe wszystkie moduły P1 i P2 (≥ 6 modułów). Sprint 5 i bufor to stabilizacja, a nie nowe funkcje.
- Zadania są małe (maks. ok. 1 dzień pracy jednej osoby), żeby łatwo było napisać w raporcie, co jest zrobione.
- Każdy task ma ID (np. `S2-04`), które można wpisywać do raportu i do commitów.



### Tory pracy (propozycja podziału na 4 osoby)


| Tor            | Zakres                                                       |
| -------------- | ------------------------------------------------------------ |
| **BE-1**       | Backend: auth, bezpieczeństwo, konta, role, trener           |
| **BE-2**       | Backend: ćwiczenia, plany, progres, statystyki, kalkulatory  |
| **FE-1**       | Frontend: auth, layout, plany, kreator planu                 |
| **FE-2 / OPS** | Frontend: progres, wykresy, panel trenera + Docker, baza, CI |


Kolumna `Kto` w tabelach jest do uzupełnienia na początku sprintu.

---



## Harmonogram


| Sprint | Daty       | Cel w jednym zdaniu                                             | Moduły         |
| ------ | ---------- | --------------------------------------------------------------- | -------------- |
| **S1** | 9–15.11    | Szkielet działa w Dockerze, rejestracja i logowanie end-to-end  | M0, M1 (część) |
| **S2** | 16–22.11   | Pełne konta, baza ćwiczeń, plany treningowe                     | M1, M2         |
| **S3** | 23–29.11   | Progres, moduł trenera i wdrożenie Vercel/Supabase              | M0, M3, M4     |
| **S4** | 30.11–6.12 | Kalkulatory, kalendarz, statystyki, udostępnianie planów        | M5, M6         |
| **S5** | 7–13.12    | Stabilizacja, algorytm oceny planów, testy mobile, dokumentacja | —              |
| Bufor  | 14–19.12   | Tylko poprawki i oddanie, **bez nowych funkcji**                | —              |


> Weekend 7–8.11 (przed S1): wybierz framework frontendowy i załóż repozytorium. Dzięki temu S1 startuje bez opóźnień.

---



## Sprint 1 (9–15.11) — Fundament i logowanie

**Cel:** `docker compose up` uruchamia bazę, backend i frontend; da się zarejestrować i zalogować.


| ID    | Zadanie                                                                                                       | Tor     | Status |
| ----- | ------------------------------------------------------------------------------------------------------------- | ------- | ------ |
| S1-01 | Repozytorium, branche (`main` + `feat/*`, `fix/*`, `docs/*`), PR-y, `README.md` z instrukcją uruchomienia       | OPS     | 🟡 repozytorium, README, branche i Conventional Commits ustalone; zespołowe PR/review — do potwierdzenia |
| S1-02 | **Decyzja: framework frontendowy** (do wtorku, wszyscy) → **React** + Vite                                  | wszyscy | ✅ |
| S1-03 | `docker-compose.yml` z TimescaleDB + sprawdzenie połączenia z bazą                                            | OPS     | ✅ |
| S1-04 | Inicjalizacja Spring Boot (Web, Security, JPA, Validation, Flyway, PostgreSQL) + endpoint `GET /api/health`   | BE-1    | ✅ |
| S1-05 | Migracja V1: `users` (+ `verification_tokens`)                                                                | BE-1    | ✅ |
| S1-06 | Rejestracja i logowanie: `POST /api/auth/register`, `POST /api/auth/login`, JWT, konfiguracja Spring Security | BE-1    | ✅ |
| S1-07 | Inicjalizacja frontendu: routing, layout **mobile-first**, Dockerfile                                         | FE-1    | ✅ |
| S1-08 | Strony `Logowanie` i `Rejestracja` podpięte pod API, przechowywanie tokenu                                    | FE-1    | ✅ |
| S1-09 | Dockerfile backendu + frontendu, uruchomienie usług w jednym Compose                                          | OPS     | ✅ sprawdzony build i start; obecnie 4 kontenery z Mailpit |
| S1-10 | Szkic modelu danych na kartce/diagramie (uzgodniony w zespole)                                                | BE-2    | 🟡 szkic w `PLAN.md` + `docs/BACKEND_STRUCTURE.md`; diagram zespołowy — do uzgodnienia |


**Scenariusz na koniec sprintu:** `docker compose up --build` → rejestracja → potwierdzenie linkiem z Mailpit → logowanie → profil i wylogowanie.
**Poza pierwotnym zakresem S1:** potwierdzenie e-mail i reset hasła należą do S2; są już wdrożone z wyprzedzeniem.

### Raport — Sprint 1

## Raport: Sprint 1 (9–15.11)

### Zrobione

- [x] **S1-02** — React + Vite, Tailwind, layout mobile-first
- [x] **S1-03** — `docker-compose.yml` (db TimescaleDB, backend, frontend)
- [x] **S1-04** — Spring Boot, `GET /api/health`, Swagger (springdoc)
- [x] **S1-05** — Flyway `V1`: tabele `users`, `verification_tokens`
- [x] **S1-06** — rejestracja i logowanie (JWT, Spring Security), `GET /api/users/me`
- [x] **S1-07** — routing (`/`, `/logowanie`, `/rejestracja`), `AppLayout`, Dockerfile FE
- [x] **S1-08** — formularze PL, token w `localStorage`, ochrona tras (obecnie `/profil`; `/` jest publiczną stroną wejściową)
- [x] **S1-09** — obrazy Docker, uruchomienie jedną komendą `docker compose up --build`
- [x] **Scenariusz przepływu** — rejestracja → potwierdzenie w Mailpit → logowanie → profil + wylogowanie

### Częściowo

- [ ] **S1-01** — potwierdzić zespołowy proces PR/review; repozytorium, README i konwencja branchy/commitów są gotowe, a produkcja korzysta z `main`.
- [ ] **S1-10** — dokumentacja struktury i szkic tabel w `PLAN.md`; brak formalnego diagramu uzgodnionego na spotkaniu

### Nie zrobione / przeniesione

- Potwierdzenie e-mail i reset hasła — **zakres Sprintu 2** (S2-01, S2-02), już wykonane z wyprzedzeniem
- Obsługa ról `USER` / `TRAINER` i testy uprawnień — **Sprint 2** (S2-04); domknięte technicznie 15.11, szczegóły w raporcie S2

### Problemy i ryzyka

- Pierwszy start Dockera: brak `spring-boot-starter-flyway` blokował migracje (naprawione); po zmianach wymagany `docker compose up --build`
- Nagłówek UI nie reagował na logowanie bez odświeżenia strony (naprawione: synchronizacja sesji w layoucie)

### Zakres następnego tygodnia (Sprint 2; aktualny postęp poniżej)

- Potwierdzenie konta e-mail, reset hasła, usunięcie konta
- Role USER / TRAINER, zabezpieczenie endpointów
- Baza ćwiczeń (seed) i CRUD planów treningowych
- Frontend: lista ćwiczeń, kreator planu

---



## Sprint 2 (16–22.11) — Konta i plany treningowe

**Cel:** komplet funkcji kont (M1) oraz tworzenie własnych planów (M2).


| ID | Zadanie | Tor | Kto | Status na 16.11 |
|---|---|---|---|---|
| S2-01 | Potwierdzenie konta (token w e-mailu; w dev: Mailpit w Compose) | BE-1 | | ✅ aktywacja i ponowna wysyłka; SMTP sprawdzone w Dockerze |
| S2-02 | Reset hasła (`forgot-password`, `reset-password`) | BE-1 | | ✅ token jednorazowy, unieważnienie sesji i testy |
| S2-03 | Usunięcie konta: prośba z aktualnym hasłem i potwierdzenie tokenem z e-maila | BE-1 | | ✅ pełny przepływ i sprzątanie danych konta sprawdzone |
| S2-04 | Role `USER` / `TRAINER`, zabezpieczenie endpointów (`@PreAuthorize`) | BE-1 | | ✅ skrypt operatora USER ↔ TRAINER, unieważnianie sesji, ochrona ścieżek trenera i testy uprawnień |
| S2-05 | Migracje: `exercises`, `workout_plans`, `plan_days`, `plan_exercises` | BE-2 | | ✅ V3, encje i repozytoria; właściciel, kolejność, ograniczenia i kaskady usuwania sprawdzone |
| S2-06 | **Seed bazy ćwiczeń** (ok. 40–60: siłowe + domowe, z grupą mięśniową) | BE-2 | | ✅ V4: 48 ćwiczeń (24 siłowe, 24 domowe), polskie nazwy i opisy, wszystkie 12 grup mięśniowych |
| S2-07 | API: `GET /api/exercises` (filtry), CRUD `/api/plans` | BE-2 | | ✅ katalog z filtrami i pełny CRUD własnych planów; walidacja i dostęp według właściciela |
| S2-08 | Frontend: lista ćwiczeń, lista planów | FE-1 | | ✅ chronione listy z API, filtry w URL, szczegóły planu, stany ładowania/błędów/puste; sprawdzony desktop i widok mobilny |
| S2-09 | Frontend: **kreator planu** (dni → ćwiczenia → serie/powtórzenia/ciężar) | FE-1 | | ✅ tworzenie, edycja, kolejność dni/ćwiczeń, walidacja i usuwanie z potwierdzeniem; pełny przepływ UI sprawdzony w Dockerze |
| S2-10 | Frontend: ochrona tras (guard), strona profilu z usunięciem konta, ekrany potwierdzenia/resetu hasła | FE-2 | | ✅ sprawdzony profil, ekrany i przekierowanie do logowania |
| S2-11 | Pierwsze testy backendu (auth + plany, happy path) | BE-2 | | ✅ testy kont, modelu, katalogu i HTTP planów; CRUD, walidacja, odmowa dostępu do cudzych danych |


**Scenariusz:** pełna ścieżka: rejestracja → potwierdzenie → login → utworzenie planu z ćwiczeniami.

### Postęp Sprintu 2 — stan na 16.11.2026

Zrealizowano technicznie **11 z 11 zadań S2**. Cały przepływ S2 sprawdzono lokalnie w Docker Compose. Kod S2 jest scalony do `main`. Zespołowe review, raport i test na rzeczywistym telefonie pozostają do wykonania; status techniczny nie zamyka całej Definition of Done. Wdrożenie online i jego odbiór są raportowane w S3-11.

### Zrobione

- [x] **S2-01** — rejestracja wymaga aktywacji mailem; można ponowić wysyłkę linku.
- [x] **S2-02** — reset hasła przez jednorazowy link; stare hasło i wcześniejsze JWT tracą dostęp.
- [x] **S2-03** — usunięcie konta wymaga aktualnego hasła i jawnego potwierdzenia z wiadomości; samo otwarcie linku nie usuwa danych.
- [x] **S2-04 (15.11)** — operator nadaje/odbiera TRAINER przez `tools/set-user-role.sql`; tylko aktywne konta USER/TRAINER, zmiana unieważnia JWT. Rejestracja pozostaje USER. Zabezpieczono przestrzenie `/api/trainer/**` i `/api/groups/**` (także ścieżki bazowe); funkcje trenera pozostają zakresem S3. Dodano 7 testów integracyjnych ról (JWT, 401/403, `@PreAuthorize`, zmiana i odebranie uprawnień) oraz test skryptu na jednorazowym PostgreSQL 16: `pwsh -NoProfile -File tests/smoke-roles.ps1`. Instrukcja operatora: `docs/ACCOUNTS.md`.
- [x] **S2-10** — profil, guard sesji, ekrany potwierdzenia/resetu, wylogowanie i synchronizacja sesji między kartami.
- [x] **S2-05 (15.11)** — migracja V3, modele i repozytoria ćwiczeń, planów, dni i wpisów ćwiczeń. Plan ma właściciela; indeksy określają kolejność; baza wymusza dodatnie serie/powtórzenia, nieujemny ciężar i unikalne pozycje. Usunięcie konta usuwa jego plany, dni i wpisy, zachowując katalog oraz cudze plany. Pełne 48 testów backendu przeszło na PostgreSQL 16 (w tym 25 testów modelu i nowy test usunięcia konta z planem); dodanie V3 do V2 zachowuje istniejące konta/tokeny. Powtarzalny test: `pwsh -NoProfile -File tests/test-workout-postgres.ps1`. Szczegóły: `docs/WORKOUT_MODEL.md`.
- [x] **Weryfikacja kont** — 15 testów backendu (14 integracyjnych i kontekst), 4 testy pomocniczych funkcji frontendu, build i lint.
- [x] **S2-06 (15.11)** — V4 dodaje 48 wspólnych ćwiczeń bez przypisania do konta: po 2 siłowe i 2 domowe dla każdej z 12 grup mięśniowych. Każdy wpis ma polską nazwę i opis z wymaganym sprzętem. ID generuje baza, a Flyway zapobiega ponownemu wykonaniu migracji. Trzy nowe testy katalogu sprawdzają kompletność, unikalność, polskie znaki, typy/grupy i brak duplikacji przy ponownym uruchomieniu Flyway. Pełny zestaw 51 testów backendu przeszedł na H2 i PostgreSQL 16. Test aktualizacji V3 → V4 na PostgreSQL 16 zachowuje istniejące ćwiczenie i plan. Powtarzalna weryfikacja PostgreSQL: `pwsh -NoProfile -File tests/test-workout-postgres.ps1`.
- [x] **Docker i SMTP** — cztery kontenery, migracje V1/V2 na PostgreSQL, wiadomości w Mailpit, przepływy przez nginx; test równoległego resetu dopuszcza tylko jedno użycie tokenu. Powtarzalny test: `node tests/smoke-accounts.mjs` z katalogu głównego repozytorium.
- [x] **UI** — profil i ekrany kont sprawdzone na komputerze oraz w emulowanym widoku mobilnym. Użytkownik potwierdził, że wpisanie `mat` w Brave po poprawce nie powoduje crasha.

- [x] **S2-07 — katalog ćwiczeń:** `GET /api/exercises` wymaga aktywnej sesji JWT i roli USER/TRAINER/ADMIN. Filtry `muscleGroup`, `type` i `q` łączą się warunkiem AND; wyszukiwanie nazwy ignoruje wielkość liter i traktuje metaznaki LIKE dosłownie. Odpowiedź jest uporządkowaną tablicą DTO bez danych autora. Dodano 19 testów HTTP. Kontrakt: [EXERCISES_API.md](EXERCISES_API.md).
- [x] **S2-07 — plany:** POST/GET `/api/plans`, GET/PUT/DELETE `/api/plans/{id}`; właściciel z sesji, cudzy i nieistniejący plan zwracają `404`, także dla TRAINER/ADMIN. Pełny PUT zapisuje kolejność z tablic, zastępując dzieci w transakcji; usuwanie zachowuje katalog. Wymuszono walidację nazw, kolekcji, istniejących ćwiczeń, serii/powtórzeń i ciężaru. Kontrakt: [WORKOUT_PLANS_API.md](WORKOUT_PLANS_API.md).
- [x] **S2-11 — testy HTTP planów:** 41 nowych przypadków wykonuje żądania bez nadrzędnej transakcji testowej: CRUD trzech ról, wielokrotna edycja, walidacja, limity, kaskady, nieaktywne/unieważnione sesje, próba podmiany właściciela i odmowa dostępu do cudzych danych. Pełny zestaw 111 testów backendu przeszedł na H2 i PostgreSQL 16. Skrypt testów PostgreSQL czeka na gotowość serwera TCP, unikając przejściowego serwera inicjalizacji kontenera.

- [x] **S2-08:** dodano `/cwiczenia`, `/plany`, `/plany/:id`, nawigację i powrót po logowaniu z zachowaniem filtrów. Build, lint i 9 testów frontendu przeszły. Test `tests/smoke-workout-ui.mjs` przeszedł na rzeczywistym stacku Compose: filtry/historia, ładowanie, puste listy, plan i szczegóły, błędy/ponowienie, 404/401 oraz widoki 1280 × 900 i 375 × 812 bez poziomego przewijania i błędów JavaScript. Zrzuty sprawdzono wizualnie. Szczegóły: [WORKOUT_FRONTEND.md](WORKOUT_FRONTEND.md).

- [x] **S2-09:** `/plany/nowy` i `/plany/:id/edytuj` zapisują pełny plan przez POST/PUT. Wybór z katalogu ma filtry; dni i wpisy można dodawać, usuwać i przestawiać. Walidacja zachowuje szkic po błędzie, obsługuje ciężar z przecinkiem i ograniczenia API. DELETE wymaga osobnego potwierdzenia w dialogu; anulowanie i błąd nie usuwają planu. Build, lint bez ostrzeżeń i 16 testów frontendu przeszły.
- [x] **Scenariusz S2:** `tests/smoke-workout-ui.mjs` przeszedł na Compose przez nginx z rzeczywistym API i Mailpit: rejestracja w UI → aktywacja w UI z linku Mailpit → logowanie → utworzenie planu w kreatorze → edycja i trwały odczyt → usunięcie z potwierdzeniem. Sprawdzono też walidację, kolejność, zachowanie szkicu przy błędach POST/PUT, anulowanie i ponawianie DELETE oraz desktop 1280 × 900 i widok mobilny 375 × 812. Brak poziomego przewijania i błędów JavaScript; zrzuty sprawdzono wizualnie. Konto i plany testowe usunięto po teście. Szczegóły: [WORKOUT_FRONTEND.md](WORKOUT_FRONTEND.md).

### Pozostało do zamknięcia S2

- [ ] **Domknięcie zespołowe** — przypisać właścicieli zadań, przeprowadzić review i przygotować raport sprintu.
- [ ] Sprawdzić aplikację na rzeczywistym telefonie i potwierdzić pozostałe kryteria Definition of Done.

### Problemy i ryzyka

- Wrapper Maven miał CRLF, co blokowało build kontenera Linux. Naprawiono końce linii i regułę `.gitattributes`; ponowny build i start przeszły.
- Brave crashował przy wpisaniu trzech liter w pole nazwy. Zastosowano `autocomplete="off"` wyłącznie dla nazwy wyświetlanej; użytkownik potwierdził skuteczność po Ctrl+F5.
- Lokalnie pocztę przechwytuje Mailpit. Wdrożenie i sposób obsługi linków online należą do S3-11.
- Usuwanie konta obejmuje model planów (V3). W S3 rozszerzono i sprawdzono kaskady wyników, pomiarów, grup, członkostw i przypisań (V5/V6). Niezależne kopie planów należące do innych kont pozostają.

Kontrakt endpointów kont i scenariusze weryfikacji: [ACCOUNTS.md](ACCOUNTS.md).

### Następny zakres po S2 (Sprint 3)

- Wdrożenie Vercel/Supabase (S3-11, wykonane z wyprzedzeniem) i odbiór pełnych przepływów online
- Zapis wyników treningów, waga, obwody ciała (hypertabele TimescaleDB w Dockerze, zgodne zwykłe tabele w Supabase PostgreSQL 17)
- Historia i wykresy progresu
- Moduł trenera: grupy podopiecznych, zaproszenia z akceptacją, przypisywanie niezależnych kopii planów
- Test przepływu: rejestracja → plan → wynik treningu

---



## Sprint 3 (23–29.11) — Progres, trener i wdrożenie

**Cel:** zamknięcie wszystkich funkcji P1: śledzenie postępów (M3), moduł trenera (M4) i wdrożenie online na Vercel i Supabase.

> Zakres S3-01–S3-10 wykonano i sprawdzono technicznie z wyprzedzeniem 19.11.2026, łącznie z podglądem progresu podopiecznych (S3-09). Potwierdzone testy nie oznaczają scalenia, wdrożenia ani zamknięcia zespołowej Definition of Done.


| ID | Zadanie | Tor | Kto | Status na 19.11 |
|---|---|---|---|---|
| S3-01 | V5: `exercise_results`, `body_metrics`; V7: warunkowe `create_hypertable` | BE-2 | | ✅ migracje V4 → V7 sprawdzone na PostgreSQL 17 i TimescaleDB/PostgreSQL 16; dwie rzeczywiste hypertabele |
| S3-02 | API zapisu, historii i usuwania własnych wyników oraz pomiarów | BE-2 | | ✅ walidacja, własność, atomowość, filtry i kaskady sprawdzone |
| S3-03 | Frontend: wykonanie treningu z wybranego planu i dnia, wpisanie serii | FE-1 | | ✅ zapis z własnego i przypisanego planu sprawdzony przez UI |
| S3-04 | Frontend: historia i wykresy ciężaru, wagi oraz obwodów z filtrami dat | FE-2 | | ✅ pomiary, historia i wykresy sprawdzone; czytelność osi poprawiona i zweryfikowana |
| S3-05 | V6: `training_groups`, `group_members`, `plan_assignments` | BE-1 | | ✅ integralność, niezależne kopie i kaskady sprawdzone |
| S3-06 | API trenera: własne grupy, zaproszenia z akceptacją, przypisywanie planów | BE-1 | | ✅ role, własność grup i zgoda podopiecznego sprawdzone |
| S3-07 | Frontend: panel trenera, grupy, członkowie i przypisanie planu | FE-2 | | ✅ pełny przepływ panelu trenera sprawdzony przez UI |
| S3-08 | Frontend: zaproszenia, ich akceptacja, opuszczenie grupy i przypisane plany | FE-1 | | ✅ akceptacja, otrzymana kopia i trening z kopii sprawdzone |
| S3-09 | Trener: historia, pomiary i wykresy zaakceptowanego podopiecznego | BE-1 / FE-2 | | ✅ podgląd i odebranie dostępu po opuszczeniu grupy sprawdzone |
| S3-10 | Test przepływu: rejestracja → plan → wynik → akceptacja zaproszenia → przypisanie planu | BE-2 | | ✅ `tests/smoke-sprint3-ui.mjs` przeszedł na pełnym stacku Docker |
| S3-11 | Vercel/Supabase, produkcja z `main`, migracja konta i transport poczty `log` | OPS | | ✅ infrastruktura od 16.11; S3 wdrożony 19.11, oba projekty READY, migracje Supabase do V7 potwierdzone; pełny odbiór online osobno |
| S3-12 | Panel administratora: konta, role, blokady, podsumowanie i jednorazowa inicjalizacja; V8 | BE-1 / FE-1 / OPS | | ✅ dodatkowo uzgodnione i opublikowane 19.11; oba projekty READY, V8 i pierwsza inicjalizacja potwierdzone logami; pełny odbiór na zalogowanym koncie osobno |


**Scenariusz:** użytkownik zapisuje trening i widzi wykres; trener tworzy grupę, podopieczny akceptuje zaproszenie, a trener przypisuje mu plan.

### Postęp Sprintu 3 — implementacja S3-01–S3-10 (19.11.2026)

Implementację przygotowano na `feat/sprint-3` 19.11.2026. Testy backendu, frontendu, migracji i pełnego przepływu przeszły w opisanym poniżej zakresie. Publikację, wdrożenie produkcyjne i zespołowy odbiór rozliczamy osobno w checkliście; same wyniki testów nie potwierdzają ich wykonania. Kontrakt API i instrukcja sprawdzenia: [SPRINT3.md](SPRINT3.md).

- [x] **S3-01/S3-02:** wyniki serii i pomiary ciała, walidacja zakresów, własność danych, filtry czasu i usuwanie błędnych wpisów. Zapis serii treningu jest atomowy. Historia zachowuje nazwy planu, dnia i ćwiczenia także po zmianie lub usunięciu planu.
- [x] **S3-03/S3-04:** wykonanie treningu z własnego lub przypisanego planu, historia i wykresy ciężaru, wagi oraz obwodów. API zwraca do 2000 najnowszych wyników i 500 pomiarów w wybranym zakresie; filtry dat umożliwiają odczyt starszych wpisów.
- [x] **S3-05–S3-08:** grupy należą do trenera. Zaproszenie po e-mailu wymaga akceptacji w aplikacji; użytkownik może je odrzucić lub opuścić grupę. Przypisanie tworzy niezależną kopię planu dla osoby albo zaakceptowanych członków grupy.
- [x] **S3-09:** trener widzi progres wyłącznie zaakceptowanego podopiecznego we własnej grupie. Opuszczenie grupy lub usunięcie członkostwa odbiera dostęp. Powtórne przypisanie tego samego planu nie tworzy kolejnej kopii.
- [x] **Integralność:** usunięcie konta usuwa jego progres, pomiary, grupy, członkostwa i powiązane przypisania. Cudze konta, katalog i niezależne kopie planów podopiecznych pozostają.
- [x] **S3-10:** `tests/smoke-sprint3-ui.mjs` przeszedł na pełnym stacku Docker: rejestracja z SMTP do Mailpit → aktywacja → plan w UI → zapis treningu → pomiary i wykresy → zaproszenie trenera → akceptacja → przypisanie niezależnej kopii → trening z kopii → opuszczenie grupy i odebranie dostępu.

**Uzgodniona baza:** TimescaleDB w lokalnym Dockerze; zwykłe tabele PostgreSQL z indeksami czasu w Supabase PostgreSQL 17. V5 tworzy wspólny schemat, a V7 rozpoznaje dostępność TimescaleDB i tylko wtedy tworzy hypertabele. Brak rozszerzenia w Supabase nie blokuje startu ani funkcji progresu. Zmiana hostingu bazy nie jest potrzebna.

### Wyniki sprawdzeń S3 — 19.11.2026

- [x] **Backend:** po 216 testów bez niepowodzeń i błędów na PostgreSQL 17 oraz TimescaleDB/PostgreSQL 16, w odrębnym prywatnym schemacie `training_app`. H2: 215 zaliczonych i 1 celowo pominięty test wymagający PostgreSQL, 216 łącznie.
- [x] **Migracje:** aktualizacja V4 → V7 zachowuje istniejące konto i plan; ponowne uruchomienie wykonuje 0 migracji. Na TimescaleDB potwierdzono dwie rzeczywiste hypertabele. Powtarzalny test: `tests/test-sprint3-databases.ps1`.
- [x] **Frontend:** 27 testów, build i lint zaliczone. Pełny przepływ UI przeszedł bez błędów JavaScript i poziomego przewijania przy 1280 × 900 oraz 375 × 812. Zrzuty obejrzano; poprawiono i ponownie sprawdzono czytelność podpisów osi wykresów (12 px).
- [x] **Profil produkcyjny lokalnie:** izolowany `tests/smoke-deployment.ps1` przeszedł z prywatnym schematem, migracjami V1–V7, SMTP, `PORT`, CORS i ochroną tras. Nie oznacza to zastosowania zmian w produkcyjnej bazie Supabase.

### Rozszerzenie S3-12 — administrator (19.11.2026)

Zakres uzgodniony dodatkowo po wykonaniu S3-01–S3-11: lista i wyszukiwanie użytkowników, role `USER`/`TRAINER`/`ADMIN`, blokowanie/odblokowywanie oraz zbiorcze liczby kont, planów, zapisanych serii i grup. Nie obejmuje edycji katalogu ćwiczeń. Harmonogram Sprintu 3 pozostaje **23–29.11**. Instrukcja pierwszej inicjalizacji, kontrakt API i powtarzalne testy: [ADMIN.md](ADMIN.md).

- [x] Chroniony panel `/admin` i API `/api/admin/**`, wyszukiwanie, filtry, stronicowanie, potwierdzenia zmian i obsługa błędów.
- [x] Zmiany ról i blokad unieważniają JWT. `blocked` jest osobne od potwierdzenia e-maila; aktywacja i reset nie omijają blokady, a odblokowanie nie aktywuje oczekującego konta.
- [x] Jednorazowa inicjalizacja istniejącego, potwierdzonego konta przez `APP_BOOTSTRAP_ADMIN_EMAIL`, bez domyślnego hasła i bez rzeczywistego adresu w kodzie. Ochrona ostatniego aktywnego administratora obejmuje równoległe zmiany oraz usuwanie własnego konta.
- [x] V8 i aktualizacja V7 → V8 zachowują istniejące konto, skrót hasła, wersję sesji, wyniki, pomiary i grupy. Migracja sama nie nadaje roli `ADMIN`.
- [x] Cały zestaw **262 testów backendu** przeszedł bez błędów na PostgreSQL 17 i TimescaleDB/PostgreSQL 16. H2: 260 zaliczonych, 2 celowo pominięte testy rzeczywistego PostgreSQL.
- [x] **33 testy frontendu**, build i lint przeszły. `tests/smoke-admin-ui.mjs` sprawdził zmiany ról `USER` → `TRAINER` → `ADMIN` → `USER`, blokadę/odblokowanie, JWT, anulowanie oraz ponowienie po `503`.
- [x] Widoki 1280 × 900 i 375 × 812 sprawdzone bez przewijania poziomego i błędów JavaScript; zrzuty obejrzano. Profil produkcyjny lokalnie przeszedł test V1–V8, prywatnego schematu, SMTP, `PORT` i CORS. Skrypt operatora sprawdzono również dla zablokowanego konta.
- [x] `feat/admin-panel` wypchnięto z commitem `78f9918` i scalono do `main` przez [`ecacd1d`](https://github.com/Aplikacja-trenerska-studia/Aplikacja_trenerska/commit/ecacd1dd448c21d71e52f26c8ecf1037eeb1c730). Oba produkcyjne wdrożenia Vercela osiągnęły `READY` dla tego samego kodu; backend zwraca `UP`.
- [x] Logi Flyway z 18:08 UTC (19:08 w Warszawie) potwierdzają migrację Supabase V7 → V8: jedna migracja w 0,110 s. Kolejny start rozpoznał wersję 8 bez wykonywania kolejnych migracji.
- [x] Log inicjalizatora potwierdził pierwsze nadanie `ADMIN`. Po potwierdzeniu usunięto `APP_BOOTSTRAP_ADMIN_EMAIL` z konfiguracji Production; adres i identyfikator konta pozostają poza dokumentacją. Strona `/admin` zwraca `200`, paczka zawiera panel, a `/api/admin/users` i `/api/admin/overview` bez JWT zwracają `401`.
- [ ] Potwierdzić panel i operacje na zalogowanym koncie administratora online; zespołowe review i test na rzeczywistym telefonie pozostają odrębnymi kryteriami odbioru.

Potwierdzenie pierwszych uprawnień pochodzi z logów inicjalizatora, a migracji z logów Flyway i prawidłowego startu backendu. Nie korzystano z hasła użytkownika. Po inicjalizacji właściciel konta musi zalogować się ponownie; sama dostępność strony i odmowa dostępu bez JWT nie zastępują pełnego odbioru panelu po zalogowaniu.

### Publikacja i odbiór S3

- [x] **Publikacja brancha:** `feat/sprint-3` wypchnięty na GitHuba z commitem [`10769cb`](https://github.com/Aplikacja-trenerska-studia/Aplikacja_trenerska/commit/10769cb4cfc171536c407dd9a5aa6a0c697031fc).
- [x] **Scalenie:** `feat/sprint-3` połączony z `main` przez commit scalający `--no-ff` [`f40d008`](https://github.com/Aplikacja-trenerska-studia/Aplikacja_trenerska/commit/f40d008a4639c8658cf8b181dc8e1ab6eed6d1ce); `main` wypchnięty na GitHuba.
- [x] **Wdrożenie:** oba projekty Vercela mają produkcyjne wdrożenia READY dla `f40d008`, a branch produkcyjny pozostaje `main`. Potwierdzono zdrowie API, migracje Supabase do V7, ochronę tras i CORS w zakresie opisanym poniżej.
- [ ] **Review zespołowe:** przeprowadzić review z udziałem co najmniej jednej osoby z zespołu.
- [ ] **Pełny odbiór online:** na osobnym koncie testowym wykonać rejestrację, aktywację, plan, trening, pomiary, współpracę z trenerem oraz przepływy resetu hasła i usunięcia konta. Uwzględnić rzeczywiście skonfigurowany transport poczty.
- [ ] **Rzeczywisty telefon:** sprawdzić nowe ekrany na fizycznym urządzeniu.
- [ ] **Domknięcie zespołowe:** uzupełnić raport sprintu i właścicieli zadań.

### Potwierdzenie wdrożenia S3 — 19.11.2026

- [x] Oba projekty Vercela: produkcyjne wdrożenia READY z tego samego commita scalającego `f40d008`. Ustawienie Production Branch pozostało `main`.
- [x] Supabase PostgreSQL 17.12: logi Flyway z 17:38:43–17:38:44 UTC (18:38 w Warszawie) pokazują aktualizację V4 → V5 (`training progress`) → V6 (`trainer groups`) → V7 (migracja Java). Wykonano 3 migracje w 0,472 s. Kolejny start potwierdził V7 bez wykonywania kolejnych migracji.
- [x] Backend zwraca `UP`; frontend zwraca `200` dla `/`, `/trening`, `/progres`, `/trener`, `/wspolpraca` i `/rejestracja`. Paczka frontendu zawiera nowe ekrany S3 i nie zawiera wcześniejszego tekstu prezentacyjnego.
- [x] Sześć chronionych endpointów API odmawia dostępu bez JWT (`401`). CORS dopuszcza frontend (`200`) i odrzuca obcy origin (`403`). Próba logowania nieistniejącym kontem zwraca `401` po odczycie bazy.

Potwierdzenie migracji pochodzi z logów Flyway, walidacji Hibernate, udanego startu backendu i sprawdzeń HTTP; nie wykonano bezpośredniego odczytu SQL w panelu Supabase. Te sprawdzenia nie zastępują pełnego pozytywnego przepływu rejestracji, planu, progresu i współpracy z trenerem online. Produkcyjny `APP_MAIL_MODE=log` zapisuje linki w prywatnych logach i nie wysyła rzeczywistych wiadomości.

### Postęp Sprintu 3 — wdrożenie S3-11 (16.11.2026)

Pierwsze wdrożenie wykonano przed planowanym terminem Sprintu 3. Opisany tu historyczny stan z 16.11 dotyczy kont i planów z S2. Status publikacji kolejnych funkcji jest rozliczany w checkliście „Publikacja i odbiór S3”.

- [x] Frontend: [aplikacja-trenerska.vercel.app](https://aplikacja-trenerska.vercel.app); backend: [API health](https://aplikacja-trenerska-api.vercel.app/api/health). Backend działa jako kontener Java 21 w regionie `dub1`.
- [x] Supabase PostgreSQL 17: prywatny schemat `training_app`, migracje V1–V4 i 48 ćwiczeń. Przeniesiono jedyne lokalne konto z zachowaniem danych i hasła; kopie zapasowe pozostają poza GitHubem. Lokalna baza nie zawierała planów.
- [x] Backend skonfigurowano bez dostawcy SMTP, z `APP_MAIL_MODE=log`; linki do operacji na koncie zapisywały się w prywatnych logach API. Nie potwierdza to dostarczenia wiadomości do użytkownika.
- [x] Scalenie do `main` (`ee2fa1e`), wdrożenie tego commita w obu projektach i ustawienie `main` jako Production Branch. Tymczasowy `feat/deployment` usunięto lokalnie i na GitHubie.
- [x] Sprawdzenia online: backend `UP`, zapytanie do bazy przy logowaniu nieistniejącym kontem (`401`), ochrona profilu/katalogu/planów bez JWT (`401`), CORS dla frontendu i odrzucenie obcego originu (`403`), trasy SPA (`200`) oraz poprawny adres API w paczce frontendu.
- [x] Sprawdzenia lokalne konfiguracji: 157 testów backendu, 21 testów frontendu, build i lint. Test integracyjny profilu `prod` obejmuje aktywację, reset i usunięcie konta bez SMTP; nie jest to potwierdzenie wykonania tych operacji na żywej bazie.

### Pozostałe sprawdzenia wdrożenia — S3-11

- [ ] Na osobnym koncie testowym wykonać pełny przepływ online: rejestracja → aktywacja → logowanie → CRUD planu → reset hasła → potwierdzone usunięcie konta. Uwzględnić rzeczywiście skonfigurowany transport poczty.
- [ ] Potwierdzić brak błędów przeglądarki podczas pełnych przepływów online zgodnie z [checklistą wdrożenia](DEPLOYMENT.md#5-sprawdź-wdrożenie).

### Ryzyka wdrożenia

- Ostatnio potwierdzona konfiguracja online używa `log`, bez wysyłki wiadomości. Linki pozwalają wykonać operacje na koncie, dlatego logi pozostają prywatne. Dostarczanie wiadomości do użytkowników wymaga skonfigurowanego SMTP.
- W Supabase PostgreSQL 17 nie ma TimescaleDB. Uzgodnione V5/V7 zachowują zgodność zwykłych tabel online i hypertabel lokalnych; oba warianty oraz aktualizację istniejącej bazy sprawdzono lokalnie. Wykonanie nowych migracji na produkcji potwierdzono logami Flyway 19.11; pełny pozytywny przepływ online pozostaje osobnym punktem odbioru. Szczegóły: [DEPLOYMENT.md](DEPLOYMENT.md#preview-i-kolejne-migracje).

### Raport — Sprint 3

```markdown
## Raport: Sprint 3 (23–29.11)
### Zrobione
- [x] S3-01–S3-10 — implementacja przygotowana 19.11 na `feat/sprint-3` i sprawdzona technicznie; wyniki testów opisano powyżej
- [x] S3-11 — pierwsze wdrożenie Vercel/Supabase wykonane 16.11; S3 opublikowany 19.11 z main, READY w obu projektach i migracje do V7 potwierdzone
### Publikacja i odbiór
- Status commita, pushowania, scalenia i wdrożenia: checklista „Publikacja i odbiór S3”
- Review zespołowe, test na rzeczywistym telefonie i pełny odbiór online są potwierdzane niezależnie
### Problemy i ryzyka
-
### Plan na następny tydzień (Sprint 4)
- Kalkulatory: 1RM oraz kalorie/makro
- Kalendarz treningów i proste przypomnienia
- Statystyki (objętość tygodniowa, rekordy)
- Udostępnianie planów
```

---



## Sprint 4 (30.11–6.12) — Moduły dodatkowe

**Cel:** komplet modułów P2. Po tym sprincie spełniamy kryterium **≥ 6 modułów**.


| ID | Zadanie | Tor | Kto | Status na 5.12 |
|---|---|---|---|---|
| S4-01 | **Kalkulator 1RM** (wzór Epleya): endpoint + widok | BE-2 / FE-1 | | ✅ API i widok przetestowane; opublikowane z `main` 5.12 |
| S4-02 | **Kalkulator kalorii i makro** (Mifflin-St Jeor): endpoint + widok | BE-2 / FE-1 | | ✅ API i widok przetestowane; opublikowane z `main` 5.12 |
| S4-03 | **Kalendarz**: tabela `scheduled_workouts`, planowanie treningu na dany dzień, widok kalendarza | BE-1 / FE-2 | | ✅ CRUD, nazwy i wykonanie sprawdzone, także przy edycji w drugiej karcie; V9 i kod opublikowane |
| S4-04 | **Przypomnienia** (wersja prosta: lista „dziś do zrobienia" na dashboardzie; opcjonalnie `@Scheduled` + e-mail) | BE-1 | | ✅ agenda i dashboard przetestowane i opublikowane; ukończone wpisy pomijane przed limitem; opcjonalny e-mail pominięty |
| S4-05 | **Statystyki**: objętość tygodniowa, rekordy i widok; wspólne zapytania PostgreSQL | BE-2 / FE-2 | | ✅ testy H2/PG/Timescale zaliczone; kod opublikowany, V10 wykonana w Supabase; osobne sesje przy identycznym czasie |
| S4-06 | **Udostępnianie planów** (link / `is_shared`, kopiowanie planu do swojego konta) | BE-2 / FE-1 | | ✅ podgląd, niezależna kopia, unieważnienie linku i współbieżność sprawdzone; opublikowane |
| S4-07 | Dashboard (strona główna po zalogowaniu: najbliższy trening, ostatnie wyniki) | FE-1 | | ✅ przypomnienia, statystyki i izolacja danych po zmianie konta sprawdzone; opublikowane |
| S4-08 | Przegląd UI na telefonie, lista błędów do S5 | wszyscy | | ☐ automatyczne kontrole UI zaliczone; test na rzeczywistym telefonie i lista uwag do S5 pozostają do wykonania |


**Scenariusz:** wszystkie moduły widoczne w aplikacji.

### Postęp Sprintu 4 — implementacja S4-01–S4-07 (23.11.2026)

Kod modułów P2 przygotowano z wyprzedzeniem 23.11.2026. Termin Sprintu 4 (**30.11–6.12**) nie zmienia się. Stan po review i publikacji z 5.12 opisuje [checklista odbioru S4](#publikacja-i-odbiór-s4). Kontrakt API, zasady obliczeń i opis widoków: [SPRINT4.md](SPRINT4.md).

- [x] **Backend:** pakiety `calc`, `calendar`, `stats` oraz udostępnianie w `workout`; migracja **V9** (`share_token`, `scheduled_workouts`); obsługa brakujących parametrów zapytań (`400`).
- [x] **Frontend:** `/kalkulatory`, `/kalendarz`, `/statystyki`, `/udostepnione/:token`, panel udostępniania w szczegółach planu, oznaczenie na liście planów, dashboard na `/`, nowe pozycje nawigacji i powrót po logowaniu do nowych tras. Formularz treningu uruchomiony z kalendarza oznacza wpis jako wykonany.
- [x] **Testy napisane:** 4 klasy testów integracyjnych API (kalkulatory, kalendarz, statystyki, udostępnianie) i test aktualizacji V8 → V9 dla PostgreSQL; 9 testów frontendu w `frontend/tests/sprint4.test.mjs`.
- [x] **Sprawdzone 23.11 w środowisku bez dostępu do Maven Central i npm:** 42 testy frontendu (33 dotychczasowe + 9 nowych) zaliczone; kontrola typów TypeScript całego `src` w trybie `strict` na deklaracjach zastępczych bibliotek; kompilacja nowego kodu Java i nowych testów względem zastępczych sygnatur Spring/JPA; widoki na makiecie API przy 375 × 812 i 1280 × 900 bez przewijania poziomego i błędów JavaScript.
- [x] **Sprawdzone 5.12:** pełny backend na H2, PostgreSQL 17 i TimescaleDB; 42 testy frontendu, lint i build; regresje UI w Playwright oraz profil produkcyjny w Dockerze z prawdziwym API i migracjami V1–V10.
- [x] **Review i publikacja 5.12:** poprawki po review, scalenie PR-a #1 do `main`, produkcyjne wdrożenia obu projektów i migracje V9/V10 w Supabase potwierdzone. Testy z rzeczywistym API wykonano lokalnie; zakres kontroli online i pozostały odbiór są rozpisane osobno poniżej.
- [ ] Test na rzeczywistym telefonie (S4-08), pełny zapis i odbiór funkcji na zalogowanym koncie produkcyjnym oraz pozostałe kryteria zespołowej Definition of Done.

### Poprawki po review PR-a #1 — 5.12.2026

- [x] Dashboard czyści dane i anuluje żądania po zmianie JWT, także przy równoczesnym logowaniu w dwóch kartach.
- [x] Zapis innego dnia nie kończy pierwotnego wpisu kalendarza; backend zwraca `409`, jeśli powiązanie wpisu zmieniło się w innej karcie. Kolejny trening nie przejmuje poprzedniego powiązania.
- [x] Kalendarz zachowuje ostatnie nazwy po usunięciu planu lub dnia, a lista najbliższych pomija ukończone wpisy przed limitem.
- [x] Jeden zapis wyników dostaje wspólny UUID `sessionId`; osobne treningi o identycznym czasie pozostają osobne. Nowa V10 zachowuje historię; V9 pozostaje bez zmian.
- [x] Kopiowanie planu korzysta ze spójnej migawki pod blokadami kont w stałej kolejności. Testy obejmują równoczesną edycję, wyłączenie linku, blokadę kont i wzajemne kopiowanie.
- [x] Testy migracji przywracają schemat połączenia przed oddaniem go do wspólnej puli.
- [x] Weryfikacja: **367 testów backendu na PostgreSQL 17** i **367 na TimescaleDB**, zero błędów; pełny zestaw H2 zaliczony. Sprawdzone aktualizacje V8/V9 → V10 z istniejącymi danymi i zachowaniem hypertabel. Frontend: **42/42**, lint, build i regresje UI zaliczone.
- [x] Izolowany profil produkcyjny: własny port, prywatny schemat, V1–V10, CORS, SMTP, rejestracja i usunięcie konta, plany, tożsamość sesji, kalendarz i udostępnianie — zaliczone.
- [x] **Kontrola Supabase przed scaleniem, 5.12:** w tym momencie produkcja była na V1–V8, bez nieudanych migracji; potwierdzono prywatny schemat i wyłączone Data API. Późniejsze wykonanie V9/V10 potwierdzono przy wdrożeniu opisanym poniżej. Szczegóły: [DEPLOYMENT.md](DEPLOYMENT.md#kontrola-produkcji--5-grudnia-2026).
- [x] Poprawki zapisano w `1121a7d`, wypchnięto i scalono przez PR #1; produkcja obu projektów korzysta z `main` (`7091252`).

### Publikacja i odbiór S4

- [x] **Push:** commit poprawek `1121a7d` opublikowano na GitHubie przed scaleniem PR-a #1.
- [x] **Scalenie:** [PR #1](https://github.com/Aplikacja-trenerska-studia/Aplikacja_trenerska/pull/1) scalono **5.12.2026 o 19:17:45 czasu polskiego** przez [`7091252`](https://github.com/Aplikacja-trenerska-studia/Aplikacja_trenerska/commit/70912527539053fe3a15ca00bbe6d150826387f7).
- [x] **Deploy:** produkcyjne wdrożenia z tego samego `main` (`7091252`) mają `READY`: frontend `dpl_D958HmTyZcvdvsczVwPK2eETyZjr`, API `dpl_8NZaZGG1NBcPXPbQ2hLMJQ9AxNgW`. Ustawienie `VITE_API_URL` dla Production i ponowne wdrożenie frontendu potwierdzono w konfiguracji i przez UI.
- [x] **Migracje Supabase:** logi poprzedniego wdrożenia API z tym samym commitem `7091252` potwierdzają **V8 → V10** 5.12 o **19:19:01 czasu polskiego** (2 migracje, 0,141 s); kolejny start o **19:19:02** potwierdza wersję 10 i brak oczekujących migracji.
- [x] **Kontrola produkcji:** API health `200 UP`, prywatne endpointy bez sesji `401`; preflight CORS z domeny frontendu `200`, obca domena `403`. `/kalendarz` i `/admin` kierują niezalogowanego do logowania. Błędne logowanie pokazuje komunikat backendu; brak błędów JavaScript i CORS w tym przepływie.
- [x] **Porządki:** `MD-ZMIANY-S4` usunięto lokalnie i na GitHubie 5.12.
- [ ] **S4-08:** wykonać test na rzeczywistym telefonie i zapisać ewentualne poprawki do S5.
- [ ] **Pełny odbiór produkcyjny:** na zalogowanym koncie sprawdzić plan → termin w kalendarzu → zapis treningu → historię/statystyki oraz udostępnienie i odbiór kopii planu. Dotychczasowy test online potwierdza dostępność, ochronę tras i połączenie frontend–API; pełny zapis sprawdzono lokalnie.

S4-01–S4-07 są technicznie wykonane i opublikowane. Powyższe otwarte punkty oraz zespołowa Definition of Done pozostają do domknięcia. Stan ustawienia pomijającego buildy Preview (`Only build production`) nie został potwierdzony; uruchamiane Preview wymagają własnej bazy i pełnej konfiguracji.

### Raport — Sprint 4

```markdown
## Raport: Sprint 4 (30.11–6.12)
### Zrobione
- [x] S4-01 — kalkulator 1RM (Epley, porównanie Brzycki/Lombardi, tabela ciężarów %)
- [x] S4-02 — kalkulator kalorii i makro (Mifflin-St Jeor, aktywność, cel)
- [x] S4-03 — kalendarz treningów (V9 `scheduled_workouts`, widok miesiąca, wykonanie)
- [x] S4-04 — przypomnienia w wersji prostej: dziś / zaległe / najbliższe na dashboardzie
- [x] S4-05 — statystyki: objętość tygodniowa, rekordy, ostatnie treningi
- [x] S4-06 — udostępnianie planów linkiem i kopiowanie do własnego konta
- [x] S4-07 — dashboard po zalogowaniu
- [x] Publikacja — PR #1 scalony do `main`, frontend i API READY, migracje Supabase do V10 potwierdzone 5.12
- [ ] S4-08 — przegląd UI na telefonie
- [ ] Pełny odbiór na zalogowanym koncie produkcyjnym
### Nie zrobione / przeniesione
- Przypomnienia e-mail przez `@Scheduled` (opcjonalne; backend na Vercelu nie działa stale)
### Problemy i ryzyka
- Rzeczywisty telefon i pełny przepływ z zapisem na produkcji wymagają odbioru
- Stan pomijania buildów Preview pozostaje niepotwierdzony; uruchamiane Preview wymagają osobnej bazy i kompletu zmiennych
### Plan na następny tydzień (Sprint 5)
- Algorytm oceny planów treningowych
- Poprawki UI na urządzeniach mobilnych
- Naprawa błędów, testy
- Dokumentacja (README, API) i dane przykładowe
- Test uruchomienia od zera w Dockerze
```

---



## Sprint 5 (7–13.12) — Stabilizacja i dokumentacja

**Cel:** kompletny końcowy zakres aplikacji, czytelny interfejs i powtarzalne uruchomienie. Implementację i kontrole lokalne zakończono **14.12.2026**. **15.12 opublikowano S5 i poprawkę logowania na `main`**; zweryfikowane wdrożenia Vercela mają READY dla `eca265c`. Zakres produkcyjnego odbioru opisano poniżej.

| ID | Zadanie | Tor | Status |
|---|---|---|---|
| S5-01 | Ocena planu: cel, pokrycie głównych partii, serie w cyklu, rozpoznany balans ruchów i propozycje zmian | BE-2 / FE | ✅ jawne reguły, API właściciela, ekran oceny i testy; bez założenia, że cykl oznacza tydzień |
| S5-02 | Test interfejsu na komputerze i telefonie | FE | 🟡 kontrole desktopowe i emulacja przy 375 px zaliczone; rzeczywisty telefon do odbioru |
| S5-03 | Poprawki błędów wcześniejszych sprintów | wszyscy | ✅ niezapisane formularze i wylogowanie, nieaktualne wyniki kalkulatorów, zakres 1RM, powroty po logowaniu i opisy tonażu |
| S5-04 | Dokumentacja API, Swagger i instrukcje | BE-1 | ✅ 56 operacji, JWT, schematy, przykłady, limity, błędy i test kontraktu |
| S5-05 | Dane przykładowe użytkownika i trenera | BE-2 | ✅ operatorowe SQL, historia i statystyki, grupy i przypisanie; testowane na osobnej bazie, bez automatycznego seeda produkcji |
| S5-06 | Uruchomienie od zera w Dockerze | OPS | ✅ czysty katalog źródłowy bez zależności i `.env`, build bez cache, nowy wolumen i 4 usługi; to materializacja zmian roboczych, nie clone opublikowanego brancha |
| S5-07 | Opcjonalny social/DM lub wydarzenia | — | — poza ustalonym zakresem końcowego wydania |
| S5-08 | Ilustracje ćwiczeń, fazy, mięśnie i instrukcje | FE / BE | ✅ 48 indywidualnych rysunków z miniaturami, dwie fazy (burpee: pięć w układzie 3 + 2), nazwy mięśni i legenda tekstowa, poradniki, manifest i narzędzie; kompletność, metadane i test wszystkich mediów w przeglądarce zaliczone |
| S5-09 | Oprawa wizualna aplikacji | FE | ✅ spokojniejszy jasny interfejs, odstępy, prostsza hierarchia i dwie fotografie editorial na home/pulpicie; 50/50 testów, lint, build Docker i przegląd aktualnych widoków przy 1440/375 px zaliczone |

### Raport — Sprint 5

- [x] Funkcje końcowego zakresu opublikowane na produkcji 15.12; reguły, wcześniejsze wyniki lokalne i pozostały odbiór w [SPRINT5.md](SPRINT5.md).
- [x] Zaliczone pełne zestawy PostgreSQL 17 i TimescaleDB; dwie rzeczywiste hypertabele zachowane. Zmiany nie wymagają migracji powyżej V10.
- [x] Wcześniejsze 8/8 scenariuszy z rzeczywistym API na izolowanej lokalnej bazie potwierdziło m.in. zapis planu i treningu oraz ochronę niezapisanych danych. Opis API odpowiada kontrolerom; DTO `guide` zachowuje dotychczasowe pola, a fazy i mięśnie są metadanymi frontendu.
- [x] Wcześniejszy stan plików roboczych uruchomiono jako czysty katalog źródłowy w osobnym projekcie Compose, z nową bazą; wyniki i dokładna metoda w [SPRINT5.md](SPRINT5.md).
- [x] Kontrola 100 statycznych WebP (22,57 MiB), wymiarów i sum kontrolnych oraz zgodności faz i mięśni z indeksem frontendu. Produkcyjny build Docker, lint i 50/50 testów frontendu zaliczone. Odświeżono tylko frontend na `localhost:3000`, zachowując backend i bazę użytkownika.
- [x] Końcowa kontrola 48 miniatur i 48 ilustracji, faz, legendy i nazw mięśni, powiększenia, klawiatury oraz zachowania instrukcji przy błędzie obrazka. Niezależny przegląd katalogu, szczegółów, planu i treningu przy 1440/375 px zaliczony; brak błędów JavaScript i poziomego przewijania.
- [x] **Commit i push:** `66f8565` opublikowano z `feat/sprint-5`; branch pozostaje zachowany.
- [x] **Scalenie i push `main`:** [`3fc3257`](https://github.com/Aplikacja-trenerska-studia/Aplikacja_trenerska/commit/3fc32571bb191f3e623c48f8e5067792aa1635b8).
- [x] **Zweryfikowane wdrożenia kodu:** frontend `dpl_4WqMqEttcoCwbTEiEN1zUfeSPhPF` i backend `dpl_88etDYZW5tCzr23qtfWRz7nfNdEn` mają READY dla `eca265cb53cb191aa6f4f5cba316a81e680a6676`; oba projekty śledzą `main`. Kolejne commity dokumentacji mogą utworzyć następne wdrożenia.
- [x] **Kontrola techniczna online:** API `200 UP`, chronione endpointy `401`, CORS `200` dla frontendu i `403` dla obcego originu, Swagger/OpenAPI `404`; strona i przykładowa ilustracja `200`.
- [x] **Supabase:** logi backendu `dpl_88etDYZW5tCzr23qtfWRz7nfNdEn` potwierdzają `training_app` na V10 bez nowych migracji. Nie wykonywano operatorowych SQL ani przenoszenia lokalnej bazy. Historyczny start pierwszego wydania `3fc3257` (22:29:23 czasu polskiego, 18,712 s) opisuje DEPLOYMENT.
- [x] **Frontend online:** anonimowe widoki i głębokie adresy SPA, guardy, 100/100 WebP (`200`), SHA trzech ilustracji i dwóch fotografii, prawidłowy produkcyjny `VITE_API_URL`; przy 1440/375 px brak błędów JavaScript i poziomego przewijania.
- [x] **Poprawka logowania i odczyty:** `6b57b36` scalono i wypchnięto przez [`eca265c`](https://github.com/Aplikacja-trenerska-studia/Aplikacja_trenerska/commit/eca265cb53cb191aa6f4f5cba316a81e680a6676); istniejące 7-znakowe hasło przechodzi formularz i logowanie `200`, rejestracja/reset nadal wymagają 8 znaków. Po zalogowaniu działają profil TRAINER, katalog 48 ćwiczeń i 48 poradników, szczegóły, własny plan, ocena dla trzech celów i panel trenera; bez zmian haseł, planów i grup.
- [ ] Pełny przepływ produkcyjny: rejestracja → utworzenie planu → zapis wyniku → usunięcie danych.
- [ ] Odbiór na fizycznym telefonie i review zespołu.

---

## Bufor (14–19.12)

Bez nowych funkcji. Tylko: poprawki błędów, finalne `docker compose up` na czystym środowisku, uzupełnienie dokumentacji, przygotowanie do oddania.

---



## Co ciąć, jeśli sprint się nie wyrabia

Obcinamy w tej kolejności (od pierwszego do ostatniego):

1. Wydarzenia sportowe, social media / DM (P3, i tak opcjonalne)
2. Przypomnienia (zostaje sam kalendarz)
3. Algorytm oceny planów (wersja uproszczona lub pominięta)
4. Kalkulator kalorii/makro (zostaje 1RM)
5. Udostępnianie planów

**Nigdy nie tniemy:** konta i autoryzacja, plany, progres, moduł trenera, Docker.

## Zasady pracy w sprincie

- Na początku tygodnia (pon) podziel zadania w kolumnie `Kto`, w środę krótki check, czy ktoś nie jest zablokowany.
- Zadanie jest zrobione dopiero po spełnieniu Definition of Done z `PLAN.md` (PR zmergowany, działa w Dockerze, działa na telefonie).
- To, czego nie zrobicie, przenosicie do następnego sprintu w sekcji „Nie zrobione / przeniesione".
- Raport kopiujesz z szablonu powyżej: sekcja „Plan na następny tydzień" jest już wstępnie wypełniona, więc wystarczy uzupełnić „Zrobione".

