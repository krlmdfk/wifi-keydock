# WiFi KeyDock 2.3.0 • Android 8 lub nowszy

## Instalacja i aktualizacja

- **Pierwsza instalacja** — pobierz [WiFi-KeyDock-2.3.0.apk](https://github.com/krlmdfk/wifi-keydock/releases/download/v2.3.0/WiFi-KeyDock-2.3.0.apk), otwórz plik i potwierdź instalację. Uruchom **KeyDock 2** i utwórz PIN od 6 do 12 cyfr.
- **Wersja 1.2.0** — zachowaj starą aplikację i wykonaj kroki opisane poniżej.
- **Wersje 2.1.0 i 2.2.0** — wybierz **Pobierz i zainstaluj** w aplikacji i potwierdź instalację w Androidzie.
- **Wersja 2.0.0–2.0.3** — zainstaluj APK bez odinstalowywania aplikacji. Odinstalowanie lub wyczyszczenie danych usuwa lokalny sejf.

Jeśli instalator nie uruchamia się po pobraniu, pobierz [WiFi-KeyDock-2.3.0-instalacja.zip](https://github.com/krlmdfk/wifi-keydock/releases/download/v2.3.0/WiFi-KeyDock-2.3.0-instalacja.zip). Rozpakuj archiwum w menedżerze plików i otwórz plik APK. Archiwum z końcówką `-projekt.zip` zawiera kod źródłowy.

## Aktualizacje w aplikacji

Wersje 2.0.x otwierają pobieranie w przeglądarce. Otwórz APK 2.3.0 jeszcze raz ręcznie. Przy następnych wydaniach pobieranie i przekazanie pliku instalatorowi obsłuży KeyDock.

1. Po odblokowaniu wybierz **Aktualizacje → Sprawdź aktualizacje** albo poczekaj na monit. Automatyczne sprawdzanie działa po odblokowaniu, najwyżej raz na 15 minut. Możesz je wyłączyć przełącznikiem **Sprawdzaj po odblokowaniu**.
2. Przeczytaj opis i wybierz **Pobierz i zainstaluj**, **Później** (24 godziny) lub **Pomiń wersję**.
3. Jeżeli pojawi się przycisk **Otwórz ustawienia Androida**, zezwól na instalowanie z tego źródła dla **KeyDock 2** i wróć. Nazwa ustawienia zależy od telefonu. Możesz cofnąć zgodę po aktualizacji.
4. Poczekaj na zakończenie pobierania i weryfikacji. KeyDock sprawdza rozmiar, sumę SHA-256, identyfikator aplikacji, wersję i podpis. Po przejściu do aktualizacji sejf jest zablokowany.
5. Potwierdź aktualizację w instalatorze systemowym. Otwórz ponownie KeyDock 2. Pliku nie trzeba szukać w folderze Pobrane.

Jeśli instalacja zostanie przerwana, użyj **Spróbuj ponownie**. Jeśli pakiet nie przeszedł weryfikacji, zachowaj bieżącą wersję i sprawdź później, czy dostępne jest poprawione wydanie. Nie odinstalowuj aplikacji.

## Przenoszenie z 1.2.0

1. Zachowaj starą aplikację. Wersja 2 ma odrębny identyfikator i podpis. Po instalacji pojawi się ikona **KeyDock 2**.
2. Ustaw PIN liczący od 6 do 12 cyfr. Użyj innego kodu niż do odblokowania telefonu.
3. W starej aplikacji odczytaj nazwę sieci i hasło. W nowej wybierz **Dodaj sieć**, wpisz te dane i właściwy tryb zabezpieczeń. Wybierz **Zapisz sieć**. Możesz również zeskanować kod Wi-Fi z innego zaufanego urządzenia.
4. Zablokuj aplikację, odblokuj i sprawdź nazwę, hasło oraz QR. Przed usunięciem starej wersji sprawdź połączenie z routerem i zabezpiecz kopię danych. Obie wersje mogą zostać zainstalowane jednocześnie.

## GitHub

Na ekranie sieci lub w **Ustawieniach** przewiń poniżej sekcji **Aktualizacje**. Przycisk [WiFi KeyDock na GitHubie](https://github.com/krlmdfk/wifi-keydock) otwiera kod i dokumentację aplikacji. W menu **Nasze pozostałe projekty** znajdziesz cztery odnośniki.

- [SBC5 Control Center](https://github.com/krlmdfk/sbc5-control-center) — sterowanie chłodzeniem i monitorowanie Raspberry Pi 5.
- [SBC5 · Integracja Home Assistant](https://github.com/krlmdfk/sbc5-control-center-integration) — czujniki w panelach i automatyzacjach.
- [SBC5 RC · Wersje testowe](https://github.com/krlmdfk/sbc5-control-center-rc) — eksperymentalne wydania aplikacji i integracji.
- [Wszystkie repozytoria](https://github.com/krlmdfk?tab=repositories) — aktualna lista na GitHubie.

Link otwiera się w zewnętrznej aplikacji. Po powrocie odblokuj sejf ponownie.

## Start i audyt haseł

Po odblokowaniu na dole ekranu znajdziesz pięć zakładek. W **Ustawieniach** możesz wybrać kolor aplikacji — Szmaragd, Ocean lub Fiolet.

- Na ekranie **Start** dotknij liczby zapisanych sieci, aby otworzyć listę. Pod wykresem znajdziesz skróty QR dla maksymalnie trzech ulubionych sieci. Jeśli nie masz ulubionych, zobaczysz ostatnio dodane sieci.
- Licznik **Uwagi** obejmuje sieci ze słabym hasłem, powtórzonym hasłem lub przekroczonym terminem przypomnienia. Każda sieć liczy się tylko raz. **Otwórz audyt** pokaże te sieci albo całą listę, jeśli nie ma ostrzeżeń.
- W zakładce **Audyt** wybierz filtr pod wykresem. Sprawdzisz siłę i wiek hasła, powtórzenia i przypomnienia. Ocena jest orientacyjna i odbywa się na telefonie. Lista nie wyświetla haseł.
- Dwa celowo połączone pasma routera z jednym hasłem nie powodują ostrzeżenia o powtórzeniu. Jeśli niezależny profil używa tego samego hasła, ostrzeżenie pojawi się przy wszystkich tych sieciach.
- **Szczegóły** otwierają profil, a **Edytuj** pozwala zmienić wpis. Zmianę hasła na routerze wykonujesz osobno.

## Diagnostyka Wi-Fi

1. Na ekranie **Start** lub **Sieci** dotknij **Diagnostyka Wi-Fi** albo nazwy aktywnej sieci. Sprawdź pasmo 2,4, 5 lub 6 GHz, częstotliwość w MHz, siłę sygnału w dBm, IP, bramę i DNS. Kreska oznacza brak danych. Po zmianie połączenia wybierz **Odśwież**.
2. Jeśli chcesz widzieć nazwę sieci, wybierz **Rozpoznaj sieć**. Android może wymagać zgody na dokładną lokalizację podczas używania aplikacji oraz włączenia lokalizacji w telefonie. Odmowa pozostawia dostęp do sejfu. KeyDock nie pobiera współrzędnych GPS ani nie śledzi użytkownika w tle.
3. Jeżeli nazwa pasuje do kilku profili, wybierz odpowiedni wpis w diagnostyce. Przy jednym dopasowaniu aplikacja oznaczy profil na liście **Sieci**. Sama zgodność nazw nie potwierdza tożsamości routera.
4. W szczegółach profilu wybierz **Połącz z siecią**. Od Androida 11 po potwierdzeniu KeyDock przekazuje nazwę i hasło do systemowego okna zapisu lub aktualizacji sieci. Android decyduje o połączeniu. Tryb mieszany używa WPA2, a tryb WPA3 używa SAE. Na starszym Androidzie lub bez obsługi zapisu otwórz ustawienia Wi-Fi.

## Import QR z obrazu

Wybierz **Skanuj QR → Wybierz obraz**. Wskaż zdjęcie lub zrzut ekranu do 16 MB z jednym czytelnym kodem Wi-Fi WPA lub SAE. Po powrocie odblokuj sejf. KeyDock przetwarza obraz lokalnie i nie wymaga pełnego dostępu do galerii.

Sprawdź odczytaną nazwę, hasło i tryb zabezpieczeń. Jeżeli nazwa już występuje, dodaj etykietę. **Zapisz sieć** tworzy oddzielny profil. **Anuluj** pozostawia listę bez zmian. Obraz z kodem zawiera dane dostępu, więc chroń go tak jak hasło.

## Organizacja

Każdy z maksymalnie 200 profili może mieć własną etykietę, grupę, notatkę, tryb zabezpieczeń, ustawienia generatora i przypomnienie. Gwiazdka oznacza ulubione. Nazwa sieci musi odpowiadać nazwie w routerze, również pod względem wielkości liter. Używaj różnych etykiet dla takich samych nazw w różnych lokalizacjach.

**Przykład dwóch pasm**. Dodaj Dom_24 z hasłem. Podczas tworzenia Dom_5 wybierz **Połącz z hasłem innej sieci** i wskaż Dom_24. Zapisz. Podczas kolejnej zmiany hasła wybierzesz jedną sieć lub wszystkie powiązane. Wariant **Tylko tę** oddziela profil. Usunięcie jednego profilu pozostawia drugi. Sieć gościnna i urządzenia IoT powinny mieć własne hasła. Aplikacja nie zmienia konfiguracji MikroTika.

Możesz wpisać istniejące hasło o długości od 8 znaków do 63 bajtów UTF-8. Generator tworzy od 16 do 63 znaków. Ocena hasła jest orientacyjna. Skaner rozpoznaje kody Wi-Fi WPA i SAE. Sprawdź tryb po odczycie, bo kod WPA może oznaczać także tryb mieszany. Dostęp do aparatu jest opcjonalny. Obraz nie jest wysyłany na serwer.

**QR dla gościa i zablokuj** zamyka sejf i pokazuje jeden kod. Zamknij okno po zeskanowaniu. Osoba, która widzi kod, może poznać całe hasło. Schowek może zachować skopiowane hasło, jeżeli system odmówi dostępu po 30 sekundach. Kod QR powstaje na żądanie.

## Siła hasła

W generatorze, przy edycji sieci i przy tworzeniu kopii zobaczysz pasek z oceną **Słabe**, **Średnie** lub **Mocne**. Aplikacja ocenia hasło na urządzeniu. Uwzględnia długość i różnorodność znaków, wykrywa proste powtórzenia, sekwencje i niektóre popularne słowa. To orientacyjna ocena. Hasło spełniające minimum może nadal być słabe.

Przy tworzeniu kopii zielona ✓ oznacza spełniony warunek. Czerwony znak ✕ wskazuje, co poprawić. Sprawdź również komunikat pod polem powtórzenia hasła. Sama ocena siły nie blokuje zapisu. Kryteria dotyczące wielkiej litery i znaku specjalnego obowiązują tylko dla nowych kopii.

## Ochrona i kopie

W ustawieniach wybierz czas blokady, opcjonalną historię do trzech haseł i biometrię (od Androida 9 na zgodnych telefonach). Wszystkie silne metody biometryczne zapisane w tym profilu telefonu mogą dać dostęp. Po zmianie PIN-u ponownie włącz biometrię. Zminimalizowanie aplikacji i zmiana orientacji powodują blokadę. Zapisz wprowadzone zmiany przed opuszczeniem ekranu.

**Utwórz kopię .keydock** szyfruje całą listę wraz z historią, jeżeli jest włączona. Wpisz dwa razy długie, unikatowe hasło do kopii. Wymagane jest minimum 8 znaków, w tym przynajmniej jedna wielka litera i jeden znak specjalny, np. !, @ lub #. Spacja i cyfra nie zastępują znaku specjalnego. Aplikacja sprawdza oba pola podczas wpisywania. Gdy wymagania są spełnione i hasła są identyczne, przycisk **Utwórz kopię** staje się aktywny. Wybierz miejsce zapisu. Sprawdź komunikat potwierdzenia. Przechowuj hasło oddzielnie. Brak hasła uniemożliwia odczyt. Po zmianach wykonaj nową kopię. Wyłączenie historii nie usuwa jej ze starych kopii.

**Przywróć kopię** otwiera wybór pliku. Dla wcześniejszych kopii użyj oryginalnego hasła, nawet jeżeli nie spełnia nowych zasad. Odblokuj aplikację ponownie, wpisz hasło kopii i porównaj liczbę sieci. Dopiero zatwierdzenie zamienia całą listę, bez scalania. Zachowujesz lokalny PIN i ustawienia biometrii. Zrób kopię bieżących danych przed zastąpieniem. Na nowym urządzeniu najpierw ustal nowy PIN.

Przypomnienia widzisz po otwarciu listy. Nie są wysyłane w tle. Sprawdzanie aktualizacji w GitHub Releases można wyłączyć. Lokalny sejf działa bez internetu.
