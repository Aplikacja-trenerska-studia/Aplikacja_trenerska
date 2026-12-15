# API aplikacji trenerskiej

Referencja dla programisty, zgodna z kontrolerami i DTO backendu. Wszystkie ścieżki poniżej są względne wobec backendu, lokalnie `http://localhost:8080`. Frontend lokalny używa proxy `/api`. API nie ma prefiksu wersji ani paginacji poza listą kont administratora.

## OpenAPI i Swagger

Po lokalnym uruchomieniu backendu:

- Swagger UI: `http://localhost:8080/swagger-ui` (przekierowanie do interfejsu).
- Specyfikacja JSON: `http://localhost:8080/api-docs`.
- W przycisku **Authorize** wpisz samo `accessToken`. Interfejs dodaje nagłówek `Authorization: Bearer <JWT>`.

Specyfikacja opisuje **56 operacji**: 54 dotychczasowe oraz odczyt pojedynczego ćwiczenia i ocenę planu. Schematy DTO mają pełne nazwy klas, aby profil użytkownika i konto administratora nie dzieliły błędnie schematu `UserResponse`. Konfiguracja dokumentacji nie zmienia reguł autoryzacji.

Profil `prod` wyłącza generowanie specyfikacji i Swagger UI. Dokumentację produkcyjnego kontraktu czytaj w tym pliku oraz w repozytorium; nie włączaj publicznego Swaggera do zwykłego wdrożenia. Test `productionDoesNotExposeGeneratedSpecificationOrSwaggerUi` sprawdza odpowiedzi `404` dla `/api-docs`, `/v3/api-docs` i `/swagger-ui/index.html`.

## Wspólne reguły

Żądania z treścią używają `Content-Type: application/json`. Odpowiedzi są JSON, poza udanymi operacjami `204`, które nie mają treści. Tworzenie planu, grupy, terminu i kopii udostępnionego planu zwraca `201` oraz względny nagłówek `Location`. Rejestracja, zapis wyników i zapis pomiaru zwracają `201` bez `Location`.

Właściciel danych wynika z aktywnego konta wskazanego przez JWT. Pola właściciela, roli i identyfikatory dzieci nie są wejściem do zapisu planu. Nieznane pola JSON nie służą do zmiany tych danych. `PUT /api/plans/{id}` i `PUT /api/schedule/{id}` wymagają kompletnego DTO, a nie częściowej poprawki.

| Format | Znaczenie |
|---|---|
| ID kont, planów, dni, ćwiczeń, grup, terminów | Liczba całkowita; używaj wartości zwróconej przez API, nie stałego ID katalogu. |
| ID serii, pomiaru, sesji | UUID jako tekst. |
| `Instant`, np. `time`, `createdAt` | ISO 8601 z czasem i strefą/offsetem, np. `2026-12-01T17:30:00Z`. Przechowywane pomiary są obcinane do mikrosekund. |
| `LocalDate`, np. kalendarz | `YYYY-MM-DD`, bez godziny i strefy. |
| enum | Dokładna wartość wielkimi literami. Nieznana wartość daje `400`. |
| ciężar, masa, obwody | Liczba JSON, nie tekst; kg i cm. Limity dziesiętne opisano przy module. |
| `null` | Brak wartości, np. niepodany obwód, nieaktywny token udostępniania, usunięty plan terminu. |

Koduj parametry URL, zwłaszcza `time`, strefy czasowe i tekst wyszukiwania. `from` i `to` wyników/pomiarów są opcjonalne i włączne. Kalendarz wymaga obu granic. Niepoprawny typ ID, brak wymaganego parametru lub nieczytelny JSON dają `400`.

Odpowiedzi `/api/` mają `Cache-Control: no-store`. JWT jest bezstanowym tokenem, ale backend przy każdym żądaniu sprawdza aktywność konta, jego aktualną rolę i wersję sesji w bazie. Nie ma endpointu odświeżania tokenu ani wylogowania po stronie serwera. Klient usuwa token przy wylogowaniu; po jego wygaśnięciu loguje się ponownie. Domyślna ważność JWT wynosi 24 h i jest konfigurowalna.

## Dostęp i błędy

Publiczne są wyłącznie `GET /api/health` oraz siedem operacji `POST /api/auth/*` wymienionych poniżej. Pozostałe wymagają `Authorization: Bearer <JWT>` i aktywnego, potwierdzonego, niezablokowanego konta.

| Moduł | Role |
|---|---|
| Profil, katalog, własne plany, udostępnianie, progres, współpraca, kalendarz, statystyki, kalkulatory | `USER`, `TRAINER`, `ADMIN` |
| `/api/groups/**` | Wyłącznie `TRAINER`, własna grupa |
| `/api/admin/**` | Wyłącznie `ADMIN` |

Role nie tworzą hierarchii. `ADMIN` nie ma dostępu do endpointów grup, a `TRAINER` do panelu administratora. Rola nie daje odczytu cudzego planu, terminu ani pomiarów przez prywatne endpointy. Podgląd udostępnionego planu wymaga aktywnego linku, a odczyt progresu przez trenera — zaakceptowanego członkostwa.

| Status | Kontrakt |
|---|---|
| `400` | Walidacja, błędny JSON/parametr/data, niewłaściwe powiązanie dnia lub ćwiczenia, zły/użyty/wygasły token wiadomości. |
| `401` | Brak poprawnej aktywnej sesji; przy logowaniu nieistniejące konto lub złe hasło. |
| `403` | Niewłaściwa rola; przy logowaniu konto niepotwierdzone albo zablokowane. Odrzucony CORS również może zwrócić `403`. |
| `404` | Nieistniejący lub cudzy zasób, niedostępny podopieczny, nieważny link udostępniania. |
| `409` | Konflikt stanu, limit grup/członków/terminów, konto z zajętym e-mailem lub ochrona administratora. |
| `503` | Awaria wysyłki podczas rejestracji lub żądania usunięcia konta. Zamawianie resetu i ponownej aktywacji zachowuje neutralne `200`. |

Błędy obsługiwane przez kontrolery i zabezpieczenia zawierają `message`. Błędy pól i parametrów zawierają ponadto opcjonalną mapę `errors`. Klient podejmuje decyzję na podstawie statusu i pól, nie zakłada stałego tekstu komunikatu.

```json
{
  "message": "Błąd walidacji",
  "errors": {"days[0].exercises[0].sets": "must be greater than 0"}
}
```

```json
{"message": "Nie znaleziono planu"}
```

Inne błędy protokołu, np. `405` dla niewłaściwej metody albo `415` dla nieobsługiwanego typu treści, mogą używać standardowej odpowiedzi Springa. Odpowiedź odrzucenia CORS nie musi być JSON. CORS przyjmuje dokładne skonfigurowane originy frontendu; nie jest zamiennikiem JWT.

## Stan procesu

Publiczny `GET /api/health` zwraca `200`:

```json
{"status":"UP","timestamp":"2026-12-01T17:30:00Z"}
```

`timestamp` jest bieżącym czasem UTC. Endpoint potwierdza obsługę żądania przez proces; nie wykonuje osobnej kontroli połączenia z bazą ani SMTP.

## Konta i profil

| Metoda i ścieżka | Wejście | Sukces | Dodatkowe błędy |
|---|---|---|---|
| `POST /api/auth/register` | `RegisterRequest` | `201 MessageResponse` | `400`, `409`, `503` |
| `POST /api/auth/login` | `LoginRequest` | `200 AuthResponse` | `400`, `401`, `403` |
| `POST /api/auth/confirm` | `{token}` | `200 MessageResponse` | `400` |
| `POST /api/auth/resend-confirmation` | `{email}` | `200 MessageResponse` | `400` |
| `POST /api/auth/forgot-password` | `{email}` | `200 MessageResponse` | `400` |
| `POST /api/auth/reset-password` | `{token,password}` | `200 MessageResponse` | `400` |
| `POST /api/auth/confirm-deletion` | `{token}` | `200 MessageResponse` | `400`, `409` |
| `GET /api/users/me` | — | `200 UserResponse` | standardowe `401`/`403` |
| `POST /api/users/me/deletion-request` | `{password}` | `200 MessageResponse` | `400`, `503`, standardowe `401`/`403` |

`RegisterRequest`:

```json
{"email":"athlete@example.test","password":"ExamplePass123!","displayName":"Anna Testowa"}
```

E-mail wymagany, poprawny, do 255 znaków; backend usuwa skrajne spacje i zapisuje małymi literami. `displayName` wymagany, 2–120 znaków przed normalizacją; zapis usuwa skrajne spacje. Nowe konto zawsze ma rolę `USER` i wymaga aktywacji. Duplikat e-maila daje `409`. Błąd dostarczenia wiadomości wycofuje rejestrację.

Hasła rejestracji i resetu mają 8–72 znaków, a dodatkowy limit BCrypt wynosi **72 bajty UTF-8**. Litery spoza ASCII mogą zajmować więcej niż jeden bajt. Logowanie i żądanie usunięcia wymagają niepustego hasła do 72 bajtów. `token` jest wymaganym tekstem do 128 znaków w DTO; prawidłowy token wiadomości ma 43 znaki base64url.

`LoginRequest` i odpowiedź:

```json
{"email":"athlete@example.test","password":"ExamplePass123!"}
```

```json
{
  "accessToken":"<JWT>",
  "tokenType":"Bearer",
  "expiresInMs":86400000,
  "user":{"id":12,"email":"athlete@example.test","displayName":"Anna Testowa","role":"USER"}
}
```

`GET /api/users/me` zwraca samo `user` z powyższego przykładu. `MessageResponse` ma pojedyncze pole `message`; nie zawiera JWT ani tokenu wiadomości.

Przepływ aktywacji: rejestracja → wiadomość → `POST /api/auth/confirm` z `{token}` → logowanie. Domyślna ważność linku: 24 h. Reset: `forgot-password` → wiadomość → `reset-password` → ponowne logowanie; ważność domyślnie 30 min. Usunięcie: prywatny `deletion-request` z bieżącym hasłem → wiadomość → publiczny `confirm-deletion`; ważność domyślnie 30 min.

Wiadomość danego typu można zamówić raz na 60 s. Kolejne żądanie w tym czasie zwraca sukces bez nowej wysyłki. Nowa wiadomość po tym czasie zastępuje poprzedni token tego typu. Tokeny są jednorazowe i w bazie przechowywane jako SHA-256. Potwierdzenie, reset i usunięcie kasują pozostałe tokeny konta. Reset hasła unieważnia wszystkie wcześniejsze JWT. Zmiana roli, blokada lub odblokowanie przez administratora także unieważniają wcześniejsze JWT danego konta.

`forgot-password` i `resend-confirmation` dają neutralny komunikat `200` dla poprawnego e-maila, również gdy nie ma pasującego konta albo zawiedzie SMTP. Nie oznacza to potwierdzenia wysyłki. Lokalny SMTP dostarcza wiadomości do Mailpit; transport `log` zapisuje linki wyłącznie w prywatnych logach, zgodnie z konfiguracją kont. Szczegóły: [ACCOUNTS.md](ACCOUNTS.md).

Usunięcie konta kasuje jego własne plany, wyniki, pomiary, grupy i relacje. Cudze niezależne kopie jego planów i wspólny katalog pozostają. Usunięcie ostatniego aktywnego administratora jest blokowane `409`.

## Katalog i instrukcje ćwiczeń

| Metoda i ścieżka | Sukces | Parametry / błędy |
|---|---|---|
| `GET /api/exercises` | `200 ExerciseResponse[]` | Opcjonalne `muscleGroup`, `type`, `q`; `400` dla błędów filtrów. |
| `GET /api/exercises/{id}` | `200 ExerciseResponse` | `400` dla błędnego typu ID, `404` dla nieznanego ćwiczenia. |

Filtry łączą się przez AND. `q` przeszukuje nazwę bez rozróżniania wielkości liter, do 160 znaków po `strip`; pusty nie ogranicza listy. Polskie znaki pozostają istotne. `%`, `_` i `\` są dosłowne. Lista jest sortowana po nazwie bez rozróżniania wielkości liter, z ID jako rozstrzygnięciem remisu; nie ma paginacji. Brak wyników: `[]`. Startowy katalog zawiera 48 ćwiczeń.

`type`: `STRENGTH`, `HOME`. `muscleGroup`: `CHEST`, `BACK`, `SHOULDERS`, `BICEPS`, `TRICEPS`, `FOREARMS`, `QUADRICEPS`, `HAMSTRINGS`, `GLUTES`, `CALVES`, `CORE`, `FULL_BODY`.

```text
GET /api/exercises?muscleGroup=CHEST&type=HOME&q=pompki
```

```json
{
  "id":123,
  "name":"Pompki klasyczne",
  "muscleGroup":"CHEST",
  "type":"HOME",
  "description":"Opis ćwiczenia z katalogu",
  "guide":{
    "key":"classic-push-up",
    "movementPattern":"HORIZONTAL_PUSH",
    "compound":true,
    "equipment":[],
    "instructions":["Instrukcja pozycji początkowej","Instrukcja wykonania ruchu"],
    "tips":["Wskazówka dotycząca wykonania"]
  }
}
```

Przykład ilustruje kształt DTO; wartości instrukcji i kluczy bierz z odpowiedzi. `description` i `guide` mogą być `null`. `guide.key` identyfikuje instrukcję i odpowiadającą jej lokalną ilustrację ćwiczenia, `movementPattern` opisuje wzorzec, `compound` ruch wielostawowy, a `equipment`, `instructions` i `tips` są tablicami tekstu. Rysunek z fazami i miniatura WebP są statycznymi zasobami frontendu; nazwy mięśni i etykiety faz pochodzą z wygenerowanego indeksu TypeScript, bez nowych pól backendowego DTO `guide`. Publiczny manifest `tools/exercise-media.manifest.json` opisuje pliki, prompty i źródła materiałów. API zwraca osobne instrukcje tekstowe i nie generuje obrazów. Instrukcje są dodatkiem odczytu katalogu, bez zmiany jego ID ani migracji danych. Materiały opisuje [EXERCISE_MEDIA.md](EXERCISE_MEDIA.md).

## Własne plany

| Metoda i ścieżka | Sukces | Dodatkowe błędy |
|---|---|---|
| `GET /api/plans` | `200 WorkoutPlanSummaryResponse[]` | — |
| `POST /api/plans` | `201 WorkoutPlanResponse`, `Location` | `400` |
| `GET /api/plans/{id}` | `200 WorkoutPlanResponse` | `400`, `404` |
| `PUT /api/plans/{id}` | `200 WorkoutPlanResponse` | `400`, `404` |
| `DELETE /api/plans/{id}` | `204` | `400`, `404` |
| `GET /api/plans/{id}/assessment` | `200 PlanAssessmentResponse` | `400`, `404` |

Wspólne `401`/`403` dotyczą każdej operacji. Cudzy i brakujący plan dają identyczne `404`. Lista jest od najnowszego `createdAt`, potem malejącego ID. Podsumowanie ma `id`, `name`, `description`, `createdAt`, `shared`.

POST i PUT przyjmują ten sam obiekt:

```json
{
  "name":"Trening A",
  "description":"Cykl dwóch dni",
  "days":[
    {"name":"Dzień A","exercises":[{"exerciseId":123,"sets":3,"reps":10,"weight":0}]}
  ]
}
```

| Pole | Walidacja |
|---|---|
| Nazwa planu i dnia | Wymagana, niepusta, do 120 znaków; `strip` przy zapisie. |
| `description` | Opcjonalny, do 2000 znaków. Pominięcie w PUT usuwa dotychczasowy opis. |
| `days` | 1–31, bez elementów `null`. |
| `days[].exercises` | 1–100 w każdym dniu, bez `null`. |
| `exerciseId` | Wymagane dodatnie ID istniejącego ćwiczenia. Powtórzenie ćwiczenia w planie jest dozwolone. |
| `sets`, `reps` | Wymagane dodatnie 32-bitowe liczby całkowite. |
| `weight` | Wymagane, 0–99999.99, maks. 2 miejsca dziesiętne; 0 = bez dodatkowego obciążenia. |

Odpowiedź szczegółowa:

```json
{
  "id":12,"name":"Trening A","description":"Cykl dwóch dni",
  "createdAt":"2026-12-01T16:00:00Z","shared":false,"shareToken":null,
  "days":[{
    "id":34,"name":"Dzień A","dayIndex":0,
    "exercises":[{
      "id":56,"orderIndex":0,"sets":3,"reps":10,"weight":0,
      "exercise":{"id":123,"name":"Pompki klasyczne","muscleGroup":"CHEST","type":"HOME","description":null,"guide":null}
    }]
  }]
}
```

Kolejność tablic wejściowych wyznacza indeksy od zera. PUT zastępuje wszystkie dni i wpisy; ich ID mogą się zmienić. Zachowuje ID planu, właściciela, `createdAt`, `shared`, `shareToken`. Klient powinien przyjąć nową odpowiedź. Nieudana walidacja lub nieznane ćwiczenie nie zostawia częściowego zapisu. Zapisy tego samego konta są serializowane blokadą użytkownika; ostatni udany PUT ustala zawartość, bez wersji konfliktów edycji.

Usunięcie planu usuwa jego dni i wpisy. Zachowuje historyczne wyniki, katalog, kopie na innych kontach i kalendarz z ostatnimi nazwami. Więcej szczegółów: [WORKOUT_PLANS_API.md](WORKOUT_PLANS_API.md).

### Ocena planu

```text
GET /api/plans/12/assessment?goal=GENERAL_FITNESS
```

`goal`: `GENERAL_FITNESS` (domyślnie), `STRENGTH`, `HYPERTROPHY`. Endpoint tylko odczytuje własny plan. Ocena dotyczy **jednego cyklu dni zapisanego w planie**, `scope=PLAN_CYCLE`; plan nie zawiera częstotliwości tygodniowej. Wynik 0–100 jest jawną heurystyką aplikacji, nie diagnozą, oceną techniki, gwarancją efektów ani przewidywaniem urazu. Różne cele zmieniają interpretację doboru serii i powtórzeń.

| Pole odpowiedzi | Kształt |
|---|---|
| `algorithmVersion`, `goal`, `scope` | Wersja reguł (`1.0`), wybrany cel, `PLAN_CYCLE`. |
| `score`, `maxScore`, `summary`, `assumptions` | Wynik, maksimum 100, opis i jawne założenia tekstowe. |
| `totals` | `days`, `exerciseEntries`, `distinctExercises`, `sets`, `reps`, `externalLoadVolume`. |
| `components[]` | `{code,title,score,maxScore,explanation}` — składowe sumujące się do wyniku. |
| `muscleGroups[]` | `{muscleGroup,sets,days,exerciseEntries}` — główne partie z katalogu; bez szacowania udziału mięśni pomocniczych. |
| `days[]` | `{dayId,dayIndex,name,exerciseEntries,sets,reps,externalLoadVolume}`. |
| `movementBalance` | `{pushSets,pullSets,otherSets,unknownSets}`. |
| `findings[]` | `{code,severity,title,description,observed,target,dayId,exerciseIds,suggestedExercises}`. |

`severity`: `INFO`, `SUGGESTION`, `WARNING`. `dayId` może być `null` dla uwagi do całego cyklu. `exerciseIds` i `suggestedExercises` są tablicami; sugestie używają pełnego `ExerciseResponse`. `reps` jest liczbą całkowitą dowolnej precyzji, pozostałe sumy serii 64-bitowe; objętość zewnętrzna = suma `sets × reps × weight`. Przy ciężarze 0 nie mierzy faktycznej pracy ciałem. Klient nie powinien utożsamiać braku wykrytej uwagi z oceną bezpieczeństwa treningu.

Składowe: pokrycie 7 obszarów 35 punktów, proporcja przejrzanych ruchów push/pull 25, serie/powtórzenia wobec celu 25, możliwość zapisania zaplanowanych danych przez API wyników 15. To reguły aplikacji; dokładne progi, wzory i ograniczenia: [PLAN_ASSESSMENT.md](PLAN_ASSESSMENT.md).

## Udostępnianie planów

| Metoda i ścieżka | Sukces | Dodatkowe błędy |
|---|---|---|
| `POST /api/plans/{id}/share` | `200 {shared,shareToken}` | `400`, `404` |
| `DELETE /api/plans/{id}/share` | `204` | `400`, `404` |
| `GET /api/shared-plans/{token}` | `200 SharedPlanResponse` | `404` |
| `POST /api/shared-plans/{token}/copy` | `201 WorkoutPlanResponse`, `Location` | `404` |

Wszystkie operacje wymagają sesji, również odczyt linku. Token udostępniania ma 43 znaki base64url. Ponowne włączenie aktywnego linku zwraca ten sam token; wyłączenie unieważnia go, następne włączenie tworzy nowy.

Podgląd ma `name`, `description`, `ownerName`, `createdAt`, `own`, `days` w kształcie dni własnego planu; nie ma ID planu, ID autora ani tokenu. Pokazuje bieżącą wersję źródła. Nieaktywny autor, błędny lub wyłączony token dają `404`. Kopia jest nowym prywatnym planem odbiorcy; każde udane kopiowanie tworzy nową kopię. Późniejsze zmiany źródła, wyłączenie linku i usunięcie autora nie zmieniają kopii.

Kopiowanie blokuje konta autora i odbiorcy w rosnącej kolejności ID, następnie ponownie sprawdza źródło, link i aktywność kont. Odczyt i kopia nie mogą ominąć wyłączenia linku oczekującego na blokadę. Szczegóły: [SPRINT4.md](SPRINT4.md#udostępnianie-planów).

## Serie i pomiary

| Metoda i ścieżka | Wejście / filtry | Sukces | Dodatkowe błędy |
|---|---|---|---|
| `POST /api/results` | `WorkoutResultRequest` | `201 ExerciseResultResponse[]` | `400`, `404` |
| `GET /api/results` | Opcjonalne `exerciseId`, `from`, `to` | `200 ExerciseResultResponse[]` | `400` |
| `DELETE /api/results/{id}` | Wymagany `time` | `204` | `400`, `404` |
| `POST /api/body-metrics` | `BodyMetricRequest` | `201 BodyMetricResponse` | `400` |
| `GET /api/body-metrics` | Opcjonalne `from`, `to` | `200 BodyMetricResponse[]` | `400` |
| `DELETE /api/body-metrics/{id}` | Wymagany `time` | `204` | `400`, `404` |

```json
{
  "time":"2026-12-01T17:30:00Z","planId":12,"planDayId":34,
  "sets":[{"exerciseId":123,"setNo":1,"reps":10,"weight":42.5}]
}
```

Plan musi należeć do konta, dzień do planu, a każde ćwiczenie do dnia. Można wykonać część zaplanowanych serii. `sets`: 1–500; `setNo`: 1–100; `reps`: 1–1000; `weight`: 0–2000, do 2 miejsc dziesiętnych. Para `exerciseId`/`setNo` nie może się powtarzać w jednym żądaniu. Cała sesja zapisuje się atomowo z jednym nowym `sessionId`; ponowienie POST zapisuje nową sesję, nie jest idempotentne.

```json
[{
  "id":"f511a928-d6e3-48bf-b659-662996762782",
  "sessionId":"2a89dfd8-c846-4f96-8fa4-b3a198c9a1db",
  "time":"2026-12-01T17:30:00Z","exerciseId":123,"exerciseName":"Pompki klasyczne",
  "setNo":1,"reps":10,"weight":42.5,"planName":"Trening A","dayName":"Dzień A"
}]
```

Nazwy wyniku są migawką, zachowywaną po edycji lub usunięciu planu. Nowy zapis o identycznym czasie ma nowy `sessionId`. Starsze dane, które nie przechowywały sesji, mają deterministyczny identyfikator zastępczy, taki sam w historii i statystykach.

```json
{"time":"2026-12-01T06:00:00Z","weightKg":75.25,"waistCm":82.5}
```

Pomiar wymaga `time` i co najmniej jednego pola: `weightKg` 10–500, `chestCm`/`waistCm`/`hipsCm` 10–300, `armCm` 5–150, `thighCm` 5–200. Maks. 2 miejsca dziesiętne. Odpowiedź dodaje UUID `id`; brakujące pomiary ma jako `null`.

Czas nowych wyników/pomiarów musi być pomiędzy `2000-01-01T00:00:00Z` a teraz +5 minut. Filtry dopuszczają lata 1–9999, a `from` nie może przekraczać `to`. Serie są sortowane po `time` malejąco, następnie `exerciseId`, `setNo`, `id` rosnąco; limit 2000. Pomiary: `time` malejąco, `id` rosnąco; limit 500. Zawęź daty, aby odczytać starszą historię.

Usuwanie wymaga **UUID i dokładnego `time` zwróconego przez API**, ponieważ jest to klucz złożony tabeli pomiarowej. Np. `DELETE /api/results/f511a928-d6e3-48bf-b659-662996762782?time=2026-12-01T17%3A30%3A00Z`. Usunięcie jednej serii zmienia agregaty jej sesji; nie kasuje innych serii.

## Grupy, zgoda i przypisania trenera

| Metoda i ścieżka | Wejście / filtry | Sukces |
|---|---|---|
| `GET /api/groups` | — | `200 GroupResponse[]` |
| `POST /api/groups` | `{name}` | `201 GroupResponse`, `Location` |
| `GET /api/groups/{groupId}` | — | `200 GroupResponse` |
| `DELETE /api/groups/{groupId}` | — | `204` |
| `POST /api/groups/{groupId}/members` | `{email}` | `200 GroupResponse` |
| `DELETE /api/groups/{groupId}/members/{userId}` | — | `204` |
| `POST /api/groups/{groupId}/assign-plan` | `{planId,userId?}` | `200 AssignmentResponse[]` |
| `GET /api/groups/{groupId}/members/{userId}/results` | Jak własna historia serii | `200 ExerciseResultResponse[]` |
| `GET /api/groups/{groupId}/members/{userId}/body-metrics` | Jak własna historia pomiarów | `200 BodyMetricResponse[]` |
| `GET /api/my-invitations` | — | `200 InvitationResponse[]` |
| `POST /api/my-invitations/{groupId}/accept` | Bez body | `204` |
| `DELETE /api/my-invitations/{groupId}` | Bez body | `204` |
| `GET /api/my-assignments` | — | `200 AssignmentResponse[]` |

Endpointy grup wymagają dokładnie `TRAINER`; ostatnie cztery operacje są dostępne dla wszystkich trzech ról. Wszystkie mają standardowe `401`/`403`. Błędne dane/filtry: `400`; cudza grupa, brak członkostwa lub zgody: `404`.

Nazwa grupy wymagana do 120 znaków; maks. 50 grup/trenera (`409`). Zapraszany e-mail do 255 znaków musi wskazywać aktywne konto **USER**, nie trenera ani administratora. Maks. 100 członków z oczekującymi na grupę (`409`). Zaproszenie jest w aplikacji, bez e-maila. Ponowne zaproszenie nie zeruje zaakceptowanej relacji.

`GroupResponse`:

```json
{
  "id":4,"name":"Grupa A","createdAt":"2026-12-01T10:00:00Z",
  "members":[{
    "userId":12,"displayName":"Anna Testowa","email":"athlete@example.test",
    "status":"PENDING","invitedAt":"2026-12-01T10:05:00Z","acceptedAt":null
  }]
}
```

`InvitationResponse`: `groupId`, `groupName`, `trainerName`, `status` (`PENDING`/`ACCEPTED`), `invitedAt`, `acceptedAt`. Lista pokazuje tylko relacje z aktywnym trenerem. Akceptacja jest idempotentna i dopiero ona pozwala trenerowi czytać wyniki/pomiary oraz przypisać plan. Usunięcie zaproszenia odrzuca je lub kończy współpracę. Inna zaakceptowana grupa tego samego trenera nadal daje dostęp przez tamtą grupę. Nieaktywny trener nie może otrzymać nowej akceptacji.

Przypisanie `{ "planId":12, "userId":15 }` wymaga własnego źródła i zaakceptowanego, aktywnego członka; bez `userId` obejmuje wszystkich takich członków grupy. Brak odbiorców: `409`; wskazana niedostępna osoba: `404`. Zmiana składu podczas uzyskiwania blokad daje `409`: odśwież grupę i ponów. Konta blokowane są rosnąco po ID, następnie grupa/członkostwa; stan zgody jest odczytywany ponownie pod blokadą.

`AssignmentResponse`: `id`, `planId` (ID kopii lub `null` po jej usunięciu), `planName`, `trainerName`, `groupName`, `userId`, `displayName`, `assignedAt`. Kopia należy do podopiecznego i jest niezależna od źródła. To samo źródło/osoba/grupa zwraca istniejącą kopię; po jej usunięciu następne przypisanie tworzy nową z aktualnego źródła. Usunięcie grupy/członkostwa kasuje metadane przypisań, zachowując kopie i progres.

## Kalendarz

| Metoda i ścieżka | Wejście / parametry | Sukces | Dodatkowe błędy |
|---|---|---|---|
| `GET /api/schedule` | Wymagane `from`, `to` | `200 ScheduledWorkoutResponse[]` | `400` |
| `GET /api/schedule/agenda` | Wymagane `date` | `200 AgendaResponse` | `400` |
| `POST /api/schedule` | `ScheduleRequest` | `201 ScheduledWorkoutResponse`, `Location` | `400`, `404`, `409` |
| `PUT /api/schedule/{id}` | `ScheduleRequest` | `200 ScheduledWorkoutResponse` | `400`, `404`, `409` |
| `POST /api/schedule/{id}/complete` | Opcjonalne `CompletionRequest` | `200 ScheduledWorkoutResponse` | `400`, `404`, `409` |
| `DELETE /api/schedule/{id}/complete` | — | `200 ScheduledWorkoutResponse` | `400`, `404` |
| `DELETE /api/schedule/{id}` | — | `204` | `400`, `404` |

```json
{"date":"2026-12-03","planId":12,"planDayId":34,"note":"Wieczorem"}
```

Własny plan i należący do niego dzień; `note` opcjonalna do 500 znaków, pusta po `strip` zapisywana jako `null`. Daty 2000-01-01–2100-12-31. Zakres GET maks. 92 dni łącznie z końcami. Maks. 10 terminów/dzień (`409`). PUT zachowuje wykonanie wpisu.

```json
{
  "id":7,"date":"2026-12-03","planId":12,"planDayId":34,
  "planName":"Trening A","dayName":"Dzień A","note":"Wieczorem",
  "completed":false,"completedAt":null
}
```

Terminy pamiętają pozycję dnia w planie oraz nazwy. Po pełnej edycji planu `planDayId` wskazuje nowy dzień o tej samej pozycji. Po usunięciu dnia `planDayId=null`; po usunięciu planu oba ID są `null`, a ostatnie nazwy pozostają.

Ręczne wykonanie: POST bez body, idempotentny. Automatyczne wykonanie po osobnym zapisie wyników: `{ "expectedPlanId":12, "expectedPlanDayId":34 }`. Backend pod blokadą konta weryfikuje powiązanie. Zmiana terminu/planu/dnia w innej karcie daje `409` bez oznaczenia; osobno zapisane wyniki pozostają. Cofnięcie wykonania usuwa `completedAt`. Samo oznaczenie nie zapisuje serii.

Agenda ma `{date,today:[],overdue:[],upcoming:[]}`. `today` obejmuje wszystkie wpisy z dnia; `overdue` niewykonane z poprzednich 14 dni; `upcoming` niewykonane z kolejnych 7 dni, maks. 10. W każdej tablicy kolejność data/id rosnąco. Przypomnienia to agenda dashboardu; backend nie ma cyklicznej wysyłki e-maili o terminach.

## Statystyki

| Metoda i ścieżka | Parametry | Sukces |
|---|---|---|
| `GET /api/stats/summary` | `weeks` 1–52, domyślnie 12; `zone`, domyślnie `Europe/Warsaw` | `200 StatsResponse` |
| `GET /api/stats/sessions` | `limit` 1–20, domyślnie 5 | `200 SessionResponse[]` |

Błędy zakresów lub nieznanej strefy `ZoneId`: `400`; dostęp `401`/`403`. Tygodnie od poniedziałku do niedzieli w podanej strefie, ostatni bieżący, puste tygodnie zawierają zera. Jedna sesja to jeden POST wyników. Objętość = suma `reps × weight`; ciężar 0 zwiększa liczbę serii i powtórzeń, nie objętość.

`StatsResponse` ma `from`, `to` (daty tygodni), `zone`, `summary`, `weeks`, `records`:

```json
{
  "from":"2026-11-30","to":"2026-12-06","zone":"Europe/Warsaw",
  "summary":{"sessions":1,"sets":1,"reps":10,"volume":425.00,"activeWeeks":1,"averageSessionsPerWeek":1.0},
  "weeks":[{"weekStart":"2026-11-30","sessions":1,"sets":1,"reps":10,"volume":425.00}],
  "records":[]
}
```

Rekordy obejmują całą historię bez względu na `weeks`. Każdy ma `exerciseId`, `exerciseName`, `maxWeight`, `maxWeightReps`, `maxWeightAt`, `estimatedOneRepMax`, `estimatedOneRepMaxAt`, `maxReps`, `maxRepsAt`, `totalSets`, `lastPerformedAt`. Ciężar maksymalny przy remisie wybiera większą liczbę powtórzeń; kolejne remisy zachowują pierwsze osiągnięcie. Dla samych serii z ciężarem 0 pola ciężaru/1RM mają `null`. Szacowany 1RM używa Epleya wyłącznie dla serii z dodatnim ciężarem i 1–20 powtórzeniami, zgodnie z zakresem kalkulatora; bez takiej serii pola 1RM mają `null`. Serie ponad 20 powtórzeń nadal zwiększają objętość, liczbę serii oraz rzeczywiste rekordy ciężaru i powtórzeń. Ostatnie sesje mają `sessionId`, `time`, `planName`, `dayName`, `exercises`, `sets`, `reps`, `volume` i są od najnowszej.

## Kalkulatory

```text
GET /api/calc/1rm?weight=100&reps=5
GET /api/calc/calories?sex=MALE&age=30&heightCm=180&weightKg=80&activity=MODERATE&goal=MAINTAIN
```

Obie operacje zwracają `200`, walidacja/brak parametrów `400`, dostęp `401`/`403`; niczego nie zapisują.

1RM: wymagane `weight` >0 i ≤2000 z maks. 2 miejscami, `reps` 1–20. Odpowiedź `{weight,reps,epley,brzycki,lombardi,percentages:[{percent,weight,reps}]}`. Wyniki do 0,1 kg; tabela od 100% do 50% co 5 punktów, ciężary do 0,5 kg. Dla jednego powtórzenia wszystkie wzory zwracają wejściowy ciężar.

Kalorie: wymagane `sex=MALE|FEMALE`, `age` 15–100, `heightCm` 100–250, `weightKg` 30–300 z maks. 2 miejscami, `activity=SEDENTARY|LIGHT|MODERATE|ACTIVE|VERY_ACTIVE`, `goal=LOSE|MAINTAIN|GAIN`. Współczynniki aktywności: 1.2/1.375/1.55/1.725/1.9. Mifflin-St Jeor; cel -15%/0/+10% TDEE. Białko odpowiednio 2.0/1.6/1.8 g/kg; tłuszcz 25% kalorii, reszta węglowodany. Odpowiedź `{bmr,tdee,targetCalories,calorieChange,activityFactor,macros:{proteinG,fatG,carbsG,proteinKcal,fatKcal,carbsKcal}}`. Zaokrąglenia mogą powodować niewielką różnicę sumy kcal makroskładników względem celu.

## Administrator

| Metoda i ścieżka | Wejście / parametry | Sukces | Dodatkowe błędy |
|---|---|---|---|
| `GET /api/admin/overview` | — | `200 OverviewResponse` | — |
| `GET /api/admin/users` | Opcjonalne `q`, `role`, `status`, `page`, `size` | `200 UserPage` | `400` |
| `PATCH /api/admin/users/{id}/role` | `{role:"USER"}` | `200 AdminUserResponse` | `400`, `404`, `409` |
| `PATCH /api/admin/users/{id}/block` | `{blocked:true}` | `200 AdminUserResponse` | `400`, `404`, `409` |

Każda operacja wymaga dokładnie `ADMIN`, standardowe `401`/`403`. Role: `USER`, `TRAINER`, `ADMIN`; status filtra `ACTIVE` (potwierdzony i niezablokowany), `PENDING` (niepotwierdzony i niezablokowany), `BLOCKED` (blokada niezależnie od potwierdzenia).

`q` do 255 znaków przed normalizacją, szuka e-maila lub nazwy bez rozróżniania wielkości liter; metaznaki LIKE dosłownie. Filtry łączą się przez AND. `page` od 0, domyślnie 0; `size` 1–100, domyślnie 20; `page × size ≤ Integer.MAX_VALUE`. Sortowanie `createdAt` i ID malejąco. `UserPage`: `{content:[],page,size,totalElements,totalPages}`.

Konto administratora w odpowiedziach ma `{id,email,displayName,role,enabled,blocked,createdAt}`; prywatny profil ma wyłącznie `{id,email,displayName,role}`. Zmiana roli wymaga potwierdzonego konta, a nadanie ADMIN również braku blokady. Nie można zmienić własnej roli, zablokować siebie ani odebrać ostatniego aktywnego administratora (`409`). Powtórzenie tej samej roli/blokady jest idempotentne. Rzeczywista zmiana unieważnia wcześniejsze JWT konta, zachowując dane.

`OverviewResponse`: `{users,activeUsers,trainers,admins,plans,results,groups}`; `results` liczy serie, nie sesje. Inicjalizacja pierwszego administratora i ochrona równoczesnych zmian: [ADMIN.md](ADMIN.md).

## Sprawdzenie kontraktu

W `backend`, z JDK 21:

```powershell
.\mvnw.cmd '-Dtest=OpenApiIntegrationTests,LogMailProductionIntegrationTests' test
```

Testy porównują specyfikację z rzeczywistymi mapowaniami wszystkich kontrolerów, pilnują opisów i unikalnych operationId, wyjątków publicznych, JWT dla pozostałych operacji, odpowiedzi `201`/`Location`, pustego `204`, wspólnego schematu błędów, opcjonalnego body wykonania terminu oraz rozdzielenia DTO profilu i administratora. Sprawdzają także obecność struktury oceny/instrukcji i wyłączenie dokumentacji w prawdziwym profilu `prod` na odizolowanej bazie testowej. Testy API poszczególnych modułów sprawdzają walidację, autoryzację, izolację danych i transakcje; ta referencja nie zastępuje ich wykonania.
