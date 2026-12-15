# Cars Manager – курсова работа (Java Swing + JDBC + MS SQL Server)

GUI приложение за управление на таблица `cars` (автомобили) в MS SQL Server.

| Изискване | Къде е реализирано |
|---|---|
| Меню | `File` (Exit), `Data` (Add / Edit / Delete / Refresh), `Help` (About) – `MainWindow.createMenuBar()` |
| INSERT | `Data → Add car...` → `CarDialog` → `CarDao.insert()` |
| SELECT | таблицата в главния прозорец + търсене по марка/модел → `CarDao.findAll()` |
| DELETE | `Data → Delete selected` (с потвърждение) → `CarDao.delete()` |
| UPDATE (по желание) | `Data → Edit selected...` или двоен клик върху ред → `CarDao.update()` |

## Структура

```
CarsApp/
├── pom.xml                      Maven – сваля автоматично Microsoft JDBC драйвера
├── db.properties                настройки за връзка (сървър, база, потребител, парола, webPort)
├── sql/create_database.sql      създава базата CarsDB, таблицата cars и примерни данни
└── src/main
    ├── java/cars/
    │   ├── Main.java            входна точка на десктоп (Swing) версията
    │   ├── MainWindow.java      главен прозорец: меню, таблица, търсене, бутони
    │   ├── CarDialog.java       форма за добавяне/редакция
    │   ├── CarValidator.java    правила за валидация (общи за Swing и уеб)
    │   ├── CarDao.java          целият SQL код (SELECT/INSERT/UPDATE/DELETE, PreparedStatement)
    │   ├── Car.java             модел на един ред от таблицата
    │   ├── DbConfig.java        чете db.properties и сглобява JDBC URL
    │   ├── WebMain.java         входна точка на уеб версията
    │   └── WebServer.java       вграден HTTP сървър + REST API (/api/cars)
    └── resources/web/           уеб frontend: index.html, style.css, app.js
```

## Уеб версия (frontend в браузър)

Освен Swing прозореца има и уеб интерфейс със същите възможности (преглед, търсене, сортиране, добавяне, редакция, изтриване). Ползва същата база и същия `CarDao`, без допълнителни библиотеки.

1. Настрой `db.properties` и създай базата, както по-горе.
2. Във VS Code отвори `src/main/java/cars/WebMain.java` и натисни **Run** (или `mvn compile exec:java "-Dexec.mainClass=cars.WebMain"`).
3. Отвори **http://localhost:8080** в браузър (стартира се и автоматично, ако е възможно). Портът се сменя с `webPort` в `db.properties`.
4. Спри сървъра с червения бутон Stop във VS Code (или Ctrl+C в терминала).

Сървърът слуша само на `localhost`, т.е. не е достъпен от други компютри. REST API:

| Метод | Адрес | Действие |
|---|---|---|
| GET | `/api/cars?q=текст` | SELECT (по избор филтър по марка/модел) |
| POST | `/api/cars` | INSERT |
| PUT | `/api/cars/{id}` | UPDATE |
| DELETE | `/api/cars/{id}` | DELETE |

## Стъпки за стартиране (VS Code)

1. **Софтуер:** JDK 11 или по-нов, Visual Studio Code с *Extension Pack for Java* (включва Maven), и MS SQL Server (вкл. SQL Server Authentication и TCP/IP на порт 1433).
2. **База данни:** отвори `sql/create_database.sql` в SSMS / Azure Data Studio и го изпълни (Execute). Скриптът създава `CarsDB`, таблица `cars` и 6 примерни записа.
3. **Връзка:** редактирай `db.properties`:
   ```
   server=localhost        (в залата: INF-2067-01; за instance: localhost\SQLEXPRESS)
   port=1433               (оставя се празно при named instance)
   database=CarsDB
   user=sa
   password=...
   ```
   Не е нужно прекомпилиране след промяна.
4. **Отваряне:** `File → Open Folder...` → папката `CarsApp`. Изчакай VS Code да импортира Maven проекта (сваля `mssql-jdbc` – нужен е интернет за първия път).
5. **Стартиране:** отвори `src/main/java/cars/Main.java` и натисни **Run** над `main`, или от терминал в папката `CarsApp`:
   ```
   mvn compile exec:java
   ```
   За самостоятелен jar (с вграден драйвер): `mvn package`, после `java -jar target/cars-app-1.0.jar` (стартирай от папката `CarsApp`, за да се намери `db.properties`).

### LocalDB и Windows автентикация

**LocalDB (`(localdb)\MSSQLLocalDB`) не работи с Java.** Microsoft JDBC драйверът не поддържа LocalDB (отворен въпрос в проекта на драйвера: microsoft/mssql-jdbc #1150), а LocalDB не слуша по TCP/IP. Нужен ти е SQL Server, достъпен по TCP/IP:

- **В университетската зала:** `server=INF-2067-01`, `user=sa` (виж указанията UI 6) – нищо допълнително.
- **У дома:** инсталирай безплатния **SQL Server Express** (или Developer). После:
  1. SQL Server Configuration Manager → *SQL Server Network Configuration* → *Protocols for SQLEXPRESS* → **TCP/IP = Enabled**; в *Properties → IP Addresses → IPAll* изчисти *TCP Dynamic Ports* и задай *TCP Port = 1433*; рестартирай услугата SQL Server (SQLEXPRESS).
  2. В `db.properties`: `server=localhost`, `port=1433`, `database=CarsDB`.
  3. Избери вход: 
     - **SQL логин:** в SSMS → Server Properties → Security → *SQL Server and Windows Authentication mode*; активирай логина `sa` със своя парола; в `db.properties` – `integratedSecurity=false`, `user=sa`, `password=...`.
     - **Windows вход** (като `Integrated Security=True`): `integratedSecurity=true`. Нужен е файлът `mssql-jdbc_auth-12.6.1.x64.dll` – намира се в изтегления zip на Microsoft JDBC драйвера (папка `auth\x64`). Копирай го в папка, която е в системния `PATH` (напр. `C:\Windows\System32`), и рестартирай VS Code.
  4. Изпълни `sql/create_database.sql` срещу този сървър.

### Без Maven
Ако Maven не е наличен, свали *Microsoft JDBC Driver for SQL Server* (zip) и в VS Code добави jar файловете от папката `jars` чрез **Referenced Libraries → +** (както в указанията UI 6). Остава всичко друго същото.

## Често срещани проблеми

- **„The TCP/IP connection to the host ... has failed"** – SQL Server не работи, грешен `server`/`port` или TCP/IP е изключен (SQL Server Configuration Manager).
- **„Login failed for user ..."** – грешна парола или е изключен SQL Server Authentication (mixed mode).
- **„Cannot open database CarsDB"** – не е изпълнен `sql/create_database.sql`.
- Празна таблица и съобщение при старт – поправи `db.properties` и натисни `Data → Refresh` (F5).

## Клавишни комбинации

`Ctrl+N` добавяне · `Ctrl+E` редакция · `Delete` изтриване · `F5` обновяване · двоен клик върху ред = редакция · клик върху заглавие на колона = сортиране.
