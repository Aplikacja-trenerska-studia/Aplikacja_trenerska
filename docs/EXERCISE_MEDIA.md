# Ilustracje i instrukcje ćwiczeń

Wspólnym źródłem 48 instrukcji i klasyfikacji ruchu jest [`exercise-guides.json`](../backend/src/main/resources/exercise-guides.json). Każdy wpis odpowiada dokładnie nazwie, typowi i partii mięśniowej ćwiczenia z migracji V4. Identyfikatory generowane przez bazę nie biorą udziału w dopasowaniu. Ćwiczenie spoza katalogu otrzymuje `guide: null`; aplikacja nie przypisuje mu podobnego ruchu ani ilustracji.

## Materiały i pochodzenie

Każde z 48 ćwiczeń ma własny, indywidualnie wygenerowany rysunek instruktażowy i miniaturę w `frontend/public/exercise-illustrations`:

- `<key>.webp` — pełna ilustracja 1536 × 1024 px, WebP lossless;
- `<key>-thumb.webp` — miniatura 640 × 427 px, jakość 90.

Rysunki mają białe tło, wyraźne czarne kontury, jasne ciało i pomarańczowe pola anatomiczne. Dwie duże sylwetki tego samego dorosłego modela pokazują pozycję początkową po lewej i fazę pracy po prawej. Burpee bez pompki ma pięć faz ułożonych w dwóch rzędach, 3 + 2, czytanych od lewej do prawej. Cała postać i potrzebny sprzęt mieszczą się w kadrze. Opisane etykiety faz i nazwy mięśni są osobnym tekstem interfejsu.

Ilustracje powstały osobno we wbudowanym `image_gen`, według wzorca przekazanego przez użytkownika i opisów konkretnych ćwiczeń. Pomocnicze źródła techniki i doboru mięśni, m.in. ACE, NASM i Mayo Clinic, są zapisane przy materiałach w manifeście. Rysunki objaśniają wybrane fazy ruchu; kroki wykonania, wskazówki i sprzęt pozostają osobnym poradnikiem. Oznaczenia mięśni są poglądowe i nie stanowią pełnej mapy ich aktywności.

Dwie fotografie editorial znajdują się w `frontend/public/images/editorial`: `training-studio.webp` i `equipment-detail.webp`, każda z wariantem `-thumb.webp`. Służą oprawie strony głównej i pulpitu.

Wszystkie WebPy są dostarczonymi lokalnymi zasobami frontendu. Aplikacja nie używa API generowania obrazów ani zewnętrznego API mediów podczas działania. Publiczny [`tools/exercise-media.manifest.json`](../tools/exercise-media.manifest.json) ma `generator: image_gen` i 50 wpisów: 48 rodzaju `exercise-illustration` oraz 2 rodzaju `editorial-photograph`. Zawiera tożsamość materiałów, ścieżki, wymiary, sumy SHA-256, zestaw promptów, informacje o źródłach oraz metadane faz i mięśni ilustracji.

Prywatne PNG ilustracji pozostają w ignorowanym `.tools/illustration-redesign/originals`, a oryginały fotografii editorial w `.tools/photo-redesign/originals`, poza publicznym frontendem i repozytorium.

## Zachowanie interfejsu

Lista ćwiczeń pobiera miniatury z odroczonym ładowaniem. Szczegóły pokazują pełną ilustrację z odnośnikiem „Powiększ ilustrację”, etykiety faz, trzy kroki wykonania, dwie wskazówki i sprzęt. Sekcja „Ilustracja i instrukcja” w planie oraz dzienniku treningowym korzysta z natywnego elementu `details`, obsługiwanego klawiaturą, i ładuje zawartość po rozwinięciu.

Legenda ma kolory i tekst: „Mięśnie główne” — `#e87532`; „Pomocniczo i stabilizacja” — `#f5bf91`. Druga pozycja pojawia się, gdy materiał wskazuje mięśnie pomocnicze. Nazwy wskazanych mięśni są dostępne jako tekst, aby informacja nie zależała wyłącznie od rozpoznania koloru. Etykiety faz i mięśni trafiają do wygenerowanego indeksu TypeScript frontendu, razem z dokładną tożsamością ćwiczenia. Nie dodają pól do backendowego DTO `guide` i nie wymagają migracji bazy.

Materiały są nieruchome. Miniatury dekoracyjne mają pusty tekst alternatywny, a ilustracje szczegółowe własny opis. Jeśli plik nie zostanie wczytany, interfejs pokazuje komunikat, a tekst instrukcji nadal jest dostępny. Nieznany klucz nie jest zamieniany na ilustrację innego ćwiczenia.

## Sprawdzenie i przygotowanie plików

Narzędzie [`tools/prepare-exercise-media.py`](../tools/prepare-exercise-media.py) sprawdza dostarczone zasoby albo konwertuje źródłowe PNG do WebP i miniatur. Nie generuje obrazów i nie wywołuje `image_gen`. Wymagany jest Python 3.10+ oraz Pillow 12.1.0 z [`tools/requirements-exercise-media.txt`](../tools/requirements-exercise-media.txt).

```powershell
python -m pip install -r tools/requirements-exercise-media.txt
python tools/prepare-exercise-media.py --check
python tools/prepare-exercise-media.py --contact-sheet
```

`--check` kontroluje manifest i zgodność dostarczonych plików. `--contact-sheet` zapisuje roboczy arkusz do przeglądu, domyślnie `backend/target/illustration-review/contact-sheet.jpg`; opcjonalnie przyjmuje inną ścieżkę. Arkusz nie trafia do frontendu.

Do konwersji przygotuj jeden folder z kompletem 50 zatwierdzonych źródeł PNG: 48 ilustracji i 2 fotografii editorial, nazwanych `<key>.png`, każde 1536 × 1024 px. Konwersja i odtworzenie indeksu frontendu:

```powershell
python tools/prepare-exercise-media.py --source-dir C:\sciezka\do\zrodel
python tools/prepare-exercise-media.py --write-index
```

`--source-dir` konwertuje dostarczone pliki i aktualizuje sumy kontrolne w manifeście. `--write-index` odtwarza `frontend/src/lib/exercise-guide-index.ts`, łącząc kanoniczną tożsamość ćwiczeń z metadanymi ilustracji. Zmiany instrukcji i tożsamości wprowadzaj w JSON katalogu, a etykiety faz i nazwy mięśni w metadanych materiałów. Publiczne WebPy wystarczają do zwykłego uruchomienia aplikacji, bez dostępu do prywatnych PNG.

## Kontrola interfejsu

Kontrola narzędziem `--check` przeszła dla **100 statycznych WebP, 22,57 MiB**: 48 ilustracji i 2 fotografie editorial wraz z miniaturami. Potwierdzono wymiary, sumy kontrolne, kompletność katalogu, dwie etykiety faz (pięć dla burpee) oraz zgodność faz i nazw mięśni z wygenerowanym indeksem frontendu. Produkcyjny build Docker, lint i **50/50 testów frontendu** przeszły; lokalny frontend `http://localhost:3000` odświeżono bez zmian backendu i bazy.

Test mediów i niezależny odbiór przy 1440 oraz 375 px zakończyły się powodzeniem. Obejmuje dekodowanie 48 miniatur i 48 pełnych ilustracji, osobne etykiety faz i mięśni, pięć faz burpee, powiększenie, legendę z tekstem, błąd pobrania obrazu, nieznane ćwiczenie oraz obsługę klawiatury. Faktycznie wykonane kontrole i ich zakres opisuje [SPRINT5.md](SPRINT5.md).

```powershell
npm --prefix frontend test
$env:APP_URL = 'http://127.0.0.1:5179'
node tests/smoke-exercise-media-ui.mjs
```

Test przeglądarkowy wymaga lokalnego frontendu i Playwright udostępnionego przez `NODE_PATH` albo `PLAYWRIGHT_MODULE`; żądania API są mockowane, a zrzuty trafiają do ignorowanego `backend/target/`. Przegląd rysunków i automatyczna kontrola emulowanego widoku mobilnego nie potwierdzają testu na fizycznym telefonie ani specjalistycznego odbioru techniki ćwiczeń.
