DEATHMC - STREFA 1.0.2

Projekt przeznaczony dla Paper 1.21.6. Wymaga JDK 21+ i Maven 3.9+.

BUDOWANIE LOKALNIE:
1. Otworz terminal w folderze projektu (tam, gdzie jest pom.xml).
2. Uruchom: mvn clean package
3. Gotowy plik znajdziesz w target/Strefa-1.0.2.jar

BUDOWANIE PRZEZ GITHUB ACTIONS:
1. Wgraj CAŁĄ zawartość projektu do repozytorium na gałęzi main (w tym ukryty folder .github/workflows).
2. Otwórz zakładkę Akcje.
3. Wybierz workflow "Build Strefa plugin" i uruchom go lub zrób commit.
4. Po udanym zadaniu pobierz artefakt "Strefa-1.0.2". To archiwum zawierające gotowy JAR.

KOMENDY:
/strefa gui                 daje różdżkę zaznaczania
Lewy klik blokiem            ustawia punkt 1
Prawy klik blokiem           ustawia punkt 2
/strefa create <nazwa>       tworzy strefę z zaznaczenia
/strefa effect <nazwa>      otwiera GUI efektów
Klik efektu                  dodaje efekt / zwiększa poziom
Shift + klik efektu          usuwa efekt
/strefa list                 lista stref
/strefa delete <nazwa>       usuwa strefę

Efekty odnawiają się podczas przebywania gracza w strefie. Strefy i efekty
są zapisywane w plugins/Strefa/config.yml.

UWAGA: JAR musi być zbudowany przez Maven z prawdziwym Paper API z oficjalnego
repozytorium PaperMC. Nie używaj starych plików Strefa-1.0.0.jar ani 1.0.1.jar.
