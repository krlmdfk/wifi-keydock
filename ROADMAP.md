# WiFi KeyDock — harmonogram rozwoju

Stan na 29 grudnia 2026 r. · [English summary](#english-summary) · [Instrukcja](docs/instrukcja.md) · [Historia zmian](CHANGELOG.md)

**Wydano [2.2.0](https://github.com/krlmdfk/wifi-keydock/releases/tag/v2.2.0)** z ekranem Start, pięcioma zakładkami, audytem haseł i wyborem kolorów. Najbliższy cel to rozpoznanie aktywnej sieci i dodanie profilu z kodu QR zapisanego w telefonie.

## Plan wydań

Terminy są orientacyjne. Wersja stabilna trafi do aktualizatora po testach. Funkcje oznaczone jako eksperymentalne mogą przejść do późniejszego wydania.

| Wersja | Proponowany termin | Zakres | Co sprawdzimy przed wydaniem |
| --- | --- | --- | --- |
| 2.3.0 | Styczeń 2027 | Rozpoznawanie sieci, diagnostyka Wi-Fi, import QR ze zdjęcia, automatyczna kontrola APK | Odmowa uprawnień, kilka profili o tej samej nazwie i aktualizacja z 2.2.0 |
| 2.4.0 | Luty 2027 | Tryb gościa, skrót w widżecie, QR jako obraz, karta Wi-Fi w PDF | Blokada sejfu, zamknięcie kodu po czasie i przywrócenie jasności ekranu |
| 2.5.0 | Marzec 2027 | Automatyczne szyfrowane kopie i kosz usuniętych sieci | Odtworzenie danych na drugim urządzeniu, przerwany zapis i odzyskanie połączonego profilu |
| 3.0.0 | II kwartał 2027 | Opcjonalna integracja z MikroTikiem | Zgodność konfiguracji routera, utrata połączenia i faktyczne wygaśnięcie dostępu gościa |
| 3.1.0 | III kwartał 2027 | Opcjonalna integracja z Home Assistant | Uprawnienia do panelu, działanie po restarcie i powiadomienia bez haseł |

## Najbliższe wydanie 2.3.0

1. **Rozpoznawanie sieci.** Wyróżnimy aktywną sieć na liście. Gdy kilka profili ma identyczny SSID, użytkownik wybierze właściwy wpis. Odmowa dostępu do danych Wi-Fi pozostawi dostęp do sejfu.
2. **Diagnostyka.** Pokażemy dostępne informacje o paśmie (2,4, 5 lub 6 GHz), sile sygnału, adresie IP, bramie i DNS. Przycisk „Połącz z siecią” ma uruchamiać połączenie z udziałem systemu Android.
3. **Import QR z galerii.** Po wybraniu obrazu aplikacja odczyta kod lokalnie i pokaże profil do zatwierdzenia. Przetestujemy błędne kody, znaki specjalne, WPA2, WPA3 i konflikt z istniejącym wpisem.
4. **Przygotowanie kopii.** Sprawdzimy, jak zapisywać zaszyfrowane kopie według harmonogramu bez przechowywania jawnego hasła. Do czasu wdrożenia automatyzacji pozostaje [ręczny eksport .keydock](docs/instrukcja.md#ochrona-i-kopie).

## Udostępnianie i odzyskiwanie danych

**2.4.0 · Tryb gościa.** Pełnoekranowy QR z opcją rozjaśnienia wyświetlacza zamknie się po 30, 60 lub 120 sekundach. Widżet otworzy aplikację i poprosi o odblokowanie przed pokazaniem kodu. Eksport obrazu lub karty PDF z nazwą firmy i logo będzie wymagał potwierdzenia. Odbiorca może odczytać hasło z kodu. Zamknięcie ekranu nie odbiera dostępu do sieci.

**Eksperyment NFC w 2.4.0.** Sprawdzimy zapis i odczyt na zgodnych urządzeniach. Jeśli obsługa będzie ograniczona, pozostaniemy przy QR. NFC będzie opcjonalne.

**2.5.0 · Kopie i kosz.** Użytkownik wybierze folder, częstotliwość i liczbę zachowywanych kopii. Aplikacja pokaże datę ostatniego udanego zapisu i ewentualny błąd. Sprawdzimy przywracanie starszych kopii, błędne hasło oraz brak miejsca. Kosz pozwoli odzyskać profil lub usunąć go trwale. Usunięcie jednego profilu nie może pozbawić pozostałych sieci wspólnego hasła.

## Integracje opcjonalne

**3.0.0 · MikroTik.** Zaczniemy od odczytu sieci i listy podłączonych urządzeń. Następnie sprawdzimy zmianę i rotację haseł, synchronizację punktów dostępowych oraz czasowe hasła dla gości. Dostęp czasowy udostępnimy tylko tam, gdzie router potrafi go zakończyć także po wyłączeniu telefonu. Zmiana ustawień routera będzie osobną, potwierdzaną operacją.

**3.1.0 · Home Assistant.** Planujemy własną integrację do włączania sieci gościnnej, nadawania dostępu na określony czas, prezentacji QR na dedykowanym panelu i automatyzacji dla gości. Powiadomienia o zmianie hasła mają informować o zdarzeniu bez ujawniania danych logowania.

Lokalny sejf, generator i audyt mają działać niezależnie od obu integracji.

## Kontrola każdego wydania od 2.3.0

- Automatycznie sprawdzimy identyfikator pakietu, wzrost numeru wersji, certyfikat wydawcy, sumę SHA-256 i minimalną wersję Androida. Jeśli pojawią się biblioteki natywne, sprawdzimy ich warianty dla ARM i x86 w wersjach 32- i 64-bitowych.
- Oddzielnie od kontroli pliku APK odnotujemy testy na urządzeniach i emulatorach wraz z wersją Androida i architekturą procesora. Sprawdzimy instalację od zera oraz aktualizację z zachowaniem PIN-u, profili i powiązań między nimi.
- Przed oznaczeniem wersji jako stabilnej sprawdzimy otwieranie sejfu, biometrię na zgodnym sprzęcie, odtworzenie kopii i działanie bez internetu. Po publikacji zweryfikujemy publiczny APK i opis zmian w aktualizatorze.

## English summary

[2.2.0](https://github.com/krlmdfk/wifi-keydock/releases/tag/v2.2.0) shipped with Home, tab navigation, password audits and color themes. The following targets are tentative.

| Target | Planned work |
| --- | --- |
| 2.3.0 · January 2027 | Connected network, Wi-Fi diagnostics, QR import from images, automated APK checks and backup feasibility tests |
| 2.4.0 · February 2027 | Guest QR timer, widget shortcut, image and PDF export, optional NFC experiment |
| 2.5.0 · March 2027 | Scheduled encrypted backups and recovery of deleted profiles |
| 3.0.0 · Q2 2027 | Optional MikroTik integration and router-enforced guest access expiry where supported |
| 3.1.0 · Q3 2027 | Optional Home Assistant integration, guest controls, QR panel and notifications |
