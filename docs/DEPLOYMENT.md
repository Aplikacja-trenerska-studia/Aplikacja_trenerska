# Wdrożenie: Vercel i Supabase

## Publikacja S5 — 15 grudnia 2026

Commit funkcji [`66f8565`](https://github.com/Aplikacja-trenerska-studia/Aplikacja_trenerska/commit/66f8565) wypchnięto z `feat/sprint-5` i scalono do `main` przez [`3fc3257`](https://github.com/Aplikacja-trenerska-studia/Aplikacja_trenerska/commit/3fc32571bb191f3e623c48f8e5067792aa1635b8). Następnie opublikowano poprawkę logowania `6b57b36` i scalono ją przez [`eca265c`](https://github.com/Aplikacja-trenerska-studia/Aplikacja_trenerska/commit/eca265cb53cb191aa6f4f5cba316a81e680a6676). Oba projekty Vercela śledzą `main`. Branch `feat/sprint-5` pozostaje zachowany po scaleniu.

### Zweryfikowane wdrożenia kodu

Poniższe produkcyjne wdrożenia mają **READY** dla pełnego SHA `eca265cb53cb191aa6f4f5cba316a81e680a6676`. Tabela dokumentuje sprawdzony kod; kolejne commity dokumentacji mogą utworzyć następne wdrożenia.

| Usługa | Domena produkcyjna | Zweryfikowane wdrożenie | Stan |
|---|---|---|---|
| Frontend | [aplikacja-trenerska.vercel.app](https://aplikacja-trenerska.vercel.app) | `dpl_4WqMqEttcoCwbTEiEN1zUfeSPhPF` | READY |
| Backend | [aplikacja-trenerska-api.vercel.app](https://aplikacja-trenerska-api.vercel.app) | `dpl_88etDYZW5tCzr23qtfWRz7nfNdEn` | READY |

S5 publikuje ocenę planów z wyborem celu, 48 rysunków ćwiczeń z fazami i mięśniami, oprawę aplikacji, poprawki wcześniejszych sprintów i dokumentację API. Lokalne wyniki z **14.12** (50/50 testów frontendu, lint, build Docker i test 48 miniatur oraz 48 pełnych ilustracji) opisuje [SPRINT5.md](SPRINT5.md). Poniższe kontrole wykonano osobno na produkcji 15.12.

- [x] Frontend, głębokie adresy SPA i guardy sprawdzone przy **1440 i 375 px**; brak błędów JavaScript i poziomego przewijania.
- [x] **100/100 zasobów WebP** odpowiada na `HEAD` kodem `200`. Sumy SHA trzech ilustracji i obu fotografii editorial zgadzają się z wersjonowanymi plikami. Paczka frontendu używa prawidłowego produkcyjnego originu HTTPS w `VITE_API_URL`.
- [x] `/api/health` zwraca `200 UP`; szczegóły ćwiczenia i ocena planu bez JWT zwracają `401`.
- [x] Preflight CORS dopuszcza origin frontendu (`200`, prawidłowy `Access-Control-Allow-Origin`) i odrzuca obcy (`403`). Swagger/OpenAPI pozostają wyłączone (`404`).
- [x] **Poprawka logowania:** formularz pozwala wysłać istniejące hasło o długości 7 znaków; odpowiedź `200` prowadzi do profilu z właściwą rolą. Rejestracja i reset hasła nadal wymagają minimum 8 znaków.
- [x] Po zalogowaniu odczytano **48 ćwiczeń i 48 poradników**, szczegóły ćwiczenia, własny plan i jego ocenę dla trzech celów (`200`); panel trenera wyświetla dane poprawnie.
- [x] Logi nowego backendu `dpl_88etDYZW5tCzr23qtfWRz7nfNdEn` potwierdzają `training_app` na **V10** i brak nowych migracji.

Kontrola po zalogowaniu obejmowała logowanie i odczyt. Nie wykonywano zmian haseł, planów ani grup. Pełnego produkcyjnego scenariusza rejestracji, utworzenia planu, zapisu wyniku i usunięcia danych nie zaliczamy na podstawie tych odczytów. Raporty techniczne pozostają w ignorowanym `backend/target/sprint5-production/` (`frontend-readonly-report.json`, `login-fix-report.json`), bez publikowania danych logowania.

**Schemat pozostaje na V10.** Nie dodano migracji ani nowych zmiennych środowiskowych; następny numer migracji to V11. Podczas tej publikacji nie przenoszono lokalnej bazy i nie wykonywano operatorowych skryptów danych przykładowych z `tools/sample-data`. Istniejące dane Supabase pozostają bazą produkcyjnej aplikacji.

**Pierwsze wdrożenie S5 tego samego dnia:** dla `3fc3257` potwierdzono READY frontendu `dpl_6yVbSoPxsKw1Grxon6Pggz1a68DJ` i backendu `dpl_9MoSdEForn3U8ZtweSqLeHiPE5ah`. Logi tego wcześniejszego backendu z **21:29:23 UTC (22:29:23 czasu polskiego)** pokazały wersję 10 schematu `training_app`, `No migration necessary` i start w **18,712 s**. Poprawkę walidacji formularza zweryfikowano następnie w wdrożeniach `eca265c` z tabeli powyżej.

- [x] Commit i push funkcji oraz poprawki, scalenia i push `main`.
- [x] Oba zweryfikowane wdrożenia produkcyjne READY dla tego samego SHA; `main` jako branch produkcyjny.
- [x] Kontrole anonimowe, logowanie i odczyty po zalogowaniu w powyższym zakresie.
- [ ] Pełny przepływ produkcyjny: rejestracja → utworzenie planu → zapis wyniku → usunięcie danych.
- [ ] Fizyczny telefon i review zespołu.

Poniższe sekcje zachowują historię wcześniejszych publikacji i instrukcję kolejnych wdrożeń.

## Kontrola produkcji — 5 grudnia 2026

[PR #1](https://github.com/Aplikacja-trenerska-studia/Aplikacja_trenerska/pull/1) scalono do `main` 5.12.2026 o **19:17 czasu polskiego**, commitem [`7091252`](https://github.com/Aplikacja-trenerska-studia/Aplikacja_trenerska/commit/70912527539053fe3a15ca00bbe6d150826387f7). Poprawki review opublikowano wcześniej w [`1121a7d`](https://github.com/Aplikacja-trenerska-studia/Aplikacja_trenerska/commit/1121a7dbfb9c7841088b959e7e1cfdebcc77074f). Produkcja obejmuje S4-01–S4-07: kalkulatory, kalendarz, przypomnienia na dashboardzie, statystyki i udostępnianie planów. Branch `MD-ZMIANY-S4` usunięto lokalnie i na GitHubie po scaleniu.

Oba projekty Vercela śledzą produkcyjny branch `main` i mają **READY** dla `7091252`. Po ustawieniu `VITE_API_URL` jako **Config / Production** wykonano ponowne wdrożenie frontendu i sprawdzono komunikację z API.

| Projekt | Aktualne wdrożenie produkcyjne | Kod |
|---|---|---|
| `aplikacja-trenerska-frontend` | `dpl_D958HmTyZcvdvsczVwPK2eETyZjr` — READY | `7091252` |
| `aplikacja-trenerska-api` | `dpl_8NZaZGG1NBcPXPbQ2hLMJQ9AxNgW` — READY | `7091252` |

**Supabase jest na V10.** Logi Flyway pierwszego wdrożenia S4 (`dpl_FQYyYfHJbR1ns6uzWF53oWie7Qoh`, ten sam commit `7091252`) potwierdziły 5.12 o **19:19:01** aktualizację `training_app` z V8 do V10: wykonano **dwie migracje w 0,141 s**. Kolejny start rozpoznał wersję 10 bez nowych migracji. V9 dodała udostępnianie i kalendarz, a V10 identyfikatory sesji treningowych. Nie uruchamiano ich ręcznie w produkcji; następna wolna wersja to **V11**. Miarodajna jest historia `training_app.flyway_schema_history`, również gdy strona główna Supabase pokazuje „No migrations”.

Sprawdzenia online po wdrożeniu i redeployu: frontend i nowe ścieżki SPA zwracają `200`, paczka zawiera moduły S4 oraz właściwy adres backendu, `/api/health` zwraca `UP`, chronione API bez JWT zwraca `401`, a kalendarz i panel administratora kierują anonimowego użytkownika do logowania. Formularz logowania otrzymuje prawidłowy komunikat API dla losowego nieistniejącego konta, bez błędów JavaScript i CORS. Preflight z originu frontendu przechodzi, a obcy origin jest odrzucany (`403`). Pełne operacje po zalogowaniu i test na rzeczywistym telefonie pozostają do odbioru.

**Kontrola przed wdrożeniem S4:** przy produkcyjnym `164e80f` odczytowe zapytania w panelu Supabase potwierdziły PostgreSQL **17.12**, **V1–V8** bez nieudanych migracji i katalog **48 ćwiczeń**. Prywatny schemat `training_app` zawierał wówczas 13 tabel; żadna tabela aplikacji nie występowała w `public`. Role `anon` i `authenticated` nie miały `USAGE` do schematu, a `anon` nie miał uprawnień do tabel. Data API było wyłączone; nie znaleziono niepoprawnych indeksów ani niezwalidowanych ograniczeń. Kontrola nie wymagała eksportu haseł ani odczytywania danych kont.

**Preview rozliczamy osobno.** Nie potwierdzono pełnego działania podglądów z osobną bazą. Do czasu ich przygotowania zalecane jest **Settings → Build and Deployment → Ignored Build Step → Only build production** w obu projektach. Działające Preview wymaga odrębnej bazy, danych połączenia, sekretu JWT i adresów frontendu/API; jego migracje nie powinny zmieniać produkcyjnej bazy. Sam status `READY` podglądu nie potwierdza połączenia z bazą. Szczegóły V9/V10 i testów: [SPRINT4.md](SPRINT4.md).

## Stan wdrożenia — 19 listopada 2026

Wdrożenie działa publicznie. Zadanie **S3-11** należy do **Sprintu 3 (23–29 listopada)**; pierwsze wdrożenie wykonano z wyprzedzeniem **16 listopada 2026**, a progres, moduł trenera oraz panel administratora opublikowano **19 listopada**. Oba projekty Vercel śledzą produkcyjny branch `main`; najnowszy sprawdzony kod aplikacji to scalenie [`ecacd1d`](https://github.com/Aplikacja-trenerska-studia/Aplikacja_trenerska/commit/ecacd1dd448c21d71e52f26c8ecf1037eeb1c730).

**Panel administratora — 19.11, godz. 19:08:** frontend i API osiągnęły `READY` dla `ecacd1d`. Logi Flyway potwierdziły V7 → V8 (jedna migracja, 0,110 s) i kolejny start z wersją 8 bez nowych migracji. Inicjalizator nadał pierwszemu wskazanemu kontu `ADMIN`; jednorazowa zmienna `APP_BOOTSTRAP_ADMIN_EMAIL` została następnie usunięta z konfiguracji produkcyjnej. Adres konta nie jest zapisany w repozytorium. API jest `UP`, `/admin` zwraca `200`, a anonimowe żądania listy użytkowników i podsumowania są odrzucane (`401`). Weryfikacja nadania roli opiera się na poprawnym starcie i logu transakcyjnego inicjalizatora; nie logowano się na prywatne konto użytkownika. Kolejny start bez zmiennej nie zmienia zapisanej roli. Instrukcja i zakres panelu: [ADMIN.md](ADMIN.md).

**Aktualizacja z 19.11.2026:** `feat/sprint-3` wypchnięto i scalono commitem merge. Frontend i backend Vercela osiągnęły `READY` dla tego samego kodu. Logi Flyway potwierdzają aktualizację Supabase ze schematu V4 do V7: trzy migracje wykonano poprawnie o 18:38 czasu polskiego (0,472 s), a kolejny start rozpoznał wersję 7 bez ponawiania migracji. Na Supabase PostgreSQL 17 V7 pozostawia zwykłe tabele z indeksami; hypertabele działają w lokalnym TimescaleDB. Publikację rozlicza [checklista S3](SPRINTY.md#publikacja-i-odbiór-s3); pełny opis funkcji: [SPRINT3.md](SPRINT3.md).

Sprawdzone wdrożenia kodu: API `dpl_FZ3j8aACrkDVQ6dJqVdHUXAS37RP`, frontend `dpl_ZhuuVuPRipQkPZcqjwQkTqnwzYrR`. Potwierdzenie migracji pochodzi z Runtime Logs backendu połączonego z Supabase PostgreSQL 17.12 i jego poprawnego startu z walidacją Hibernate; nie wykonywano dodatkowego SQL w panelu Supabase.

| Część | Wdrożenie zweryfikowane 19.11.2026 |
|---|---|
| Frontend | [aplikacja-trenerska.vercel.app](https://aplikacja-trenerska.vercel.app), projekt `aplikacja-trenerska-frontend` |
| Backend | [aplikacja-trenerska-api.vercel.app](https://aplikacja-trenerska-api.vercel.app), Java 21 / Container Runtime, region `dub1` |
| Baza | Supabase PostgreSQL 17, `eu-west-1`, prywatny schemat `training_app`, migracje V1–V8 i katalog 48 ćwiczeń |

Konfiguracja poczty w ostatnim sprawdzonym wdrożeniu używa `APP_MAIL_MODE=log`. Ten transport zapisuje linki w prywatnych logach zamiast dostarczać wiadomości. Docelowa wysyłka do skrzynek wymaga ustawień SMTP opisanych poniżej. Interfejs kont jest wspólny dla wszystkich transportów poczty.

Z lokalnej bazy przeniesiono jedno istniejące aktywne konto `USER`, zachowując wszystkie osiem pól, w tym ID, skrót hasła i wersję sesji. Katalog ćwiczeń i historia migracji w Supabase pozostały bez zmian. Kopie danych są poza Git oraz w osobnym prywatnym schemacie kopii w Supabase; repozytorium nie zawiera danych konta ani zawartości tych kopii.

Zakres wykonanych sprawdzeń i pozostałe testy online zawiera [checklista wdrożenia](#5-sprawdź-wdrożenie). Poniższe sekcje opisują konfigurację i kolejne wdrożenia.

Konfiguracja zakłada dwa projekty Vercel z tego samego repozytorium: statyczny frontend React/Vite oraz backend Java 21 jako kontener. Supabase udostępnia PostgreSQL. Wiadomości wysyła backend przez SMTP; lokalnie odbiera je Mailpit. Aplikacja zachowuje własne konta i JWT; nie korzysta z Supabase Auth.

Gałęzią produkcyjną obu projektów Vercel jest `main`. Zmiany rozwijaj na osobnych branchach i scalaj do `main` przed wdrożeniem produkcyjnym. Samo przygotowanie plików lokalnie nie publikuje aplikacji.

Vercel Container Runtime jest obecnie w becie. Ustawienia hostingu opisuje [dokumentacja kontenerów](https://vercel.com/docs/functions/runtimes/container), a frontend Vite — [dokumentacja Vite na Vercel](https://vercel.com/docs/frameworks/frontend/vite).

## 1. Przygotuj Supabase

1. Utwórz nowy projekt i zapisz hasło bazy. Wybierz region zbliżony do regionu backendu.
2. W panelu **Connect** skopiuj osobno połączenia **Transaction pooler** i **Session pooler**. Host i nazwa użytkownika zależą od projektu — skopiuj je z panelu.
3. Wyłącz **Enable Data API** w ustawieniach integracji Data API. Nasz frontend komunikuje się z backendem, a nie z automatycznym REST/GraphQL Supabase. [Instrukcja Supabase](https://supabase.com/docs/guides/api/securing-your-api#disable-the-data-api).
4. Nie twórz ręcznie tabel ani nie wklejaj migracji w SQL Editor. Flyway utworzy prywatny schemat `training_app`, historię migracji, tabele i katalog 48 ćwiczeń. Nie dodawaj `training_app` do schematów udostępnianych przez Data API. W Table Editor wybierz ten schemat, aby zobaczyć tabele aplikacji.

Backend używa transaction poolera na porcie `6543`; migracje Flyway korzystają z session poolera na `5432`. Ustawienie `prepareThreshold=0` w JDBC wyłącza przygotowane instrukcje nieobsługiwane przez współdzielony transaction pooler. SSL musi pozostać włączony. [Połączenia i ograniczenia Supabase](https://supabase.com/docs/guides/database/connecting-to-postgres).

`backend/vercel.json` wybiera region `dub1` (Dublin / `eu-west-1`), zgodny z regionem bazy użytej w tym wdrożeniu. Utrzymywanie backendu blisko bazy ogranicza opóźnienia podczas migracji i startu Hibernate. Przy bazie w innym regionie dostosuj to ustawienie. [Regiony Vercela](https://vercel.com/docs/regions).

## 2. Zarezerwuj projekty i adresy Vercel

Utwórz dwa projekty połączone z repozytorium GitHub. Ich stabilne domeny produkcyjne będą potrzebne w zmiennych środowiskowych, przykładowo:

- frontend: `https://trening-app.vercel.app`;
- backend: `https://trening-api.vercel.app`.

Wartości poniżej są przykładami — użyj własnych adresów. Jeżeli najpierw utworzysz projekty bez kompletnych zmiennych i pierwszy build nie przejdzie, uzupełnij je i wykonaj **Redeploy**.

| Ustawienie projektu | Frontend | Backend |
|---|---|---|
| Root Directory | `frontend` | `backend` |
| Framework Preset | Vite | Container |
| Node.js Version | 22.x | nie dotyczy; JDK/JRE 21 w obrazie |
| Install Command | `npm ci` | obsługiwane przez Dockerfile |
| Build Command | `npm run build` | obsługiwane przez Dockerfile |
| Output Directory | `dist` | nie dotyczy |
| Plik kontenera | nie używać Dockerfile frontendu | Dockerfile backendu |
| Git / Production Branch | `main` | `main` |

W obu projektach wybierz `main` jako Production Branch. Sam push lub scalenie brancha nie zmienia automatycznie tego ustawienia w istniejących projektach.

Docelowy branch ustawisz w **Settings → Environments → Production → Branch Tracking**. Jeśli panel zgłasza „No deployments found”, najpierw uzupełnij poniższe zmienne Production i wykonaj pierwsze wdrożenie aktualnego lokalnego `main` przez CLI. Następnie ponów ustawienie Branch Tracking. Przed wdrożeniem sprawdź, czy wymagane zmiany są już scalone i wypchnięte do `main`; ponowne wdrożenie starszego commita nie pobiera nowego kodu. [Wybór brancha i ręczne wdrożenia Vercela](https://vercel.com/docs/git).

Przy wdrażaniu przez Vercel CLI uruchamiaj polecenia z katalogu głównego repozytorium i wybieraj istniejący projekt przez `--project`. Ustawienia projektu zachowują właściwy Root Directory (`backend` albo `frontend`). Repozytorium zawiera `.vercelignore`, który wyklucza lokalne pliki `.env*`, zależności, wyniki kompilacji i logi z wysyłanego źródła; same reguły `.gitignore` nie zastępują tej konfiguracji. Przed pierwszym wysłaniem sprawdź listę plików poleceniem `vercel deploy --project <NAZWA_PROJEKTU> --prod --dry --json`. Manifest powinien zawierać kod, migracje i konfigurację budowania, a w backendzie także `Dockerfile`, `.dockerignore`, `pom.xml`, `mvnw` oraz `.mvn/wrapper/maven-wrapper.properties`. Nie powinien zawierać rzeczywistych plików środowiska ani katalogów `target`, `dist` i `node_modules`. [Wykluczenia plików Vercel](https://vercel.com/docs/deployments/vercel-ignore), [podgląd manifestu przed wdrożeniem](https://vercel.com/changelog/dry-run-deployments-with-vercel-cli).

Po zalogowaniu przez `vercel login`, sprawdzeniu aktywnego lokalnego brancha oraz uzupełnieniu zmiennych obu projektów wykonaj z katalogu głównego repozytorium (podstaw własne nazwy istniejących projektów):

```powershell
git switch main
vercel deploy --project aplikacja-trenerska-api --prod --meta githubDeployment=1 --meta githubCommitRef=main
vercel deploy --project aplikacja-trenerska-frontend --prod --meta githubDeployment=1 --meta githubCommitRef=main
```

CLI wysyła bieżące pliki lokalne; parametr `githubCommitRef` opisuje branch i nie przełącza kodu. Opcja `--prod` używa zmiennych Production, również gdy branch nie jest jeszcze przypięty w panelu. Jeżeli konto ma kilka zespołów, wskaż właściwy przez `--scope <SLUG_ZESPOLU>`. [Wdrożenia produkcyjne i powiązanie z Git](https://vercel.com/docs/cli/deploy).

## 3. Ustaw backend w Vercel

W **Settings → Environment Variables** projektu backendowego dodaj zmienne dla środowiska **Production**. W panelu wpisuje się wartości bez zewnętrznych cudzysłowów. Wzór ze wszystkimi ustawieniami znajduje się w [backend/.env.production.example](../backend/.env.production.example); plik jest przykładem i nie jest automatycznie importowany do panelu.

| Zmienna | Wartość / znaczenie |
|---|---|
| `PORT` | `8080` |
| `SPRING_PROFILES_ACTIVE` | `prod` — bez `dev` i `docker` |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://<TRANSACTION_POOLER_HOST>:6543/postgres?sslmode=require&prepareThreshold=0&currentSchema=training_app` |
| `SPRING_DATASOURCE_USERNAME` | użytkownik z Transaction poolera, zwykle `postgres.<PROJECT_REF>` |
| `SPRING_DATASOURCE_PASSWORD` | hasło bazy |
| `SPRING_FLYWAY_URL` | `jdbc:postgresql://<SESSION_POOLER_HOST>:5432/postgres?sslmode=require&currentSchema=training_app` |
| `SPRING_FLYWAY_USER` | użytkownik z Session poolera |
| `SPRING_FLYWAY_PASSWORD` | hasło użytkownika migracji |
| `APP_JWT_SECRET` | własny losowy sekret, co najmniej 32 bajty; ten sam dla wszystkich instancji backendu |
| `APP_FRONTEND_URL` | dokładny adres frontendu HTTPS, np. `https://trening-app.vercel.app` |
| `APP_CORS_ALLOWED_ORIGINS` | opcjonalnie dodatkowe dokładne originy rozdzielone przecinkami; bez `*` i bez ścieżek |
| `APP_MAIL_MODE` | `smtp` (domyślnie); `log` to techniczny transport zapisujący linki w logach bez wysyłki |
| `APP_MAIL_FROM` | zweryfikowany u dostawcy adres nadawcy; wymagany w trybie `smtp` |
| `SPRING_MAIL_HOST` | host zewnętrznego SMTP |
| `SPRING_MAIL_PORT` | port SMTP, np. `587` dla STARTTLS |
| `SPRING_MAIL_USERNAME` | login SMTP |
| `SPRING_MAIL_PASSWORD` | hasło lub klucz SMTP |
| `SMTP_AUTH` | zwykle `true`, zgodnie z dostawcą |
| `SMTP_STARTTLS_ENABLE` | `true` dla serwera korzystającego z STARTTLS |
| `SMTP_SSL_ENABLE` | `false` przy STARTTLS na 587; `true` dla implicit TLS na 465 |

Profil `prod` ustawia domyślnie jedną konekcję Hikari na instancję, bez utrzymywania bezczynnych połączeń. Flyway i Hibernate korzystają ze schematu `training_app`; Swagger jest wyłączony. Brak wymaganych ustawień zatrzymuje uruchomienie zamiast użyć lokalnych danych. Nie łącz profilu `prod` z `dev` ani `docker`.

### Transport poczty

Lokalny Docker używa SMTP i Mailpit. Rejestracja, reset hasła i usunięcie konta działają przez wiadomość oraz jednorazowe potwierdzenie; typ skrzynki nie zmienia przepływu aplikacji.

Backend obsługuje również techniczny transport `APP_MAIL_MODE=log`. Wtedy nie łączy się z SMTP, a link zapisuje jako `[MAIL LINK]` w prywatnych logach. Link jest poufny i nie jest zwracany przez API. Nie jest to wysyłka e-mail. Aby dostarczać wiadomości użytkownikom, ustaw `APP_MAIL_MODE=smtp`, uzupełnij nadawcę i dane SMTP oraz wdroż backend ponownie. Frontend nie wymaga zmiennej wybierającej transport poczty.

### Wysyłka przez SMTP

Zmienne `APP_MAIL_FROM`, `SPRING_MAIL_*` i `SMTP_*` z tabeli dotyczą wariantu `APP_MAIL_MODE=smtp`.

Dla SMTP z szyfrowaniem od początku połączenia, zwykle na porcie `465`, ustaw zamiast STARTTLS `SMTP_SSL_ENABLE=true` i `SMTP_STARTTLS_ENABLE=false`, zgodnie z wymaganiami dostawcy. Przy standardowym wariancie portu `587` pozostaw STARTTLS i uwierzytelnienie włączone.

Nie kopiuj lokalnego `.env.example` do panelu bez zmian. Lokalna konfiguracja używa Mailpit i profilu `dev`, który tworzy znane konto `dev@example.test`. Profil `prod` nie tworzy tego konta. Wyłączenie `dev` nie usuwa konta utworzonego wcześniej, dlatego korzystaj z nowej bazy wdrożeniowej.

Nie dodawaj sekretów do GitHub ani do zmiennych z prefiksem `VITE_`. Dostęp do danych JDBC oraz wysyłka wiadomości są zadaniem backendu. Ustawienia SMTP w Supabase Auth nie konfigurują Spring Mail. `APP_FRONTEND_URL` jest automatycznie dozwolonym originem CORS; dodatkową listę ustawiaj tylko dla innych konkretnych domen aplikacji.

Po zapisaniu zmiennych wdroż backend i sprawdź:

```text
https://<BACKEND>.vercel.app/api/health
```

Oczekiwane: JSON z `status: "UP"`. Następnie sprawdź logi startu i migracji. Endpoint health potwierdza działanie procesu; rzeczywisty odczyt danych należy sprawdzić po zalogowaniu przez katalog ćwiczeń.

Używaj stabilnego adresu produkcyjnego backendu. Jeżeli Vercel Deployment Protection wymaga logowania do Vercel przed dostępem do API, trzeba odpowiednio skonfigurować dostęp do produkcyjnej domeny backendu; odpowiedź logowania Vercel nie jest odpowiedzią naszego API.

## 4. Ustaw frontend w Vercel

W projekcie frontendowym ustaw dla **Production**:

```dotenv
VITE_API_URL=https://<BACKEND>.vercel.app
```

Podaj wyłącznie origin backendu: bez końcowego `/api`, ścieżki, parametrów i fragmentu. Dla obecnej produkcji jest to `https://aplikacja-trenerska-api.vercel.app`. Wybierz **Type: Config**, **Environment: Production** i zachowaj prefiks `VITE_`: frontend odczytuje tę zmienną, a publiczny adres API trafia do paczki przeglądarkowej. Na Vercel wymagane jest HTTPS. Build sprawdza ustawienie i zgłasza błąd, jeżeli jest niepoprawne lub go brakuje.

Zapisany wcześniej typ Secret ukrywa bieżącą wartość w edytorze; puste pole nie oznacza braku wartości w działającym wdrożeniu. Secret nie można zmienić w Config bezpośrednio: usuń tylko dotychczasowe `VITE_API_URL` i dodaj je ponownie z powyższym adresem jako Config / Production. Hasła bazy oraz `APP_JWT_SECRET` pozostają typu Secret. [Typy zmiennych i edycja](https://vercel.com/docs/environment-variables/sensitive-environment-variables#edit-environment-variables).

Zmienne są zapisywane w paczce podczas budowania frontendu. Po zmianie `VITE_API_URL` wykonaj **Redeploy**. Nie wystarczy odświeżyć kartę przeglądarki. Sposób dostarczenia wiadomości konfiguruje wyłącznie backend.

`frontend/vercel.json` zapewnia fallback SPA dla bezpośrednich wejść na `/profil`, `/plany` i strony potwierdzeń. API jest wywoływane bezpośrednio pod domeną z `VITE_API_URL`, więc nie trzeba ręcznie wpisywać domeny backendu do reguł rewrite ani ustawiać kluczy Supabase we frontendzie. Dla tego wariantu CORS backendu musi zawierać origin frontendu.

Lokalne Vite i Docker zachowują dotychczasowe działanie: przy pustym `VITE_API_URL` korzystają ze względnego `/api` i lokalnego proxy.

## 5. Sprawdź wdrożenie

- [x] PR #1 scalony; oba projekty mają produkcyjne READY dla `7091252`, publiczne adresy HTTPS i branch `main`.
- [x] Backend działa z profilem `prod`; `/api/health` zwraca `UP`. Logi 5.12 potwierdzają wykonanie V9/V10 i kolejny start na wersji 10 bez ponawiania migracji. Profil produkcyjny nie tworzy konta developerskiego.
- [x] Zapytanie logowania losowym nieistniejącym kontem zwraca `401` po odczycie bazy Supabase.
- [x] Bez JWT chronione API zwraca `401`; 5.12 sprawdzono plany, agendę kalendarza i statystyki. Widoki `/kalendarz` i `/admin` kierują anonimowego użytkownika do logowania. Wcześniejsze sprawdzenia pozostałych endpointów opisuje historia S3.
- [x] CORS dopuszcza adres frontendu, a żądanie z obcego originu odrzuca kodem `403`.
- [x] Frontend zwraca `200` dla `/`, `/kalendarz`, `/statystyki` i `/kalkulatory`. Paczka zawiera moduły S4 i właściwy adres API; `VITE_API_URL` ma typ Config i zakres Production.
- [x] Prywatny schemat `training_app` jest na V10. Katalog 48 ćwiczeń i uprawnienia schematu potwierdzono podczas kontroli przed wdrożeniem S4; kopie danych pozostają poza repozytorium.
- [x] Po redeployu formularz logowania w przeglądarce obsługuje odpowiedź API dla nieistniejącego konta bez błędów JavaScript i CORS.
- [ ] Na osobnym fikcyjnym koncie online: rejestracja zapisuje link w prywatnych logach, potwierdzenie aktywuje konto i można się zalogować.
- [ ] Po zalogowaniu online: katalog pokazuje ćwiczenia i można utworzyć, odczytać, edytować oraz usunąć własny plan.
- [ ] Online: reset hasła działa, a wcześniejsza sesja traci dostęp.
- [ ] Online: usunięcie konta wymaga hasła i potwierdzenia przez jednorazowy link.
- [ ] Podczas powyższych testów w przeglądarce nie występują błędy CORS ani próby połączenia z `localhost`.

Powyższy stan uwzględnia wdrożenie S4 i kontrolę po redeployu z 5.12.2026; wcześniejsze wdrożenia pozostają opisane w sekcjach historycznych. Pełne scenariusze konta, planów i modułów S4 sprawdzono lokalnie w zakresie testów integracyjnych i smoke. Przed publikacją przeszło po **367 testów backendu na PostgreSQL 17 i TimescaleDB**, pełny zestaw H2, **42 testy frontendu**, lint, build i regresje UI. Izolowany profil produkcyjny przeszedł test migracji V1–V10 oraz przepływów konta, planu, sesji, kalendarza i udostępniania. Zaznaczenie kontroli infrastruktury nie zastępuje otwartych pozycji pełnego odbioru online na osobnym koncie.

Weryfikację linków i usuwania wykonuj wyłącznie na własnym koncie testowym, po jednoznacznym przypisaniu linku do tego konta. Lokalne skrypty smoke są przeznaczone do lokalnego stacku i Mailpit; nie uruchamiaj ich przeciw produkcji.

## Zmiany bazy w zespole

1. Dodaj kolejny plik w `backend/src/main/resources/db/migration`, np. `V11__add_plan_ratings.sql`. Uzgodnij numer z zespołem, aby dwa PR-y nie dodały różnych migracji o tej samej wersji. Zastosowanych migracji SQL i Java nie edytuj — poprawka dostaje nowy numer. V5–V7 obsługują progres i trenera, V8 administratora i blokady kont, V9 kalendarz i udostępnianie, a V10 identyfikatory sesji treningowych. Flyway zapisuje wykonane wersje i ich sumy kontrolne. [Migracje wersjonowane](https://documentation.red-gate.com/fd/versioned-migrations-273973333.html).
2. W migracji dodaj `CREATE TABLE`, `ALTER TABLE` lub indeksy oraz odpowiednie zmiany encji i kodu. Nie wpisuj na sztywno schematu `public`: produkcyjny schemat `training_app` ustawia konfiguracja. Hibernate ma `ddl-auto=validate`, więc sam nie tworzy tabel.
3. Sprawdź zmianę lokalnie w Dockerze i testach, również na bazie z istniejącymi danymi. Zmiana schematu i korzystający z niej kod powinny znaleźć się w tym samym PR.
4. Po scaleniu do `main` Vercel wdraża backend. Przy jego starcie Flyway wykonuje brakujące migracje w Supabase, przez połączenie sesyjne na porcie `5432`. Nie trzeba ręcznie tworzyć tabel w panelu. Po wdrożeniu sprawdź logi Flyway i `/api/health`; błąd migracji zatrzymuje start aplikacji.

Do zwykłej pracy nad kodem i migracjami członkowie zespołu nie potrzebują dostępu do Supabase ani hasła produkcyjnej bazy. Każdy korzysta z własnego lokalnego Dockera, a dane połączenia produkcyjnego są zapisane w Vercelu. Dostęp do panelu Supabase można nadać osobom zajmującym się podglądem danych, kopiami i administracją; służą do tego osobne zaproszenia i role, a nie wspólne konto. [Dostęp zespołu w Supabase](https://supabase.com/docs/guides/platform/access-control).

Migracje powinny być krótkie i zgodne z poprzednią wersją działającego backendu. Najpierw dodawaj nowe struktury, a usuwanie starych lub długie przeliczenia danych planuj osobno. Cofnięcie wersji kodu w Vercelu nie cofa automatycznie zmian w bazie; zmiany usuwające dane wymagają wcześniejszej kopii i osobnego planu.

## Preview i kolejne migracje

Preview powinno mieć osobną bazę lub projekt Supabase, osobny sekret JWT i adres frontendu w `APP_FRONTEND_URL`/CORS. Nie podłączaj przypadkowych preview z migracjami i operacjami usuwania do produkcyjnej bazy. Dopuszczaj konkretne domeny preview zamiast wszystkich `*.vercel.app`.

Mała pula połączeń jest ustawiona w profilu produkcyjnym, ponieważ Vercel może uruchamiać kilka instancji backendu. Flyway używa osobnego połączenia sesyjnego; nie kieruj jego migracji przez transaction pooler. Przy większym ruchu warto wydzielić migracje do pojedynczego kroku wdrożeniowego, a w runtime zostawić walidację schematu.

Zapytania operatora, np. zmiana roli trenera, muszą używać właściwego schematu. Przy pracy w SQL Editor ustaw `SET search_path TO training_app, public;`, a przy uruchamianiu skryptu `tools/set-user-role.sql` ustaw taki sam `search_path` dla połączenia operatora.

Migracje V5–V7 dodają progres i grupy trenera. V5/V6 są zgodne ze zwykłym PostgreSQL. Migracja Java V7 sprawdza dostępność TimescaleDB i tworzy prawdziwe hypertabele `exercise_results` oraz `body_metrics` tam, gdzie rozszerzenie jest dostępne (lokalny Compose). Na Supabase PostgreSQL 17 pozostawia zwykłe tabele z indeksami. API i funkcje są takie same w obu wariantach; nie trzeba zmieniać panelu Supabase. Jest to wariant uzgodniony 19.11.2026. [Ograniczenie Supabase](https://supabase.com/docs/guides/database/extensions/timescaledb).

V7 jest migracją wersjonowaną: przeniesienie później istniejącej bazy bez rozszerzenia do hostingu TimescaleDB wymaga nowej migracji konwertującej tabele. Ponowny start nie uruchomi wykonanej V7 drugi raz.

## Weryfikacja lokalna konfiguracji

```powershell
cd backend
.\mvnw.cmd test
cd ../frontend
npm ci
npm run build
npm run lint
npm test
```

Testy nie wymagają produkcyjnego Supabase ani SMTP. Dostęp do kont Vercel/Supabase i pierwsze zdalne wdrożenie wykonuje się osobno po uzupełnieniu paneli.

Test profilu produkcyjnego z katalogu głównego repozytorium (PowerShell 7 i uruchomiony Docker):

```powershell
pwsh -NoProfile -File tests/smoke-deployment.ps1
```

Skrypt buduje backend i tworzy własne tymczasowe kontenery PostgreSQL oraz Mailpit. Sprawdza port wskazany przez hosting, schemat `training_app`, migracje V1–V10, katalog, CORS, brak konta developerskiego, wyłączenie Swaggera i przepływ konta/planu przez SMTP. Po zakończeniu usuwa własne kontenery, sieć i obraz. Nie korzysta z istniejącej bazy Compose ani ze zdalnych kont. Połączenia JDBC/SMTP w tym izolowanym teście są celowo lokalne i bez TLS; test nie potwierdza połączenia TLS z rzeczywistym Supabase lub dostawcą SMTP. Wersję z V8 sprawdzono tym skryptem 19.11.2026; testy progresu i trenera opisuje [SPRINT3.md](SPRINT3.md).
