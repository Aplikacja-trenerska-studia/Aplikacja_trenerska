# Przykładowa historia użytkownika i współpraca z trenerem

Kwerendy dla istniejących, aktywnych kont `uzytkownik@example.com` (`USER`) oraz `trener@example.com` (`TRAINER`). Wymagają schematu `training_app` z migracjami do V10. Nie tworzą kont, nie zmieniają haseł ani ról i nie usuwają wcześniejszych danych. To jednorazowe skrypty operatora, poza migracjami Flyway i startem aplikacji.

## Uruchomienie

1. Wykonaj kopię bazy i sprawdź jej odtwarzanie. Przygotowanie tego zestawu poprzedził dump całej bazy Supabase i osobny dump `training_app` z 5 grudnia 2026. Prywatne kopie i dane połączenia są poza repozytorium; nie dodawaj ich do Gita.
2. W Supabase otwórz **SQL Editor → New query**. Wklej **całą** zawartość [seed-user-data.sql](seed-user-data.sql), od `BEGIN` do `COMMIT`, i wykonaj jako operator `postgres`. Adresy kont są na początku pliku. Nie wykonuj pojedynczych zaznaczonych instrukcji.
3. Zapisz wyniki końcowych zapytań: liczbę dodanych rekordów, ID planów oraz ścieżkę udostępnienia. Token udostępnienia powstaje losowo przy wykonaniu; link jest dostępny dla zalogowanych użytkowników.
4. Uruchom [inspect-user-data.sql](inspect-user-data.sql), aby sprawdzić podsumowania i rekordy. Przy zmianie adresu użytkownika popraw go również w tym pliku.
5. Zaloguj się do aplikacji jako użytkownik i odśwież strony. Potem zaloguj się jako trener, aby sprawdzić jego panel.

Skrypt działa w jednej transakcji. Błąd przerywa cały zapis; przy ręcznie pozostawionej przerwanej sesji wykonaj `ROLLBACK;` przed ponowieniem. Ponowne uruchomienie na koncie z tym zestawem lub kolidującymi nazwami zostanie zatrzymane. Nie kasuj w tym celu istniejącej historii. Kontrolowane są role, blokady, katalog ćwiczeń, limit grup, limit kalendarza i limity historii API. Sekwencje identyfikatorów mogą mieć przerwy po wycofanej transakcji, co jest normalnym zachowaniem PostgreSQL.

## Zakres danych

Daty są wyliczane względem dnia wykonania w strefie `Europe/Warsaw`. Historia obejmuje 16 tygodni, od poniedziałku sprzed 15 tygodni; wszystkie wyniki i pomiary są najpóźniej z chwili uruchomienia. Przyszłe daty występują wyłącznie w kalendarzu. Wcześniej w tygodniu liczby sesji są mniejsze, ponieważ przyszłe treningi nie są oznaczane jako wykonane.

Przy wykonaniu w sobotę 5 grudnia 2026 zestaw zawiera:

| Dane | Liczba / zakres |
|---|---|
| Plany użytkownika | 3: FBW, plan domowy i niezależna kopia planu trenera |
| Plan źródłowy trenera | 1, z takimi samymi dniami i ćwiczeniami jak przypisana kopia |
| Sesje treningowe | 48: treningi siłowe i 4 treningi domowe |
| Serie | 808, w 26 różnych ćwiczeniach, ze wszystkich 12 grup mięśniowych |
| Pomiary | 25: 17 kompletnych oraz 8 wpisów samej wagi |
| Kalendarz | 57: 48 wykonanych i 9 niewykonanych |
| Grupy trenera | 2: zaakceptowane członkostwo i osobne oczekujące zaproszenie |
| Przypisanie | 1, z powiązaniem źródła i kopii należącej do użytkownika |
| Udostępnianie | Plan domowy ma aktywny link; inne plany pozostają prywatne |

Historia zawiera stopniowy wzrost obciążeń, zmienną liczbę powtórzeń, tydzień przerwy oraz dwa lżejsze tygodnie. Każda sesja ma osobny `session_id`; wszystkie jej serie mają jednakowy czas i snapshot nazw planu oraz dnia. Ćwiczenia są odnajdywane po nazwach wspólnego katalogu, bez zakładania konkretnych ID.

Pomiary obejmują wagę, klatkę piersiową, talię, biodra, ramię i udo. Waga i talia stopniowo maleją, część pozostałych obwodów rośnie; drobne wahania zapobiegają sztucznej prostej na wykresie. Częściowe pomiary mają prawidłowe `NULL` w nieuzupełnionych polach.

## Statystyki i wykresy

Zestaw wypełnia wszystkie sześć podsumowań: liczbę treningów, serie, powtórzenia, objętość, aktywne tygodnie i średnią treningów na tydzień. Obsługuje zakresy 4, 12, 26 i 52 tygodni, również z pustymi tygodniami. Objętość to suma `powtórzenia × ciężar`, bez doliczania masy ciała.

Rekordy obejmują największy ciężar wraz z powtórzeniami, szacowane 1RM, najwięcej powtórzeń, daty tych osiągnięć, liczbę serii i ostatnie wykonanie. Dla wyciskania celowo występują różne rekordy: **80 kg × 3** wcześniej oraz **75 kg × 10** obecnie, co daje **100 kg szacowanego 1RM**. Starszy rekord ciężaru jest poza domyślnymi 12 tygodniami; rekordy nadal są liczone z całej historii. Ćwiczenia wyłącznie z masą ciała mają rekord powtórzeń i prawidłowy brak rekordu ciężaru/1RM.

Przykładowe podsumowania zweryfikowane dla 5 grudnia 2026, przy braku wcześniejszych danych na wskazanym koncie:

| Zakres | Treningi | Serie | Objętość (kg) | Aktywne tygodnie |
|---|---:|---:|---:|---:|
| 4 tygodnie | 13 | 214 | 74 600,00 | 4 |
| 12 tygodni | 35 | 582 | 183 280,00 | 11 |
| 26 tygodni | 48 | 808 | 238 490,00 | 15 |
| 52 tygodnie | 48 | 808 | 238 490,00 | 15 |

Wcześniejsza historia konta jest zachowana i również wchodzi do statystyk. Dane bieżącego i poprzedniego tygodnia zasilają porównanie objętości na stronie głównej. Ostatni trening zawiera wyciskanie z dłuższą historią, dzięki czemu domyślny wykres ciężaru ma wiele punktów.

## Gdzie sprawdzić funkcje

| Strona | Co sprawdzić |
|---|---|
| `/` | Bieżący tydzień, zmiana objętości, ostatnie treningi i agenda |
| `/plany` | 3 plany użytkownika, dni, kolejność ćwiczeń, docelowe serie/powtórzenia/ciężary |
| `/trening` | Możliwość wybrania każdego planu i dopisania nowego wyniku |
| `/progres` | Historia serii, filtr ćwiczenia i dat, wykres ciężaru, wszystkie 6 rodzajów pomiarów |
| `/statystyki` | Zakresy 4/12/26/52 tygodni, sześć podsumowań, tygodniowa objętość i wszystkie rekordy |
| `/kalendarz` | Wykonane treningi, dwa zaległe, dzisiejszy niewykonany i terminy za 1/3/5/7/14/35 dni |
| `/wspolpraca` | Zaakceptowana grupa, przypisany plan i osobne zaproszenie oczekujące na decyzję |
| `/trener` po zalogowaniu jako trener | Dwie grupy, podopieczny, przypisanie i odczyt jego wyników oraz pomiarów w zaakceptowanej grupie |
| `/udostepnione/<token>` | Podgląd udostępnionego planu domowego i możliwość skopiowania na inne konto |
| `/kalkulatory` | Formularze opisane poniżej; kalkulatory nie zapisują danych w bazie |

Nie akceptuj drugiego zaproszenia przed sprawdzeniem stanu oczekującego. Trener może odczytywać progres przez grupę zaakceptowaną; sama oczekująca grupa nie daje dostępu. Przy przypisywaniu innego planu użyj planu należącego do trenera, nie kopii użytkownika.

Przypomnienia w aplikacji są wyliczane z kalendarza — nie istnieje osobna tabela powiadomień ani automatyczna wysyłka przypomnień e-mail. Formularze kalkulatorów są bezstanowe, więc SQL ich nie uzupełni. Można ręcznie wpisać `75 kg / 10 powtórzeń` w 1RM (wynik `100 kg`) oraz wiek `25`, wzrost `180 cm`, wagę `80,15 kg`, płeć mężczyzna, umiarkowaną aktywność i utrzymanie w kalkulatorze kalorii. Wartości wieku i wzrostu są przykładowe, nie wynikają z profilu konta.

## Kopia i powrót do wcześniejszego stanu

Archiwa `database.dump` i `training_app.dump` są w formacie custom PostgreSQL, do odczytu przez [pg_restore](https://www.postgresql.org/docs/17/app-pgrestore.html), nie do wklejenia w SQL Editor. `manifest.json` zawiera rozmiary i sumy SHA-256. Pełne archiwum sprawdzono przez odczyt/dekompresję; osobny schemat aplikacji rzeczywiście odtworzono w izolowanym PostgreSQL 17 przed testami SQL i API.

Do odtworzenia samej aplikacji używa się `pg_restore --clean --if-exists --no-owner --no-acl --schema=training_app --dbname=<polaczenie-sesyjne> training_app.dump`. Najpierw zatrzymaj zapisy backendu i zrób dodatkową kopię aktualnego stanu. Hasła podawaj przez `PGPASSWORD`/plik `.pgpass`, a nie w argumentach czy repozytorium. Odtworzenie całego `training_app` cofnie również późniejsze zmiany innych kont, nie tylko ten zestaw. Pełny dump Supabase obejmuje także schematy zarządzane przez platformę; jego pełne odtworzenie wymaga osobnego uzgodnienia ról i rozszerzeń, nie należy go wgrywać w ciemno.

## Weryfikacja

Przygotowany zestaw wykonano na odtworzonej kopii PostgreSQL 17. Niezależny walidator porównał wyniki API z wyliczeniami z historii: wszystkie pola zakresów 4/12/26/52, rekordy i ich daty, agregację sesji, filtry progresu, pomiary, przypisania, uprawnienia grup i agendę. Wynik: **11/11 grup sprawdzeń, 47 żądań HTTP**. SQL nie był wykonywany na zdalnym Supabase; archiwa i raporty z testów są prywatne, poza repozytorium.

Dodatkowo przeszło **13/13 scenariuszy SQL**: ponowienie zestawu, nieprawidłowe i nieaktywne konta, przekroczenie limitów grup/kalendarza oraz wykonanie w poniedziałek i środę tuż po północy, w czwartek rano, w piątek i w sobotę. Odrzucone operacje zachowały liczby rekordów, a istniejące konta zachowały wszystkie pola. Osobno sprawdzono podgląd udostępnionego planu przez właściciela i odbiorcę oraz utworzenie niezależnej, prywatnej kopii. Dodatkowe kwerendy kontrolne również przeszły na tej kopii. Lokalne bazy i proces backendu użyte w testach zostały usunięte po zakończeniu weryfikacji.
