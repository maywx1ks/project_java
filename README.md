# Enterprise Watchdog

Enterprise Watchdog to aplikacja desktopowa napisana w Javie Swing. Program służy do monitorowania zasobów IT i podstawowej analizy SLA. Użytkownik może dodawać zasoby, uruchamiać kontrole ręcznie albo automatycznie, sprawdzać aktualny status, przeglądać historię, analizować incydenty i odbierać alerty.

Projekt jest przygotowany jako edukacyjny MVP systemu typu enterprise watchdog. Nie jest to pełny komercyjny system monitoringu, ale zawiera najważniejsze elementy wymagane w projekcie zaliczeniowym: GUI, wielowątkowe sprawdzanie zasobów, trwały zapis danych, raport SLA, alerty, testy i dokumentację.

## Najważniejsze funkcje

- Zarządzanie zasobami:
  - dodawanie zasobu;
  - edycja zasobu;
  - usuwanie zasobu;
  - import listy zasobów;
  - eksport listy zasobów.
- Obsługiwane typy zasobów:
  - `WEBSITE`;
  - `REST_API`;
  - `DATABASE`;
  - `TCP`;
  - `UDP`;
  - `SYSTEM_PROCESS`.
- Osobna konfiguracja dla każdego zasobu:
  - URL, host i port;
  - nazwa użytkownika i hasło;
  - interwał sprawdzania;
  - timeout;
  - wymagany poziom SLA;
  - asercje;
  - kanał alertu, adres docelowy, opóźnienie alertu i czas wyciszenia.
- Monitoring:
  - automatyczne sprawdzanie zasobów w tle;
  - pula 20 wątków roboczych;
  - ręczna akcja `Check Now`;
  - statusy oznaczone kolorami: zielony, żółty, czerwony i szary.
- Asercje:
  - oczekiwany kod HTTP;
  - wymagany tekst w odpowiedzi HTTP;
  - maksymalny czas odpowiedzi;
  - zapytanie SQL dla monitoringu bazy danych.
- Analityka SLA:
  - procent dostępności;
  - czas niedostępności;
  - średni czas odpowiedzi;
  - liczba kontroli;
  - liczba incydentów;
  - ostrzeżenia o naruszeniu SLA.
- Dashboard:
  - zakładki `Dashboard`, `Resources`, `History`, `Alerts`, `SLA`;
  - przyciski z ikonami;
  - górne podsumowanie stanu systemu;
  - tabela zasobów;
  - wyszukiwarka i filtr statusu;
  - wykres historii opóźnień;
  - raport SLA;
  - pasek statusu podczas wykonywania kontroli.
- Alerty:
  - komunikat w GUI;
  - zapis do logu systemowego albo wskazanego pliku;
  - prawdziwy email SMTP, jeśli SMTP jest skonfigurowany;
  - `Alert Center` z historią alertów.
- Archiwizacja danych:
  - zasoby są zapisywane w lokalnej tabeli H2 `WATCHDOG_RESOURCES`;
  - historia kontroli jest zapisywana w tabeli `WATCHDOG_CHECKS`;
  - incydenty są zapisywane w tabeli `WATCHDOG_INCIDENTS`;
  - alerty są zapisywane w tabeli `WATCHDOG_ALERTS`;
  - CSV nadal działa jako import i eksport listy zasobów.

## Struktura projektu

```text
watchdog/
  src/main/java/com/enterprise/
    App.java
    alert/
    config/
    model/
    monitoring/
    repository/
    service/
    storage/
    ui/
  src/main/resources/
    application.properties
  src/test/java/com/enterprise/
  pom.xml
```

Najważniejsze pakiety:

- `model` - klasy danych, na przykład `Resource`, `ConnectionConfig`, `MonitoringConfig`, `AlertConfig`;
- `monitoring` - checkery dla HTTP, JDBC, TCP, UDP i procesów systemowych;
- `ui` - interfejs Swing, dashboard, dialogi i okna raportów;
- `storage` - zapis H2/JDBC oraz pomocniczy import i eksport CSV;
- `service` - logika aplikacji oddzielona od GUI;
- `alert` - centrum alertów i klient SMTP;
- `config` - odczyt konfiguracji z pliku i zmiennych środowiskowych.

## Baza danych H2

Aplikacja tworzy lokalną bazę H2 automatycznie. H2 jest dodane jako zależność w `pom.xml`, więc nie trzeba instalować osobnego serwera bazy danych.

Domyślny plik bazy:

```text
watchdog/data/watchdog-db.mv.db
```

Program tworzy automatycznie tabele:

```text
WATCHDOG_RESOURCES
WATCHDOG_CHECKS
WATCHDOG_INCIDENTS
WATCHDOG_ALERTS
```

Jeżeli istnieje stary plik `data/resources.csv`, a tabela zasobów w H2 jest pusta, aplikacja przenosi zasoby z CSV do H2.

Domyślne ustawienia znajdują się w pliku:

```text
watchdog/src/main/resources/application.properties
```

Ustawienia można nadpisać zmiennymi środowiskowymi. Zmienne środowiskowe mają pierwszeństwo przed `application.properties`:

```powershell
$env:WATCHDOG_DB_URL="jdbc:h2:file:./data/custom-watchdog-db"
$env:WATCHDOG_DB_USER="sa"
$env:WATCHDOG_DB_PASSWORD=""
```

Jeżeli baza H2 nie będzie dostępna, aplikacja nie powinna od razu kończyć pracy. W takim przypadku zostaje awaryjny zapis CSV.

## Alerty email SMTP

Żeby wysyłać prawdziwe alerty email, trzeba skonfigurować SMTP w pliku `application.properties` albo ustawić zmienne środowiskowe przed uruchomieniem aplikacji:

```powershell
$env:WATCHDOG_SMTP_HOST="smtp.example.com"
$env:WATCHDOG_SMTP_PORT="587"
$env:WATCHDOG_SMTP_USER="your-login@example.com"
$env:WATCHDOG_SMTP_PASSWORD="your-app-password"
$env:WATCHDOG_SMTP_FROM="your-login@example.com"
$env:WATCHDOG_SMTP_STARTTLS="true"
```

Dla SMTP przez SSL na porcie 465 można użyć:

```powershell
$env:WATCHDOG_SMTP_PORT="465"
$env:WATCHDOG_SMTP_SSL="true"
$env:WATCHDOG_SMTP_STARTTLS="false"
```

Potem w zasobie należy ustawić:

```text
Alert channel: EMAIL
Alert destination: receiver@example.com
```

## UML i JavaDoc

Diagram klas PlantUML znajduje się tutaj:

```text
docs/class-diagram.puml
```

Dokumentację JavaDoc można wygenerować komendą:

```powershell
cd watchdog
mvn javadoc:javadoc
```

Wygenerowane pliki będą dostępne w:

```text
watchdog/target/site/apidocs
```

## Jak uruchomić projekt

### Aplikacja z pulpitu

Najwygodniej uruchomić plik:

```text
Enterprise Watchdog.cmd
```

Jeżeli plik jest na pulpicie, uruchamia gotową wersję programu z folderu:

```text
watchdog\target\EnterpriseWatchdog
```

### Zbudowanie folderu aplikacji Windows

```powershell
cd watchdog
.\build-desktop.bat
```

Po zbudowaniu folder aplikacji znajduje się tutaj:

```text
watchdog\target\EnterpriseWatchdog
```

W środku można uruchomić:

```text
Enterprise Watchdog.cmd
```

### Utworzenie skrótu na pulpicie

```powershell
powershell -ExecutionPolicy Bypass -File "target\EnterpriseWatchdog\install-desktop-shortcut.ps1"
```

### Uruchomienie przez Maven Wrapper

```powershell
cd watchdog
.\mvnw.cmd test
.\mvnw.cmd compile exec:java
```

### Uruchomienie przez globalnie zainstalowany Maven

```powershell
cd watchdog
mvn compile exec:java
```

### Uruchomienie przez plik pomocniczy

```text
watchdog/run.bat
```

### Ręczna kompilacja bez Mavena

```powershell
javac -encoding UTF-8 -d target\classes src\main\java\com\enterprise\App.java src\main\java\com\enterprise\alert\*.java src\main\java\com\enterprise\config\*.java src\main\java\com\enterprise\model\*.java src\main\java\com\enterprise\monitoring\*.java src\main\java\com\enterprise\repository\*.java src\main\java\com\enterprise\service\*.java src\main\java\com\enterprise\storage\*.java src\main\java\com\enterprise\ui\*.java
```

Uruchomienie po ręcznej kompilacji:

```powershell
java -cp target\classes com.enterprise.App
```

Podstawowe komendy kontrolne:

```powershell
mvn compile
mvn test
mvn package
```

## Przykładowe zasoby

### Strona WWW

```text
Name: Example Website
Type: WEBSITE
URL: https://example.com
Host: example.com
Port: 0
Interval seconds: 10
Timeout seconds: 5
SLA target %: 99.0
Expected HTTP status: 200
Required text: Example Domain
Max latency ms: 3000
Alert channel: GUI
Alert destination:
Alert delay seconds: 0
Alert suppression seconds: 60
```

### TCP

```text
Name: Google DNS TCP
Type: TCP
URL:
Host: 8.8.8.8
Port: 53
Interval seconds: 10
Timeout seconds: 5
SLA target %: 99.0
Expected HTTP status: 0
Required text:
Max latency ms: 3000
Alert channel: GUI
Alert destination:
Alert delay seconds: 0
Alert suppression seconds: 60
```

### Celowo zepsuta strona do testowania alertów

```text
Name: Broken Website
Type: WEBSITE
URL: https://not-existing-site-12345.example
Host:
Port: 0
Interval seconds: 5
Timeout seconds: 3
SLA target %: 99.0
Expected HTTP status: 200
Required text:
Max latency ms: 3000
Alert channel: GUI
Alert destination:
Alert delay seconds: 0
Alert suppression seconds: 60
```

### Lokalna baza H2

Ten zasób demo jest dodawany automatycznie przez przycisk `Add Demo Resources`:

```text
Name: Local H2 Database
Type: DATABASE
URL: jdbc:h2:file:./data/watchdog-db;AUTO_SERVER=TRUE
Username: sa
Password:
Interval seconds: 10
Timeout seconds: 5
SLA target %: 99.0
Max latency ms: 1500
Alert channel: GUI
```

## Jak pokazać projekt na prezentacji

Proponowany przebieg prezentacji:

1. Uruchomić aplikację z pulpitu.
2. Kliknąć `Add Demo Resources`.
3. Wybrać `Example Website` i kliknąć `Check Now`.
4. Wybrać `Broken Website` i kliknąć `Check Now`, żeby pokazać status `DOWN`, incydent, alert i naruszenie SLA.
5. Kliknąć `Start Monitoring` i poczekać na kilka automatycznych kontroli.
6. Pokazać wykres w dashboardzie dla wybranego zasobu.
7. Otworzyć:
   - `SLA Report`;
   - `View History`;
   - `View Incidents`;
   - `Alert Center`.
8. Użyć pól `Search` i `Status`, żeby pokazać filtrowanie wielu zasobów.
9. Kliknąć `Open Data Folder` i pokazać plik bazy H2.
10. Przed kolejną demonstracją użyć `Clear History`, jeżeli potrzebny jest czysty stan.
11. Otworzyć `Help / About`, żeby pokazać wbudowany opis programu.

Projekt pokazuje zarządzanie zasobami, równoległy monitoring, asercje, alerty, analizę SLA, dashboard i trwałą archiwizację danych.

## Uwagi

- Alerty `EMAIL` wymagają konfiguracji SMTP.
- Monitoring `DATABASE` używa JDBC URL oraz opcjonalnej nazwy użytkownika i hasła.
- H2 działa od razu przez Maven, ale inne bazy wymagają dodania odpowiedniego sterownika JDBC do classpath.
- CSV nadal jest dostępny jako import i eksport, ale główną bazą aplikacji jest H2.
- Nie należy ręcznie edytować plików w `target/classes`. Kod źródłowy znajduje się w `src/main/java`.
