# WiFi KeyDock — harmonogram rozwoju

Stan na 30 grudnia 2026 r. · [English summary](#english-summary) · [Instrukcja](docs/instrukcja.md) · [Historia zmian](CHANGELOG.md)

**Wersja [2.3.0](releases/v2.3.0.md)** wprowadza diagnostykę Wi-Fi, opcjonalne rozpoznawanie SSID i import kodów QR z obrazów. [2.2.0](releases/v2.2.0.md) wprowadziła ekran Start, audyt haseł i wybór kolorów. Kolejnym celem jest tryb gościa.

## Plan wydań

Terminy są orientacyjne. Wersja stabilna trafi do aktualizatora po testach. Funkcje oznaczone jako eksperymentalne mogą przejść do późniejszego wydania.

| Wersja | Proponowany termin | Zakres | Co sprawdzimy przed wydaniem |
| --- | --- | --- | --- |
| 2.4.0 | Luty 2027 | Tryb gościa, skrót w widżecie, QR jako obraz, karta Wi-Fi w PDF | Blokada sejfu, zamknięcie kodu po czasie i przywrócenie jasności ekranu |
| 2.5.0 | Marzec 2027 | Automatyczne szyfrowane kopie i kosz usuniętych sieci | Odtworzenie danych na drugim urządzeniu, przerwany zapis i odzyskanie połączonego profilu |
| 3.0.0 | II kwartał 2027 | Opcjonalna integracja z MikroTikiem | Zgodność konfiguracji routera, utrata połączenia i faktyczne wygaśnięcie dostępu gościa |
| 3.1.0 | III kwartał 2027 | Opcjonalna integracja z Home Assistant | Uprawnienia do panelu, działanie po restarcie i powiadomienia bez haseł |

## Co sprawdziliśmy w 2.3.0

- [Instrukcja diagnostyki i importu QR](docs/instrukcja.md#diagnostyka-wi-fi) opisuje rozpoznawanie nazw, wybór profilu i przekazanie danych do Androida.
- [Kontrola APK](docs/releasing.md#automated-apk-checks) porównuje podpisany pakiet z poprzednim wydaniem. Testy rozróżniają wielkość liter, spacje i kilka profili o tej samej nazwie.
- **Próba dla 2.5.0.** Test na danych przykładowych potwierdził, że można zaszyfrować kopię przy otwartym sejfie, później zapisać same zaszyfrowane dane, a następnie odtworzyć profile z hasłem kopii. Kolejny krok to obsługa zmian między kopiami, zablokowanego sejfu i przerwanego zapisu. W 2.3.0 kopie nadal tworzy się [ręcznie](docs/instrukcja.md#ochrona-i-kopie).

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

[2.3.0](releases/v2.3.0.md) adds Wi-Fi diagnostics, optional SSID matching and QR image import. Backup scheduling is still planned for 2.5.0. The following targets are tentative.

| Target | Planned work |
| --- | --- |
| 2.4.0 · February 2027 | Guest QR timer, widget shortcut, image and PDF export, optional NFC experiment |
| 2.5.0 · March 2027 | Scheduled encrypted backups and recovery of deleted profiles |
| 3.0.0 · Q2 2027 | Optional MikroTik integration and router-enforced guest access expiry where supported |
| 3.1.0 · Q3 2027 | Optional Home Assistant integration, guest controls, QR panel and notifications |
