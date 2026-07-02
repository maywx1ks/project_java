# Dziennik projektu Enterprise Watchdog

Projekt nazywa sie `Enterprise Watchdog`. Jest to aplikacja desktopowa w Javie Swing do monitorowania zasobow IT. Program pozwala dodawac zasoby, sprawdzac ich stan, zapisywac historie kontroli, pokazywac incydenty, liczyc SLA i wysylac alerty.

## Jak najlepiej przedstawic projekt

Najprostszy opis na prezentacji:

`Enterprise Watchdog to aplikacja Java Swing, ktora monitoruje rozne zasoby, na przyklad strony internetowe, REST API, porty TCP/UDP, procesy systemowe i baze danych przez JDBC. Program pozwala zarzadzac lista zasobow, uruchamiac kontrole, zapisywac historie w bazie H2, analizowac SLA i wysylac alerty przez GUI, plik logu albo SMTP email.`

Mozna tez powiedziec krocej:

`To edukacyjny MVP systemu monitoringu infrastruktury, zrobiony jako aplikacja desktopowa.`

Najwazniejsze technologie:

- Java 21;
- Swing;
- Maven;
- Maven Wrapper;
- H2 Database;
- JDBC;
- SMTP;
- JUnit 4;
- launcher uruchamiany z pulpitu Windows.

## Co bylo na poczatku

Na poczatku projekt byl bardzo prosty. Plan zakladal tylko MVP:

- okno Swing;
- tabela zasobow;
- przyciski `Add`, `Edit`, `Delete`;
- przechowywanie zasobow w pamieci podczas dzialania programu.

Wazne bylo tez, zeby nie korzystac z pliku `Resourse.java` z folderu `target/classes`. Folder `target` jest tworzony przez Maven podczas kompilacji. To nie jest miejsce na kod zrodlowy. Dlatego prawdziwy kod byl tworzony tylko w:

```text
watchdog/src/main/java/com/enterprise/...
```


## Etap 1: model danych

Najpierw powstaly klasy modelu, czyli klasy opisujace dane w programie:

- `Resource`;
- `ConnectionConfig`;
- `MonitoringConfig`;
- `AssertionConfig`;
- `AlertConfig`;
- `ResourceType`;
- `AlertChannel`.

`Resource` jest najwazniejsza klasa modelu. Oznacza jeden monitorowany zasob. Zasob ma nazwe, typ oraz konfiguracje polaczenia, monitoringu, asercji i alertow.

Przyklad: zasob typu `WEBSITE` moze miec URL `https://example.com`, timeout 5 sekund, oczekiwany kod HTTP 200 i alert GUI.

Dlaczego to bylo potrzebne:

Bez modelu danych aplikacja nie mialaby jasnej struktury. Model oddziela dane od interfejsu. Dzieki temu pozniej latwiej bylo dodac GUI, zapis do bazy i testy.

## Etap 2: repozytorium zasobow

Powstal `ResourceRepository`. To proste repozytorium w pamieci.

Umie:

- dodac zasob;
- zaktualizowac zasob;
- usunac zasob;
- zwrocic liste zasobow;
- zastapic cala liste zasobow.

Repozytorium wykonuje tez walidacje przez `resource.validate()`.

To bylo pierwsze miejsce, gdzie logika aplikacji zaczela byc oddzielana od GUI.

## Etap 3: walidacja danych

W klasie `Resource` zostala dodana walidacja. Program sprawdza m.in.:

- czy nazwa zasobu nie jest pusta;
- czy typ zasobu istnieje;
- czy interval jest wiekszy od 0;
- czy timeout jest wiekszy od 0;
- czy SLA target jest od 0 do 100;
- czy port TCP/UDP jest w zakresie 1-65535.

Dlaczego to wazne:

Bez walidacji uzytkownik moglby wpisac niepoprawne dane, a program pozniej dzialalby dziwnie albo rzucal wyjatki. Walidacja daje kontrolowany komunikat bledu.

## Etap 4: interfejs Swing

Nastepnie powstal interfejs graficzny:

- `App.java` uruchamia aplikacje;
- `WatchdogFrame` jest glownym oknem;
- `ResourceDialog` sluzy do dodawania i edycji zasobu;
- `ResourceTableModel` laczy zasoby z tabela Swing.

Aplikacja jest uruchamiana przez:

```java
SwingUtilities.invokeLater(...)
```

To jest poprawny sposob uruchamiania Swing UI, bo Swing powinien dzialac na Event Dispatch Thread.

Na prezentacji moge powiedziec:

`Uzywam SwingUtilities.invokeLater, zeby interfejs byl tworzony w prawidlowym watku Swing.`

## Etap 5: pierwsze uruchomienie i problem z Mavenem

W pewnym momencie Maven nie byl widoczny w terminalu. To znaczy, ze komenda `mvn` nie dzialala.

Rozwiazanie bylo takie:

- Maven zostal rozpakowany recznie;
- pozniej ustawiono sciezke albo uruchamiano przez IDE;
- dodano tez `run.bat`, zeby latwiej startowac program.

Pozniej dodany zostal Maven Wrapper, wiec projekt moze byc uruchamiany takze przez:

```powershell
.\mvnw.cmd test
.\mvnw.cmd compile exec:java
```


## Etap 6: dane demo

Dodano przycisk `Add Demo Resources`.

Tworzy on przykladowe zasoby:

- `Example Website`;
- `Broken Website`;
- `Google DNS TCP`;
- `Google DNS UDP`;
- `Java Process`;
- `Local H2 Database`.

Dlaczego to bylo potrzebne:

Na prezentacji nie chce recznie wpisywac danych przez kilka minut. Dane demo pozwalaja pokazac dzialanie programu od razu.

Najlepszy scenariusz prezentacji:

1. Uruchomic program.
2. Kliknac `Add Demo Resources`.
3. Wybrac `Example Website` i kliknac `Check Now`.
4. Wybrac `Broken Website` i pokazac status `DOWN`.
5. Pokazac `Alert Center`, `History`, `Incidents` i `SLA Report`.
6. Wybrac `Local H2 Database` i pokazac DATABASE monitor.

## Etap 7: checkery monitoringu

Dodano osobne klasy sprawdzajace rozne typy zasobow:

- `HttpResourceChecker`;
- `JdbcResourceChecker`;
- `TcpResourceChecker`;
- `UdpResourceChecker`;
- `SystemProcessChecker`;
- `DefaultResourceChecker`.

`DefaultResourceChecker` wybiera odpowiedni checker na podstawie typu zasobu.

Przyklad:

- dla `WEBSITE` uzywa HTTP checkera;
- dla `DATABASE` uzywa JDBC checkera;
- dla `TCP` uzywa TCP checkera.

To jest dobre rozwiazanie, bo kazdy checker ma jedna odpowiedzialnosc. Nie ma jednego ogromnego if-a z cala logika monitoringu w UI.

## Etap 8: monitoring w tle

Powstal `MonitoringService`.

Ten serwis uruchamia kontrole zasobow w tle. Dzieki temu uzytkownik moze kliknac `Start Monitoring`, a program co jakis czas sam sprawdza zasoby.

Wazne: kontrole sa wykonywane w watkach roboczych, a nie bezposrednio w UI. Gdyby byly wykonywane w UI, okno mogloby sie zawieszac.

## Etap 9: status bar i progress indicator

Na dole okna dodany zostal `StatusBar`.

Pokazuje:

- ostatni komunikat;
- czas komunikatu;
- progress indicator podczas sprawdzania.

To jest drobna rzecz, ale bardzo poprawia odbior programu. Uzytkownik widzi, ze program cos robi.

## Etap 10: zakladki aplikacji

Interfejs zostal podzielony na zakladki:

- `Dashboard`;
- `Resources`;
- `History`;
- `Alerts`;
- `SLA`.

Dzieki temu aplikacja wyglada bardziej jak prawdziwe narzedzie, a nie tylko jedna tabela z przyciskami.

`Dashboard` pokazuje wybrany zasob, statystyki i wykres opoznien.
`Resources` pokazuje tabele zasobow.
`History` otwiera archiwum kontroli.
`Alerts` pokazuje centrum alertow.
`SLA` pokazuje raport SLA.

## Etap 11: poprawa wygladu

Dodano:

- ikony na przyciskach;
- kolory statusow;
- summary cards;
- wspolny styl `UiTheme`;
- tooltipy;
- lepsze kolory przyciskow.

Byl problem z przyciskami na dole okna: niektore wygladaly zbyt blado i byly malo czytelne. Zostaly poprawione style `primary`, `neutral` i `danger`.

Potem konfiguracja przyciskow zostala uproszczona przez metode `configureButton(...)`. To zmniejszylo powtarzanie kodu.

## Etap 12: historia i incydenty

Program zapisuje historie kontroli i incydenty.

Poczatkowo dane byly zapisywane do CSV:

- `check_history.csv`;
- `incidents.csv`;
- `alerts.csv`;
- `resources.csv`.

CSV zostal zostawiony jako format importu, eksportu i kompatybilnosci, ale glownym miejscem zapisu danych stala sie baza H2.

## Etap 13: baza H2

Dodano H2 Database.

Domyslny plik bazy:

```text
watchdog/data/watchdog-db.mv.db
```

Tabele:

- `WATCHDOG_RESOURCES`;
- `WATCHDOG_CHECKS`;
- `WATCHDOG_INCIDENTS`;
- `WATCHDOG_ALERTS`.

Wazne: zasoby tez zostaly przeniesione do H2. To oznacza, ze po ponownym uruchomieniu programu lista zasobow zostaje zachowana.

CSV nie zostal usuniety, bo nadal jest przydatny do importu i eksportu.

## Etap 14: DATABASE monitor

Na poczatku DATABASE monitor tylko otwieral polaczenie JDBC. To juz bylo cos, ale nie sprawdzalo realnie, czy baza wykonuje zapytania.

Pozniej zostalo to ulepszone:

- `JdbcResourceChecker` otwiera polaczenie JDBC;
- jezeli w polu `Required text` wpisano SQL, wykonuje ten SQL;
- dla demo H2 uzywane jest zapytanie:

```sql
SELECT 1
```

Jesli zapytanie sie wykona, status jest `UP`.
Jesli zapytanie jest bledne, status jest `DOWN`.

To jest wazne na prezentacji, bo moge powiedziec:

`DATABASE monitor nie tylko laczy sie z baza, ale potrafi wykonac testowe zapytanie SQL.`

## Etap 15: alerty

Aplikacja obsluguje alerty przez:

- GUI popup;
- system log / plik;
- SMTP email.

Alert ma delay i suppression.

Delay oznacza: nie wysylaj alertu od razu, tylko poczekaj okreslona liczbe sekund od pierwszej awarii.
Suppression oznacza: nie powtarzaj tego samego alertu zbyt czesto.

To jest bardziej realistyczne, bo prawdziwe systemy monitoringu nie powinny spamowac alertami co sekunde.

## Etap 16: SMTP

Na poczatku email byl tylko symulowany w konsoli. Potem dodany zostal `SmtpEmailSender`.

Konfiguracja SMTP jest przez zmienne srodowiskowe:

```powershell
$env:WATCHDOG_SMTP_HOST="smtp.example.com"
$env:WATCHDOG_SMTP_PORT="587"
$env:WATCHDOG_SMTP_USER="your-login@example.com"
$env:WATCHDOG_SMTP_PASSWORD="your-app-password"
$env:WATCHDOG_SMTP_FROM="your-login@example.com"
$env:WATCHDOG_SMTP_STARTTLS="true"
```

Jesli SMTP nie jest skonfigurowany, program nie crashuje. Pokazuje komunikat i zapisuje blad do logu.

## Etap 17: serwisy zamiast wielkiego WatchdogFrame

W pewnym momencie `WatchdogFrame` byl za duzy. Mial w sobie UI, zapis danych, alerty, historie i demo resources.

Dlatego logika zostala przeniesiona do serwisow:

- `ResourceService`;
- `HistoryService`;
- `AlertService`;
- `AppLogger`.

`WatchdogFrame` zostal bardziej odpowiedzialny za interfejs, a serwisy za logike aplikacji.

To mozna dobrze wytlumaczyc na prezentacji:

`Na poczatku logika byla blizej GUI, ale potem wydzielilam osobne serwisy, zeby kod byl czytelniejszy i bardziej enterprise-like.`

## Etap 18: Settings

Dodano okno `SettingsDialog`.

Pokazuje:

- URL bazy danych;
- czy baza H2 jest dostepna;
- gdzie jest folder `data`;
- gdzie jest log file;
- jakie zmienne SMTP sa ustawione;
- przyklad konfiguracji SMTP.

To pomaga podczas prezentacji, bo moge pokazac konfiguracje z poziomu programu.

## Etap 19: logowanie do pliku

Dodany zostal `AppLogger`.

Zapisuje komunikaty do:

```text
data/watchdog.log
```

Dzieki temu bledy nie znikaja tylko w konsoli. To jest wazne dla aplikacji typu monitoring.

Przyklady sytuacji logowanych:

- problem z JDBC archive;
- problem z SMTP;
- problem z zapisem alertu;
- problem z system log alert.

## Etap 20: Maven i testy

Projekt zostal uporzadkowany w Mavenie:

- Java 21 przez `maven.compiler.release`;
- JUnit 4.13.2;
- aktualne pluginy Maven;
- `maven-surefire-plugin` do testow;
- `maven-shade-plugin` do budowy jednego jar z zaleznosciami.

Testy sprawdzaja m.in.:

- tworzenie zasobu;
- repozytorium;
- walidacje;
- HTTP checker;
- JDBC checker;
- bledne zapytanie SQL;
- zapis danych w H2;
- SMTP config.

Aktualny wynik testow:

```text
Tests run: 15, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

## Etap 21: Maven Wrapper

Dodano:

- `mvnw`;
- `mvnw.cmd`;
- `.mvn/wrapper/maven-wrapper.properties`.

Byly dwa problemy.

Pierwszy problem:
PowerShell zle rozpoznal parametr `-Dmaven=3.9.9`. Maven potraktowal czesc wersji jako etap cyklu budowania.

Rozwiazanie:

```powershell
mvn -N wrapper:wrapper "-Dmaven=3.9.9"
```

Drugi problem:
`mvnw.cmd` na Windows rzucal blad:

```text
Cannot index into a null array
```

Powod: wrapper probowal czytac `.Target[0]`, a zwykly folder nie musi miec Target.

Rozwiazanie:
Dodano sprawdzenie, czy `Target` istnieje.

## Etap 22: osobna aplikacja uruchamiana z pulpitu

Dodano `maven-shade-plugin`, ktory buduje jeden jar z zaleznosciami:

```text
target/enterprise-watchdog.jar
```

Dodano tez:

- `build-desktop.bat`;
- `install-desktop-shortcut.ps1`;
- folder `target/EnterpriseWatchdog`;
- plik uruchomieniowy `Enterprise Watchdog.cmd`.

Dzieki temu program mozna uruchomic z pulpitu jak zwykla aplikacje.

Byl problem z tworzeniem `.lnk` przez Windows COM, szczegolnie przez OneDrive i lokalizowana nazwe folderu pulpitu.

Rozwiazanie:
Jesli `.lnk` nie da sie utworzyc, skrypt tworzy zwykly plik `.cmd` na pulpicie. To jest prostsze i dziala przez dwuklik.

## Etap 23: komentarze po polsku

Na potrzeby prezentacji dodalam komentarze po polsku w plikach zrodlowych Java.

Komentarze sa krotkie i znajduja sie na poczatku plikow. Wyjasniaja, po co jest dana klasa.

Przyklad:

```java
```

Nie dodawalam komentarza do kazdej linijki, bo to pogorszyloby czytelnosc. Zamiast tego komentarze pomagaja szybko opowiedziec strukture projektu.

## Obecny stan projektu

Program ma teraz:

- interfejs desktopowy Swing;
- zarzadzanie zasobami;
- H2 database;
- CSV import/export;
- HTTP monitor;
- REST API monitor;
- DATABASE monitor z zapytaniem SQL;
- TCP monitor;
- UDP monitor;
- system process monitor;
- historia kontroli;
- incydenty;
- alert center;
- GUI alerts;
- system log alerts;
- SMTP email alerts;
- SLA statistics;
- Dashboard;
- Settings;
- plik logow;
- Maven;
- Maven Wrapper;
- testy jednostkowe;
- plik uruchomieniowy na pulpicie.

## Co pokazac na prezentacji krok po kroku

1. Uruchomic program z pulpitu przez `Enterprise Watchdog.cmd`.
2. Pokazac glowne okno i zakladki.
3. Kliknac `Add Demo Resources`.
4. Pokazac tabele zasobow.
5. Wybrac `Example Website` i kliknac `Check Now`.
6. Pokazac status `UP`.
7. Wybrac `Broken Website` i kliknac `Check Now`.
8. Pokazac alert i status `DOWN`.
9. Otworzyc `Alert Center`.
10. Otworzyc `View History` i `View Incidents`.
11. Otworzyc `SLA Report`.
12. Wybrac `Local H2 Database` i pokazac, ze DATABASE monitor wykonuje `SELECT 1`.
13. Otworzyc `Settings` i pokazac konfiguracje H2/SMTP/logow.
14. Pokazac folder `data` i plik `watchdog.log`.
15. Na koniec powiedziec, ze projekt ma testy i pokazac wynik `mvn test`.

## Jak odpowiadac na pytania

Pytanie: Dlaczego Swing, a nie web?

Odpowiedz:
`W zalozeniach projektu pierwszy etap mial byc aplikacja desktopowa. Swing wystarczyl do MVP i pozwolil skupic sie na logice monitoringu.`

Pytanie: Dlaczego H2?

Odpowiedz:
`H2 jest lekka baza embedded. Nie trzeba instalowac osobnego serwera bazy danych, dlatego dobrze pasuje do edukacyjnego MVP.`

Pytanie: Czy to jest pelny enterprise system?

Odpowiedz:
`Nie, to MVP inspirowany systemami monitoringu klasy enterprise. Ma podstawowe elementy: zapis danych, monitoring, historie, SLA, alerty, testy i separacje serwisow.`

Pytanie: Co mozna dodac dalej?

Odpowiedz:
`Mozna dodac role uzytkownikow, REST API backend, wykresy z prawdziwych metryk, Docker, eksport raportow PDF i pelna konfiguracje SMTP w UI.`

## Najwazniejsze bledy i jak zostaly rozwiazane

1. Maven nie byl widoczny w terminalu.

Rozwiazanie: Maven zostal skonfigurowany, pozniej dodano Maven Wrapper.

2. Nie wolno bylo uzywac `target/classes/Resourse.java`.

Rozwiazanie: kod tworzony byl tylko w `src/main/java`.

3. Przyciski w UI byly malo czytelne.

Rozwiazanie: dodano `UiTheme` i poprawiono style przyciskow.

4. CSV bylo za proste jako glowne miejsce zapisu danych.

Rozwiazanie: dodano H2 i tabele JDBC.

5. Email byl tylko symulacja.

Rozwiazanie: dodano prawdziwy SMTP sender.

6. DATABASE monitor tylko otwieral polaczenie.

Rozwiazanie: dodano opcjonalne wykonanie zapytania SQL.

7. `WatchdogFrame` byl zbyt duzy.

Rozwiazanie: wydzielono `ResourceService`, `HistoryService`, `AlertService` i `AppLogger`.

8. Maven Wrapper mial problem z `.Target[0]` na Windows.

Rozwiazanie: poprawiono `mvnw.cmd`, zeby sprawdzal, czy `Target` istnieje.

9. Tworzenie skrotu `.lnk` na pulpicie nie dzialalo przez OneDrive i znaki cyrylicy w sciezce.

Rozwiazanie: dodano fallback, ktory tworzy plik `.cmd` na pulpicie.

## Podsumowanie do raportu

Projekt zaczal sie jako bardzo prosty Swing MVP do zarzadzania zasobami w pamieci. Z czasem zostal rozbudowany o prawdziwsze elementy aplikacji monitoringowej: baze H2, monitoring JDBC, alerty SMTP, statystyki SLA, historie kontroli, incydenty, dashboard, ustawienia, logowanie do pliku, testy oraz plik uruchomieniowy na pulpicie.

Najwieksza zmiana techniczna to przejscie od jednego duzego GUI do podzialu na modele, repozytorium, checkery, serwisy, zapis danych i UI. Dzieki temu projekt jest latwiejszy do pokazania i obrony.

Aktualnie aplikacja jest gotowa do prezentacji jako edukacyjny MVP systemu watchdog w stylu enterprise.

## 07.06.2026 - sprawdzenie uruchamiania z pulpitu

Dzisiaj sprawdzalam problem z tym, ze aplikacja nie otwierala sie normalnie z pulpitu. Najpierw ustalilam wazna rzecz: projekt uruchamial sie z konsoli, wiec sama aplikacja i plik JAR nie byly calkowicie zepsute. Problem byl bardziej zwiazany ze sposobem startu przez plik `.cmd` na pulpicie.

Pierwsza rzecz, ktora poprawilam, to plik uruchomieniowy. Wczesniej skrypt w folderze programu probowal uruchamiac aplikacje przez `javaw.exe`. To jest wygodne dla gotowych programow desktopowych, bo nie pokazuje czarnego okna konsoli, ale ma jedna duza wade podczas testowania: jezeli cos pojdzie zle, blad moze zniknac i uzytkownik widzi tylko, ze program "nic nie robi". Dlatego zmienilam plik uruchomieniowy tak, aby uzywal `java.exe` i zostawial okno z komunikatem, jesli start sie nie uda.

Druga poprawka dotyczyla sciezki na pulpicie. Wczesniej plik uruchomieniowy mial twardo wpisana pelna sciezke z folderami OneDrive i cyrylica. Na Windows takie sciezki czasem dzialaja poprawnie, ale czasem daja problemy przy plikach `.cmd`, kodowaniu albo kopiowaniu miedzy folderami. Dlatego plik uruchomieniowy na pulpicie zostal przepisany tak, aby korzystac ze sciezki wzglednej od pulpitu: `%~dp0java\project\watchdog\target\EnterpriseWatchdog`. Dzieki temu w samym pliku nie trzeba wpisywac calej rosyjskiej sciezki.

Podczas sprawdzania projektu pojawil sie tez blad kompilacji Maven:

`illegal character: '\ufeff'`

Ten blad oznaczal, ze na poczatku plikow `.java` pojawil sie ukryty znak BOM. Najprawdopodobniej stal sie on skutkiem poprzedniego masowego zapisu plikow przez PowerShell z kodowaniem `UTF8`, kiedy dodawane byly komentarze po polsku. Kod byl wizualnie poprawny, ale kompilator Javy widzial na poczatku plikow dodatkowy niewidzialny znak i dlatego odrzucal pliki.

Rozwiazanie bylo takie: wszystkie pliki Java w `src/main/java` i `src/test/java` zostaly przepisane jako UTF-8 bez BOM. Po tej operacji uruchomilam testy Maven jeszcze raz i projekt znowu przeszedl poprawnie.

Wynik sprawdzenia:

- `mvn test` dziala poprawnie;
- wykonalo sie 15 testow;
- bylo 0 bledow i 0 nieudanych testow;
- `mvn package` zbudowal nowy `enterprise-watchdog.jar`;
- nowy JAR zostal skopiowany do `watchdog/target/EnterpriseWatchdog`;
- plik uruchomieniowy w folderze programu uzywa teraz `java.exe` i pokazuje blad, jesli start sie nie powiedzie;
- plik uruchomieniowy na pulpicie uzywa sciezki wzglednej, wiec jest mniej wrazliwy na znaki cyrylicy w pelnej sciezce.

To byl dobry przyklad realnego problemu technicznego: aplikacja mogla byc poprawna, ale sposob jej uruchamiania byl malo odporny na Windows, OneDrive i kodowanie sciezek. Po poprawkach projekt jest latwiejszy do uruchomienia i latwiejszy do diagnozowania, jezeli cos jeszcze pojawi sie podczas prezentacji.

## 07.06.2026 - dodanie losowych danych demo do testowania aplikacji

Po tym, jak aplikacja zaczela poprawnie uruchamiac sie z pulpitu, dodalam funkcje, ktora pozwala szybko wypelnic program przykladowymi danymi. Chodzilo o to, zeby podczas prezentacji nie trzeba bylo recznie wpisywac kilku zasobow jeden po drugim. Teraz w oknie programu jest przycisk `Add Demo Resources`.

Wczesniej aplikacja miala juz prosta funkcje `Add Demo Resources`, ale te dane byly stale. To oznaczalo, ze po ponownym kliknieciu czesc zasobow mogla zostac pominieta, bo mialy takie same nazwy. Zmienilam to tak, aby kazde klikniecie tworzylo nowy, losowy pakiet zasobow z unikalnym identyfikatorem w nazwie.

Zmiany zostaly zrobione w serwisie `ResourceService`, a nie bezposrednio w GUI. To jest lepsze technicznie, bo logika tworzenia danych nalezy do warstwy serwisowej, a okno Swing tylko wywoluje gotowa akcje. Dzieki temu `WatchdogFrame` nie robi sie jeszcze wiekszy i latwiej wytlumaczyc strukture projektu.

Nowy pakiet demo dodaje 6 zasobow:

- dzialajacy przykladowy website `https://example.com`;
- celowo zepsuty website, ktory powinien pokazac status `DOWN`;
- TCP check dla DNS `8.8.8.8:53`;
- UDP probe na losowym porcie lokalnym;
- process check dla procesu `java`;
- DATABASE monitor dla lokalnej bazy H2 z zapytaniem `SELECT 1`.

To daje dobry zestaw do pokazania programu, bo mozna od razu sprawdzic rozne typy monitoringu. Jeden zasob jest specjalnie niepoprawny, zeby bylo widac alerty, historie incydentow i zmiane statusu w tabeli. DATABASE demo pokazuje tez, ze projekt ma prawdziwy JDBC monitor, a nie tylko atrape.

Zmienilam tez tekst w interfejsie:

- przycisk nazywa sie teraz `Add Demo Resources`;
- tooltip informuje, ze przycisk dodaje losowe zasoby testowe;
- komunikat po kliknieciu mowi, ile zasobow dodano i sugeruje uzyc `Check Now` albo `Start Monitoring`;
- okno pomocy `Help / About` zostalo dopasowane do nowej nazwy przycisku.

Dodalam rowniez test jednostkowy. Test sprawdza, ze `ResourceService` dodaje 6 zasobow demo, drugie klikniecie dodaje kolejne 6, a wszystkie utworzone zasoby przechodza walidacje modelu `Resource`.

Po zmianach uruchomilam:

- `mvn test` - wynik: 16 testow, 0 bledow;
- `mvn package` - aplikacja zbudowala sie poprawnie;
- nowy `enterprise-watchdog.jar` zostal skopiowany do folderu `watchdog/target/EnterpriseWatchdog`, czyli do folderu uzywanego przez plik uruchomieniowy z pulpitu.

Ta zmiana jest przydatna do raportu i prezentacji, bo pokazuje, ze aplikacja ma nie tylko formularze, ale tez wygodny tryb demonstracyjny. Mozna uruchomic program, kliknac jeden przycisk i od razu pokazac monitoring, statusy, historie, alerty oraz SLA.

## Pelna instrukcja korzystania z programu

Program nazywa sie `Enterprise Watchdog`. Jest to aplikacja desktopowa Java Swing do monitorowania zasobow IT. Mozna ja pokazac jako MVP systemu enterprise: ma zasoby, dashboard, monitorowanie, historie, incydenty, alerty, SLA, baze H2, SMTP i osobny plik uruchomieniowy na pulpicie.

### Jak uruchomic program

Najprostszy sposob to uruchomic plik `Enterprise Watchdog.cmd` z pulpitu. Ten plik przechodzi do folderu `java\project\watchdog\target\EnterpriseWatchdog` i uruchamia `enterprise-watchdog.jar`. Jezeli cos pojdzie zle, okno konsoli zostaje otwarte i pokazuje blad, zamiast znikac bez informacji.

Drugi sposob to uruchomienie z terminala:

`cd watchdog`

`mvn test`

`mvn package`

`java -jar target\enterprise-watchdog.jar`

Do normalnej prezentacji wygodniejszy jest plik uruchomieniowy z pulpitu.

### Co widac po starcie

Po uruchomieniu pojawia sie glowne okno z tytulem `Enterprise Watchdog`. U gory sa statystyki podsumowujace system, na srodku sa zakladki, a na dole sa grupy przyciskow.

Najwazniejsze zakladki:

- `Dashboard` - pokazuje szczegoly wybranego zasobu;
- `Resources` - pokazuje tabele zasobow;
- `History` - otwiera historie kontroli i incydenty;
- `Alerts` - otwiera centrum alertow;
- `SLA` - pokazuje raport SLA.

Najwazniejsze przyciski:

- `Add` - dodaje nowy zasob recznie;
- `Edit` - edytuje zaznaczony zasob;
- `Delete` - usuwa zaznaczony zasob;
- `Add Demo Resources` - dodaje losowy pakiet zasobow testowych;
- `Check Now` - sprawdza zaznaczony zasob od razu;
- `Start Monitoring` - wlacza automatyczne sprawdzanie w tle;
- `Stop Monitoring` - zatrzymuje automatyczne sprawdzanie;
- `View History` - pokazuje wszystkie zapisane kontrole;
- `View Incidents` - pokazuje tylko awarie;
- `SLA Report` - pokazuje procent dostepnosci;
- `Alert Center` - pokazuje wygenerowane alerty;
- `Open Data Folder` - otwiera folder `data`;
- `Settings` - pokazuje konfiguracje zapisu danych;
- `Clear History` - czysci historie, incydenty, alerty i statystyki z aktualnego uruchomienia programu.

### Jak szybko przetestowac program

Najlepsza sciezka do prezentacji:

1. Uruchomic `Enterprise Watchdog.cmd` z pulpitu.
2. Kliknac `Add Demo Resources`.
3. Przejsc do zakladki `Resources`.
4. Zobaczyc, ze pojawilo sie 6 zasobow demo.
5. Wybrac `Demo Website ...` i kliknac `Check Now`.
6. Pokazac, ze zasob moze dostac status `UP`.
7. Wybrac `Demo Broken Website ...` i kliknac `Check Now`.
8. Pokazac, ze zasob dostaje status `DOWN`.
9. Otworzyc `Alert Center`, zeby pokazac alert.
10. Otworzyc `View History`, zeby pokazac zapis kontroli.
11. Otworzyc `View Incidents`, zeby pokazac awarie.
12. Otworzyc `SLA Report`, zeby pokazac obliczanie dostepnosci.
13. Wybrac `Demo H2 Database ...` i kliknac `Check Now`, zeby pokazac realny JDBC monitor.
14. Kliknac `Start Monitoring`, poczekac chwile i pokazac, ze program sprawdza zasoby sam.
15. Kliknac `Stop Monitoring`, kiedy demonstracja jest zakonczona.

### Jak dodac zasob recznie

Klikam `Add`. Otwiera sie dialog z polami:

- `Name` - nazwa zasobu, np. `Company Website`;
- `Type` - typ zasobu: WEBSITE, REST_API, DATABASE, TCP, UDP albo SYSTEM_PROCESS;
- `URL` - adres strony, API albo JDBC;
- `Host` - host dla TCP/UDP/procesu;
- `Port` - port dla TCP/UDP;
- `Interval` - co ile sekund program ma sprawdzac zasob;
- `Timeout` - ile sekund program czeka na odpowiedz;
- `Assertions` - oczekiwany kod HTTP, tekst albo zapytanie SQL;
- `Alert channel` - GUI, SYSTEM_LOG albo EMAIL;
- `Delay` - ile sekund awaria musi trwac przed alertem;
- `Suppression` - ile sekund program ma czekac przed kolejnym alertem dla tego samego zasobu.

Po kliknieciu `Save` zasob trafia do repozytorium, tabela sie odswieza, a `ResourceService` zapisuje dane do H2 i CSV.

### Jak dziala monitoring

Gdy klikam `Check Now`, program bierze aktualnie zaznaczony zasob i przekazuje go do `DefaultResourceChecker`. Ten checker patrzy na typ zasobu:

- WEBSITE i REST_API ida do `HttpResourceChecker`;
- TCP idzie do `TcpResourceChecker`;
- UDP idzie do `UdpResourceChecker`;
- DATABASE idzie do `JdbcResourceChecker`;
- SYSTEM_PROCESS idzie do `SystemProcessChecker`.

Checker zwraca `CheckResult`, czyli wynik kontroli. Wynik ma status, czas odpowiedzi, komunikat i date kontroli. Status moze byc `UP`, `DOWN`, `WARNING` albo `UNKNOWN`.

Po kontroli `WatchdogFrame` aktualizuje tabele, dashboard, statystyki SLA, historie i alerty. Dzieki temu jedno sprawdzenie od razu zmienia kilka miejsc w interfejsie.

Gdy klikam `Start Monitoring`, uruchamia sie `MonitoringService`. Ten serwis co sekunde sprawdza, ktore zasoby powinny miec kolejna kontrole wedlug ich interwalu. Same kontrole ida do puli watkow, dlatego GUI nie zawiesza sie podczas pracy.

### Jak dziala baza danych H2

Program uzywa lokalnej bazy H2:

`jdbc:h2:file:./data/watchdog-db;AUTO_SERVER=TRUE`

Plik bazy znajduje sie w folderze `data`. Najwazniejsze tabele:

- `watchdog_resources` - konfiguracje zasobow;
- `watchdog_checks` - historia wszystkich kontroli;
- `watchdog_incidents` - tylko nieudane kontrole;
- `watchdog_alerts` - zapisane alerty.

Za baze odpowiada klasa `JdbcArchiveStorage`. Ona tworzy tabele, zapisuje zasoby, zapisuje wyniki kontroli i odczytuje zasoby przy starcie programu. CSV nadal istnieje jako import/export i awaryjna kopia.

### Jak dzialaja alerty

Alerty obsluguje `AlertService`. Alert pojawia sie wtedy, gdy wynik kontroli ma status `DOWN`. Program nie wysyla alertu bezmyslnie za kazdym razem, bo ma dwa mechanizmy:

- `delay` - awaria musi trwac okreslona liczbe sekund;
- `suppression` - po wyslaniu alertu program czeka, zanim wysle kolejny dla tego samego zasobu.

Kanaly alertow:

- `GUI` - pokazuje komunikat w aplikacji;
- `SYSTEM_LOG` - zapisuje alert do pliku;
- `EMAIL` - wysyla email przez SMTP, jezeli zmienne `WATCHDOG_SMTP_*` sa ustawione.

### Jak dziala SLA

SLA liczy klasa `SlaStatistics`. Kazdy wynik kontroli jest zapisywany do statystyk zasobu. Program liczy:

- liczbe kontroli;
- liczbe awarii;
- sredni czas odpowiedzi;
- procent dostepnosci;
- downtime;
- czy SLA target zostal naruszony.

Jezeli uptime spadnie ponizej celu ustawionego w zasobie, program pokazuje ostrzezenie SLA.

### Jak dziala struktura kodu

Projekt jest podzielony na warstwy:

- `model` - zwykle klasy danych, np. `Resource`, `ConnectionConfig`, `MonitoringConfig`;
- `repository` - lista zasobow w pamieci;
- `service` - logika aplikacji, np. zasoby, historia, alerty;
- `monitoring` - realne checkery HTTP/TCP/UDP/JDBC/process;
- `storage` - zapis CSV i H2;
- `alert` - rekordy alertow i SMTP;
- `ui` - Swing, tabele, dialogi, dashboard i przyciski;
- `tools` - narzedzia pomocnicze.

Najprostszy przeplyw danych wyglada tak:

`Klikniecie uzytkownika -> WatchdogFrame -> serwis albo checker -> wynik -> tabela, historia, alerty i SLA -> H2/CSV`

Czyli uzytkownik klika przycisk, GUI wywoluje serwis, serwis albo checker wykonuje prace, wynik wraca do GUI, a potem jest zapisany w historii i pokazany w interfejsie.

### Jak wytlumaczyc projekt na prezentacji

Mozna powiedziec:

`To jest desktopowy system monitoringu zasobow IT. Uzytkownik moze dodawac zasoby, sprawdzac je recznie albo automatycznie, obserwowac statusy, historie, incydenty, alerty i SLA. Dane sa zapisywane w lokalnej bazie H2, a aplikacja ma tez import/export CSV. Projekt jest MVP, ale ma elementy typowe dla enterprise: warstwy, serwisy, zapis danych, testy, JDBC, SMTP i plik uruchomieniowy na pulpicie.`

### Co zostalo dopisane w kodzie

W kodzie dodalam komentarze prezentacyjne w najwazniejszych miejscach:

- `App.java` - jak startuje Swing i dlaczego uzywany jest Event Dispatch Thread;
- `WatchdogFrame.java` - jak GUI laczy sie z serwisami i co dzieje sie po kliknieciach;
- `ResourceService.java` - jak ladowane, zapisywane i generowane sa zasoby;
- `MonitoringService.java` - jak dziala automatyczne sprawdzanie w tle;
- `DefaultResourceChecker.java` - jak program wybiera checker wedlug typu zasobu;
- `JdbcArchiveStorage.java` - jak tworzone sa tabele H2 i jak zapisywane sa dane;
- `AlertService.java` - jak dziala delay, suppression, GUI alert, system log i email;
- `HistoryService.java` - jak zapisywana jest historia i incydenty;
- `ResourceTableModel.java` - jak JTable pobiera dane, wyniki i statystyki SLA.

Nie dodawalam komentarza po absolutnie kazdej pojedynczej linijce, bo wtedy kod bylby trudniejszy do czytania i wygladalby mniej profesjonalnie. Zamiast tego opisalam kazdy wazny blok, odpowiedzialnosc klas, przeplyw danych i miejsca, ktore trzeba umiec wytlumaczyc na obronie projektu.

## 01.07.2026 - dopasowanie projektu do checklisty wymagan

Po przeczytaniu dwoch plikow z wymaganiami sprawdzilam, czego jeszcze moze brakowac do spokojnej prezentacji projektu. Funkcjonalnie aplikacja byla juz bardzo blisko kompletna, ale w checklistach byly tez wymagania formalne i techniczne: JavaDoc, UML, konfiguracja zewnetrzna, Java 21, logi WARN oraz brak pustych blokow `catch`.

Najpierw poprawilam konfiguracje Mavena. W `pom.xml` ustawilam:

`maven.compiler.release=21`

To jest wazne, bo projekt mial byc aktualny, ale bez uzalezniania sie od JDK 25. Program nadal moze byc kompilowany na nowszym JDK, ale wynik jest zgodny z Java 21.

Potem dodalam zewnetrzna konfiguracje:

`watchdog/src/main/resources/application.properties`

W tym pliku sa ustawienia bazy H2 i SMTP. Zeby kod byl czysty, powstal tez nowy pakiet:

`com.enterprise.config`

oraz klasa:

`AppConfig`

Ta klasa czyta najpierw zmienne srodowiskowe, potem `application.properties`, a na koncu uzywa wartosci domyslnych. Dzieki temu aplikacja ma standardowa konfiguracje z pliku, ale nadal mozna szybko nadpisac ustawienia przez PowerShell.

Zmienione zostaly:

- `JdbcArchiveStorage` - teraz bierze konfiguracje H2 z `AppConfig`;
- `SmtpEmailSender` - teraz bierze konfiguracje SMTP z `AppConfig`;
- `SettingsDialog` - teraz pokazuje, ze konfiguracja pochodzi z `application.properties` albo zmiennych srodowiskowych.

Kolejny punkt checklisty to JavaDoc. Dodalam `maven-javadoc-plugin` do `pom.xml` oraz komentarze JavaDoc do najwazniejszych klas:

- `App`;
- `WatchdogFrame`;
- `ResourceService`;
- `MonitoringService`;
- `JdbcArchiveStorage`;
- `AlertService`;
- `SmtpEmailSender`;
- `SettingsDialog`;
- `AppLogger`.

Sprawdzilam tez generowanie dokumentacji komenda:

`mvn javadoc:javadoc`

Wynik byl poprawny. Dokumentacja generuje sie do:

`watchdog/target/site/apidocs`

Nastepnie dodalam diagram klas UML w formacie PlantUML:

`docs/class-diagram.puml`

Diagram pokazuje glowne pakiety projektu: UI, model, repository, service, monitoring, storage, alert i config. Pokazuje tez najwazniejsze zaleznosci, np. ze `WatchdogFrame` uzywa serwisow, `MonitoringService` uzywa `ResourceChecker`, a `ResourceService` zapisuje dane przez H2 i CSV.

Poprawilam tez logowanie. W `AppLogger` byl poziom INFO i ERROR, a checklista wspominala o INFO, WARN i ERROR. Dodalam metode:

`warn(...)`

Teraz logger zapisuje wszystkie trzy poziomy do konsoli i do pliku:

`data/watchdog.log`

Przy okazji usunelam puste bloki `catch ignored`. Wczesniej byly miejsca, gdzie blad byl celowo ignorowany, np. przy ustawianiu wygladu systemowego Swing albo przy opcjonalnym ladowaniu sterownika H2. Teraz te sytuacje nadal nie zatrzymuja programu, ale sa zapisywane jako WARN. To lepiej pasuje do wymagania jawnej obslugi bledow.

Podczas finalnego `mvn package` pojawil sie jeden niestabilny test H2. Nie chodzilo o blad SQL, tylko o limit czasu odpowiedzi ustawiony na `1000ms`. Pierwsze uruchomienie H2 potrafi trwac odrobine dluzej, wiec test czasem zwracal `DOWN`. Poprawilam test tak, aby dla realnego H2 checkera limit wynosil `5000ms`. To nie oslabia logiki programu, tylko usuwa przypadkowa niestabilnosc testu.

Po poprawkach uruchomilam:

- `mvn test` - wynik poprawny, 16 testow, 0 bledow;
- `mvn javadoc:javadoc` - wynik poprawny;
- `mvn package` - wynik poprawny;
- skopiowalam nowy `enterprise-watchdog.jar` do folderu `watchdog/target/EnterpriseWatchdog`, czyli do wersji uruchamianej z pulpitu.

Po tej zmianie projekt lepiej spelnia wymagania nie-funkcjonalne:

- Java 21 jest ustawiona w Mavenie;
- konfiguracja zewnetrzna jest w `application.properties`;
- zmienne srodowiskowe nadal moga nadpisywac ustawienia z pliku;
- jest UML;
- jest JavaDoc;
- jest logowanie INFO/WARN/ERROR;
- nie ma pustych blokow `catch ignored`;
- testy i budowanie paczki dzialaja.

To byla bardziej techniczna poprawka niz funkcjonalna, ale bardzo wazna przed oddaniem projektu, bo checklista ocenia nie tylko to, czy program dziala, ale tez jak jest przygotowany jako projekt zaliczeniowy.

## 01.07.2026 - poprawka widocznosci przycisku demo i pliku uruchomieniowego

Po sprawdzeniu aplikacji w oknie okazalo sie, ze przycisk `Add Demo Resources` nie byl widoczny w dolnym panelu. Sam przycisk istnial w kodzie, ale grupa `Resources` miala zbyt malo miejsca i uklad w jednej linii obcinal kolejne przyciski. Poprawilam uklad przyciskow w grupach na siatke z dwiema kolumnami. Dzieki temu przyciski nie znikaja poza widocznym obszarem.

Przywrocilam tez nazwe przycisku na `Add Demo Resources`, bo taka nazwa jest prostsza i zgadza sie z README oraz opisem prezentacji. Funkcja nadal tworzy losowe przykladowe zasoby, ale uzytkownik widzi klasyczna nazwe demo.

Usunelam z projektu wszystkie techniczne komentarze prezentacyjne dodane wczesniej przy opisywaniu kodu. Takie komentarze byly pomocne podczas pracy, ale w finalnej wersji projektu nie powinny wygladac jak dopiski robocze.

Problem z uruchamianiem z pulpitu byl zwiazany z plikiem `Enterprise Watchdog.cmd` na pulpicie. Plik nadal wywolywal stara absolutna sciezke. Przepisalam go tak, aby przechodzil do folderu programu wzgledem pulpitu:

`%~dp0java\project\watchdog\target\EnterpriseWatchdog`

Potem uruchamia `enterprise-watchdog.jar` przez `java.exe` i zostawia okno z komunikatem, jezeli start sie nie uda. Dzieki temu latwiej zobaczyc blad zamiast sytuacji, w ktorej program "nic nie robi".

Po zmianach wykonalam:

- `mvn test` - 16 testow, 0 bledow;
- `mvn package` - budowanie zakonczone poprawnie;
- skopiowanie nowego `enterprise-watchdog.jar` do `watchdog/target/EnterpriseWatchdog`;
- aktualizacje pliku `Enterprise Watchdog.cmd` na pulpicie.

## 01.07.2026 - uporzadkowanie plikow opisowych po polsku

Na koniec poprawilam pliki opisowe, czyli te, ktore sluza do raportu, prezentacji i wyjasnienia projektu, ale nie zmieniaja dzialania samej aplikacji. Najwazniejsza zmiana dotyczyla `README.md`, ktory zostal przepisany na naturalny jezyk polski.

W README opisalam po polsku:

- czym jest Enterprise Watchdog;
- jakie funkcje ma aplikacja;
- jakie typy zasobow obsluguje;
- jak dziala baza H2;
- jak skonfigurowac SMTP;
- gdzie jest UML i JavaDoc;
- jak uruchomic program;
- jak pokazac projekt na prezentacji;
- czego nie edytowac recznie, np. plikow w `target/classes`.

Nie tlumaczylam nazw technicznych, ktore musza zostac zgodne z kodem, np. `ResourceService`, `WatchdogFrame`, `Check Now`, `DATABASE`, `mvn test` albo `application.properties`. Takie nazwy sa czescia projektu i powinny wygladac tak samo w kodzie, dokumentacji i podczas prezentacji.

Poprawilam tez tytul diagramu w `docs/class-diagram.puml`, zeby opis diagramu byl po polsku. Samych nazw klas i pakietow w diagramie nie tlumaczylam, bo musza odpowiadac prawdziwej strukturze kodu.

## 02.07.2026 - naprawa uruchamiania programu z pulpitu

Podczas kolejnego sprawdzenia okazalo sie, ze aplikacja znowu nie startuje z pulpitu. Tym razem problem nie byl w kodzie programu ani w wersji Javy. Sprawdzilam najpierw plik `Enterprise Watchdog.cmd` na pulpicie, potem pliki w katalogu `watchdog/target`.

Wynik byl prosty: glowny plik JAR istnial tutaj:

`watchdog/target/enterprise-watchdog.jar`

Ale brakowalo folderu:

`watchdog/target/EnterpriseWatchdog`

To wlasnie do tego folderu wchodzil plik uruchomieniowy z pulpitu. Jezeli folder zostanie usuniety po czyszczeniu projektu albo po niepelnej przebudowie, skrot na pulpicie nie ma czego uruchomic.

Naprawilam to w kilku krokach:

- odtworzylam folder `watchdog/target/EnterpriseWatchdog`;
- utworzylam w nim podfolder `data`;
- skopiowalam aktualny `enterprise-watchdog.jar` do folderu aplikacji;
- dodalam tam lokalny plik `Enterprise Watchdog.cmd`;
- skopiowalam `install-desktop-shortcut.ps1`;
- poprawilam komunikat w `build-desktop.bat`, zeby mowil o Java 21, a nie o Java 25;
- zmienilam plik `Enterprise Watchdog.cmd` na pulpicie tak, aby mial zapasowa sciezke do JAR-a.

Po tej zmianie plik na pulpicie najpierw probuje uruchomic:

`watchdog/target/EnterpriseWatchdog/enterprise-watchdog.jar`

Jezeli tego folderu nie ma, probuje uruchomic:

`watchdog/target/enterprise-watchdog.jar`

Dzieki temu program powinien startowac nawet wtedy, kiedy folder gotowej aplikacji zostanie przypadkowo usuniety, ale Maven zdazyl juz zbudowac glowny plik JAR.

Sprawdzilam tez wersje Javy w systemie. Komputer ma Java 21, czyli dokladnie taka wersje, jakiej wymaga projekt. Na koniec uruchomilam:

`mvn test`

Wynik: 16 testow, 0 bledow. To potwierdza, ze sama aplikacja nadal kompiluje sie i przechodzi testy.
