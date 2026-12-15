# Sprint 5 — końcowy zakres aplikacji

Stan implementacji: **14.12.2026 — implementacja S5 zakończona**. **Publikacja produkcyjna: 15.12.2026 — S5 i poprawka logowania opublikowane; oba zweryfikowane wdrożenia Vercela READY dla `main` (`eca265c`)**. Termin sprintu 7–13.12 pozostaje w harmonogramie. Poniżej oddzielono lokalne kontrole, dowody publikacji i pozostały odbiór; szczegóły infrastruktury: [DEPLOYMENT.md](DEPLOYMENT.md).

## Ćwiczenia i oprawa wizualna

Wszystkie 48 ćwiczeń wspólnego katalogu ma indywidualnie wygenerowany rysunek instruktażowy WebP, miniaturę, sprzęt, trzy kroki wykonania i dwie wskazówki. Czarne kontury na białym tle pokazują dwie duże fazy ruchu tego samego modela; burpee bez pompki ma pięć faz w układzie 3 + 2. Pomarańczowe pola wskazują główne mięśnie, a jasnopomarańczowe mięśnie pomocnicze i stabilizujące. Legenda ma tekst i nazwy mięśni. Katalog korzysta z lekkich miniatur; szczegóły pokazują pełny rysunek, etykiety faz, odnośnik „Powiększ ilustrację” oraz osobny tekst instrukcji. Ten sam poradnik jest dostępny na `/cwiczenia/:id`, w sekcji „Ilustracja i instrukcja” planu i podczas zapisywania treningu. Nieznane ćwiczenie nie otrzymuje przypadkowego rysunku. Pochodzenie, manifest i przygotowanie lokalnych zasobów: [EXERCISE_MEDIA.md](EXERCISE_MEDIA.md).

Interfejs ma jasne tło, stonowane kolory, więcej odstępów i prostszą hierarchię treści. Strona główna korzysta z dwóch fotografii editorial, a pulpit wykorzystuje fotografię sali treningowej. Uporządkowano szczegóły planu, katalog i statystyki, zachowując mobilną nawigację. Przyciski i pola mają większe obszary dotyku, strony kont główne nagłówki, a układ odnośnik pomijający menu. Strony są dzielone na osobne moduły.

Rysunki powstały osobno we wbudowanym `image_gen` według wzorca użytkownika i są dostarczane z frontendem jako WebP lossless 1536 × 1024 px z miniaturami 640 × 427 px, jakość 90. Aplikacja nie generuje obrazów podczas działania. Publiczny `tools/exercise-media.manifest.json` opisuje 48 ilustracji i 2 fotografie editorial, pliki, sumy kontrolne, zestaw promptów oraz źródła pomocnicze techniki i doboru mięśni. Prywatne PNG pozostają w ignorowanym `.tools`. Narzędzie `tools/prepare-exercise-media.py` sprawdza zasoby lub konwertuje dostarczone źródła, bez generowania obrazów. Etykiety faz i nazwy mięśni są częścią wygenerowanego indeksu TypeScript frontendu; backendowe DTO `guide` nie otrzymuje nowych pól.

## Ocena planu

W szczegółach własnego planu wybierz **Oceń plan** (`/plany/:id/ocena`). Cele: ogólna sprawność, rozwój siły i rozbudowa mięśni. Wynik pokazuje składniki punktacji, partie i serie, rozpoznane ruchy wypychania/przyciągania, obciążenie dni i propozycje rzeczywistych ćwiczeń katalogowych.

Każdy dzień liczymy raz jako **cykl planu**. Algorytm nie zakłada tygodniowego harmonogramu ani nie dolicza nieznanej pracy mięśni pomocniczych. Pokazuje również ograniczenia dziennika, rozpoznane powtórzenia tej samej recepty ćwiczenia i opcjonalne wskazówki kolejności dla celu siłowego. Nie zmienia planu automatycznie. Pełne jawne wagi, progi i źródła zasad: [PLAN_ASSESSMENT.md](PLAN_ASSESSMENT.md).

## Poprawki

- Niezapisany plan i edytowane serie są chronione przy nawigacji, powrocie przeglądarki, zmianie planu/dnia, zamknięciu karty i wylogowaniu. Potwierdzenie wylogowania następuje przed usunięciem sesji.
- Kalkulatory usuwają poprzedni wynik po zmianie parametrów, nieprawidłowym kolejnym obliczeniu lub błędzie odpowiedzi.
- Statystyki szacują 1RM tylko z serii z obciążeniem i 1–20 powtórzeniami, zgodnie z kalkulatorem. Serie z większą liczbą powtórzeń nadal zasilają rzeczywistą objętość, rekord ciężaru i rekord powtórzeń.
- Pulpit pokazuje większy tonaż w tonach i objaśnia wzór oraz porównanie niepełnego bieżącego tygodnia z całym poprzednim. Dziennik wyjaśnia zapis całkowitego ciężaru sztangi lub pary hantli.
- Logowanie zachowuje nowe adresy powrotu do poradnika i oceny planu. Błąd pobrania modułu strony otrzymuje czytelny ekran odświeżenia aplikacji.

## Dokumentacja API i baza

[API.md](API.md) opisuje 56 operacji, przykłady, parametry, limity, JWT, role, własność, zaproszenia i konflikty kalendarza. OpenAPI ma autoryzację Bearer, opisy odpowiedzi i rozdzielone nazwy schematów DTO. Test porównuje specyfikację z rzeczywistymi kontrolerami. Lokalnie działają `/api-docs` i `/swagger-ui`; w profilu `prod` pozostają wyłączone.

Dodano `GET /api/exercises/{id}` i `GET /api/plans/{id}/assessment`. Poradniki są wersjonowane w JSON, a ocena jest tylko odczytem. **Nie ma nowej migracji: V10 pozostaje aktualne**, następny numer migracji to V11. Skrypty danych przykładowych są [poza migracjami](../tools/sample-data/README.md), do świadomego uruchomienia przez operatora po wykonaniu kopii.

## Bieżąca kontrola ilustracji i interfejsu — 14.12.2026

- [x] `tools/prepare-exercise-media.py --check`: 48 ilustracji i 2 fotografie editorial, łącznie **100 statycznych WebP, 22,57 MiB**. Potwierdzono kompletność, wymiary, sumy kontrolne, dwie etykiety faz dla ćwiczeń i pięć dla burpee oraz zgodność nazw mięśni i faz z indeksem frontendu.
- [x] Frontend po integracji ilustracji: **50/50 testów**, lint i produkcyjny build Docker.
- [x] Odświeżono wyłącznie lokalny serwis frontend pod `http://localhost:3000`. Backend i baza użytkownika pozostały nietknięte.
- [x] Test mediów w przeglądarce: 48 miniatur i 48 pełnych ilustracji, dokładne etykiety faz i mięśni, pięć faz burpee, legenda tekstowa, powiększenie w nowej karcie, filtry, klawiatura i usuwanie zamkniętej zawartości. Potwierdzono nieznane ćwiczenie, zachowanie instrukcji przy błędzie obrazu i brak żądań poprzednich mediów. Brak błędów JavaScript i poziomego przewijania przy 375 px.
- [x] Niezależny przegląd przy 1440 i 375 px: strona główna, katalog, ławka/dead bug/burpee, plan i formularz treningu z rozwiniętą instrukcją. Kadry i teksty są czytelne, powiększenie otwiera rzeczywisty plik 1536 × 1024. Wyniki i zrzuty pozostają w ignorowanym `backend/target/illustration-review/`.

## Wcześniejsze sprawdzenia funkcjonalne i uruchomienia

Poniższe wyniki pochodzą z wcześniejszych lokalnych kontroli funkcjonalnych S5. Pełnych zestawów backendu ani ośmiu scenariuszy API nie powtarzano w ramach zmiany ilustracji. Nie potwierdzają bieżącego odbioru rysunków ani aktualnych komponentów mediów.

- [x] PostgreSQL 17.12: **386 testów**, bez błędów i pominięć.
- [x] TimescaleDB / PostgreSQL 16.15: **386 testów**, bez błędów i pominięć; potwierdzono dwie prawdziwe hypertabele.
- [x] Rzeczywiste lokalne API i przeglądarka: **8/8 scenariuszy** obejmujących logowanie, ocenę trzech celów, zapis planu i treningu, niezapisane zmiany, wylogowanie, kalkulatory i dziewięć stron mobilnych. Test wykonano na odrębnych portach API `8089` i UI `5189`, z izolowaną bazą PostgreSQL 17 oraz migracjami V1–V10. Scenariusze zapisywały dane wyłącznie w tej bazie.
- [x] Końcowy pełny H2: **383 wykonane testy i 3 oczekiwane pominięcia migracji PostgreSQL**, bez błędów; w tym aktualne testy kontraktu OpenAPI i wyłączenia dokumentacji produkcyjnej.
- [x] Czysty katalog źródłowy bez `.git`, `.env`, `node_modules` i `target`: build Docker z `--no-cache --pull`, nowy wolumen, V1–V10, 4 usługi, Nginx, Mailpit, logowanie, 48 poradników, ocena planu i głębokie adresy SPA. Powtórzono build właściwych usług i sprawdzenia. Była to materializacja ówczesnych plików roboczych, nie clone opublikowanego brancha ani test na nowej maszynie. Usunięto własne kontenery i wolumeny testu; pobrane obrazy/cache pozostały.

## Publikacja — 15.12.2026

- [x] **Commit i push S5:** `66f8565` opublikowano z `feat/sprint-5`; pierwsze scalenie do `main`: [`3fc3257`](https://github.com/Aplikacja-trenerska-studia/Aplikacja_trenerska/commit/3fc32571bb191f3e623c48f8e5067792aa1635b8).
- [x] **Poprawka logowania:** `6b57b36` usuwa błędny minimalny limit z formularza logowania; scalenie i push `main`: [`eca265c`](https://github.com/Aplikacja-trenerska-studia/Aplikacja_trenerska/commit/eca265cb53cb191aa6f4f5cba316a81e680a6676). Istniejące hasło 7-znakowe przechodzi formularz i logowanie `200`; rejestracja i reset nadal wymagają minimum 8 znaków.
- [x] **Zweryfikowane wdrożenia kodu:** frontend `dpl_4WqMqEttcoCwbTEiEN1zUfeSPhPF` i backend `dpl_88etDYZW5tCzr23qtfWRz7nfNdEn` mają produkcyjne **READY** dla pełnego SHA `eca265cb53cb191aa6f4f5cba316a81e680a6676`; oba projekty śledzą `main`. Kolejne commity dokumentacji mogą utworzyć następne wdrożenia.
- [x] **API i dostęp:** `200 UP`, chronione endpointy bez JWT `401`, CORS `200` dla frontendu i `403` dla obcego originu, Swagger/OpenAPI `404`.
- [x] **Frontend online:** widoki anonimowe, głębokie adresy SPA i guardy przy 1440/375 px bez błędów JavaScript i poziomego przewijania. **100/100 WebP** odpowiada `200`; SHA trzech ilustracji i obu fotografii editorial zgodne. Produkcyjny `VITE_API_URL` jest prawidłowym originem HTTPS.
- [x] **Logowanie i odczyt online:** przejście do profilu z rolą TRAINER, 48 ćwiczeń i 48 poradników, szczegóły ćwiczenia, własny plan i jego ocena dla trzech celów (`200`) oraz poprawny panel trenera. Nie zmieniano haseł, planów ani grup.
- [x] **Supabase:** logi zweryfikowanego backendu `dpl_88etDYZW5tCzr23qtfWRz7nfNdEn` potwierdzają **V10 bez nowych migracji**. Nie dodano nowych zmiennych Vercela, nie przenoszono lokalnych danych i nie uruchamiano operatorowych SQL.

Pierwsza publikacja `3fc3257` miała tego samego dnia READY dla frontendu `dpl_6yVbSoPxsKw1Grxon6Pggz1a68DJ` i backendu `dpl_9MoSdEForn3U8ZtweSqLeHiPE5ah`. Logi tego wcześniejszego backendu z **21:29:23 UTC / 22:29:23 czasu polskiego** potwierdzały V10 i brak nowych migracji; start trwał **18,712 s**. Następnie opublikowano i sprawdzono poprawkę `eca265c`.

Branch `feat/sprint-5` pozostaje zachowany po scaleniu. Szczegóły: [DEPLOYMENT.md](DEPLOYMENT.md#publikacja-s5--15-grudnia-2026). Raporty online są w ignorowanym `backend/target/sprint5-production/`: `frontend-readonly-report.json` i `login-fix-report.json`. Kontrole po zalogowaniu potwierdzają odczyt, nie pełny produkcyjny scenariusz zapisu danych.

## Pozostały odbiór

- [ ] Pełny przepływ produkcyjny: rejestracja → utworzenie planu → zapis wyniku → usunięcie danych.
- [ ] Odbiór na rzeczywistym telefonie.
- [ ] Review zespołu.

Logi i zrzuty pozostają w ignorowanym `backend/target/`; dane połączenia i testowe kopie poza repozytorium. Lokalne testy z 14.12 nie korzystały z produkcyjnego Supabase. Kontrola wdrożenia z 15.12 potwierdza istniejącą produkcyjną bazę przez start backendu i logi Flyway; nie obejmuje zapisu danych użytkowników.

Powtórzenie testów interfejsu: zainstaluj Playwright w lokalnym runnerze i Chromium, ustaw `PLAYWRIGHT_MODULE` na moduł runnera, `APP_URL`/`API_URL` na lokalne usługi oraz `UI_TEST_PASSWORD` fikcyjnego konta `uzytkownik@example.com` (lub `UI_TEST_EMAIL`). Uruchom `node tests/smoke-final-sprint-ui.mjs`. Test celowo odmawia zapisu poza localhost. Test mediów: `node tests/smoke-exercise-media-ui.mjs`, zgodnie z [instrukcją](EXERCISE_MEDIA.md). Oba wymagają uruchomionego frontendu; pełny test także izolowanej bazy z kontami i danymi z katalogu `tools/sample-data`.
