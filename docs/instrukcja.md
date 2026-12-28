# WiFi KeyDock 1.2.0

Natywna aplikacja dla Androida 8.0 i nowszych. Działa bez konta. Hasła i kody QR powstają lokalnie. Internet jest wykorzystywany do sprawdzania wydań w GitHub Releases. Aplikacja używa biblioteki ZXing Core 3.5.3 do tworzenia kodów QR.

## Aktualizacja i odblokowanie odciskiem palca

Zainstaluj WiFi KeyDock 1.2.0 jako aktualizację aplikacji Klucz Wi-Fi 1.0.0, 1.1.0 lub 1.1.1. Jeśli korzystasz z ZIP, najpierw go rozpakuj. Nie usuwaj aplikacji ani jej danych. Jeśli telefon nie proponuje aktualizacji, sprawdź nazwę pliku oraz komunikat instalatora przed dalszymi zmianami.

Jeśli biometria jest już włączona, zacznij od kroku 3.

1. Zapisz odcisk palca w ustawieniach telefonu. Otwórz aplikację swoim PIN-em i wybierz „Włącz biometrię”.
2. Zapoznaj się z informacją o dostępie, wybierz „Włącz” i potwierdź tożsamość w oknie Androida.
3. Zamknij aplikację i otwórz ją ponownie. Okno biometrii Androida pojawi się automatycznie. Przyłóż palec lub wybierz „Użyj PIN-u”, wpisz PIN aplikacji i naciśnij „Odblokuj PIN-em”. Jeśli zamkniesz okno, możesz ponowić próbę przyciskiem „Odblokuj odciskiem palca”.
4. Przycisk „Wyłącz biometrię” usuwa dostęp biometryczny i blokuje aplikację. Zmiana PIN-u także wyłącza biometrię. Jeśli dodasz odcisk w systemie lub zmienisz zabezpieczenia telefonu, może być konieczne ponowne włączenie biometrii po zalogowaniu PIN-em.

Okno biometrii pojawia się raz po uruchomieniu i po powrocie z tła. Po ręcznej blokadzie lub upływie czasu wybierasz odcisk albo PIN samodzielnie.

Biometria wymaga Androida 9 lub nowszego, obsługi odpowiedniego klucza przez urządzenie oraz skonfigurowanej silnej biometrii. Android 8 korzysta z PIN-u. System może dopuścić każdy odcisk zarejestrowany w profilu Androida i inne silne metody biometryczne. Jeśli inne osoby mają zapisane odciski na Twoim telefonie, rozważ pozostanie przy PIN-ie.

Aplikacja korzysta z systemowego BiometricPrompt i nie otrzymuje obrazu palca. Klucz Android Keystore wymaga uwierzytelnienia przy każdej operacji. Po potwierdzeniu chroni osobną zaszyfrowaną kopię klucza wyprowadzonego z PIN-u. Nie jest zapisywany PIN ani dodatkowa kopia hasła Wi-Fi. Użycie biometrii otwiera aktualny rekord. Kod QR jest odtwarzany z jego zawartości.

## Pierwsze uruchomienie

1. Zainstaluj plik APK. Na pierwsze próby użyj testowej nazwy sieci. Utwórz swój PIN z 6–12 cyfr. Użyj innego PIN-u niż do telefonu.
2. Pierwsze hasło powstaje po zatwierdzeniu PIN-u. Przyciski „Pokaż” i „Kopiuj” dotyczą hasła zapisanego w telefonie. Schowek systemowy może przechowywać skopiowaną treść także po zablokowaniu aplikacji.
3. Wpisz nazwę Wi-Fi z uwzględnieniem wielkości liter. Zaznacz „Tylko WPA3” wyłącznie dla sieci działającej bez WPA2. Wybierz „Zapisz sieć i pokaż QR”. Aplikacja odtwarza kod z zapisanej nazwy, trybu i hasła. Każdy, komu pokażesz kod, może odczytać całe hasło. Obsługa kodów SAE zależy od telefonu.
4. Ustaw to samo hasło w routerze. Aplikacja nie wysyła ustawień do routera ani innych urządzeń. Przed zmianą hasła w sieci zadbaj o możliwość zalogowania się do routera po kablu.
5. Przy kolejnym uruchomieniu użyj biometrii lub PIN-u i wybierz „Pokaż kod QR”. Zmiana PIN-u wymaga podania obecnego oraz dwukrotnego wpisania nowego. Jeśli anulujesz zmianę, aplikacja ponownie poprosi o PIN.
6. Parametry losowania wpływają na następne hasło. Zatwierdzenie „Losuj i zapisz” usuwa poprzednie hasło. Zapisz ważne hasło również w zaufanym menedżerze haseł.

## Aktualizacje

Na dole ekranu znajdziesz sekcję **Aktualizacje**. Po odblokowaniu aplikacja sprawdza ostatnie publiczne wydanie w GitHub Releases. Między automatycznymi próbami mija co najmniej 15 minut. Kiedy aplikacja jest zamknięta, nie wysyła zapytań. Wybierz **Sprawdź aktualizacje**, aby sprawdzić wydanie od razu, nawet po pominięciu wersji.

W oknie nowej wersji przeczytasz opis zmian. **Później** odracza automatyczny monit o dobę, a **Pomiń wersję** wycisza jedno wydanie. **Pobierz APK** otwiera plik z GitHuba w przeglądarce. Jeżeli w wydaniu brakuje pliku o oczekiwanej nazwie, przycisk **GitHub** otwiera stronę wydania. Instalację potwierdzasz samodzielnie.

Aplikacja wysyła do api.github.com żądanie HTTPS o publiczne wydanie. GitHub otrzymuje zwykłe dane połączenia, takie jak adres IP. Żądanie nie zawiera PIN-u, hasła, nazwy sieci, danych biometrycznych, identyfikatora urządzenia ani zainstalowanej wersji aplikacji. Jeśli wyłączysz **Sprawdzaj po odblokowaniu**, kolejne sprawdzenia będą wyłącznie ręczne.

## Ochrona danych

Aplikacja przechowuje jeden zaszyfrowany rekord w katalogu wyłączonym z kopii zapasowych. Plik jest zabezpieczony AES-256-GCM z kluczem wyprowadzanym z PIN-u za pomocą PBKDF2-HMAC-SHA256 (600 000 iteracji, losowa sól). Druga warstwa wykorzystuje AES-GCM i klucz Android Keystore powiązany z instalacją. Po pięciu nieudanych próbach zaczyna się 30-sekundowa przerwa, kolejne wydłużają ją do pięciu minut. Ograniczenie jest lokalne i zależy od zegara urządzenia.

Po dwóch minutach braku aktywności, zminimalizowaniu aplikacji lub zmianie orientacji wymagane jest ponowne odblokowanie. Włączono FLAG_SECURE. Aplikacja nie daje gwarancji ochrony na przejętym urządzeniu. Nie ma resetu PIN-u z zachowaniem rekordu. Utrata obu metod dostępu lub klucza urządzenia, usunięcie danych aplikacji i jej odinstalowanie oznaczają utratę zapisu. Reset wykonuje się przez wyczyszczenie danych aplikacji w ustawieniach Androida.

## Kompilacja

Projekt zawiera moduł app, Android Gradle Plugin 8.7.3, compileSdk 35, targetSdk 34 i minSdk 26. Otwórz folder projektu w Android Studio z JDK 17 i Gradle 8.9. Projekt nie zawiera prywatnego klucza podpisującego. Dołączony Gradle Wrapper pozwala uruchomić kompilację poleceniem `./gradlew :app:assembleDebug` w systemach Linux i macOS lub `gradlew.bat :app:assembleDebug` w Windows. Przy pierwszym uruchomieniu potrzebny jest internet do pobrania Gradle i zależności. Plik APK dołączony do rozmowy skompilowano bezpośrednio za pomocą narzędzi javac, AAPT2, D8, zipalign i apksigner. To wydanie testowe podpisane lokalnym kluczem. Własny podpis będzie inny, więc przed wymianą aplikacji zabezpiecz dane.

## Testy logiki na JVM

Z JDK i plikiem core-3.5.3.jar pobranym z Maven Central uruchom poniższe polecenia w katalogu projektu. W systemie Windows użyj średnika jako separatora ścieżek w ostatnim poleceniu.

```sh
mkdir -p out
javac -encoding UTF-8 -cp core-3.5.3.jar -d out app/src/main/java/pl/wifiklucz/offline/Vault.java tests/VaultTest.java
java -cp out:core-3.5.3.jar pl.wifiklucz.offline.VaultTest
```

Test używa jednorazowego klucza w pamięci, sprawdza poprawność 3840 wygenerowanych haseł, zapis, zmianę PIN-u, unieważnienie poprzedniego klucza, odczyt zaktualizowanego rekordu i odczyt QR w obu trybach. Test nie zastępuje testu na telefonie.
