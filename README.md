# Smart Irrigation Scheduler

A JavaFX-based smart irrigation dashboard that decides when to water plants based on soil moisture, temperature, rain forecast, schedule state, and configurable threshold values.

## Features

- Modern JavaFX dashboard with cards, gauge, chart, logs, settings, and scheduler sections.
- Controller-based irrigation decisions.
- Real schedule watcher that executes enabled schedules when their time matches the system clock.
- Open-Meteo weather API integration for live temperature and rain status.
- MySQL logging using JDBC.
- Local text-file logging backup.
- Responsive dashboard layout and animated sidebar plant art.

## Project Structure

```text
.
├── src/                    Java source files
├── resources/              JavaFX CSS
├── docs/                   Database schema and project notes
├── lib/                    Local dependency jars, ignored by Git
├── build-dashboard.ps1     Compile script
├── run-dashboard.ps1       Run script
├── db.example.properties   Safe database config template
└── README.md
```

## Requirements

- BellSoft Liberica JDK Full with JavaFX, currently expected at:

```text
C:\Program Files\BellSoft\LibericaJDK-25-Full
```

- MySQL Server running locally.
- MySQL Connector/J jar in:

```text
lib\mysql-connector-j-9.6.0.jar
```

## Database Setup

The app can create the database and table automatically. You can also run:

```sql
docs/schema.sql
```

Create a local database config file:

```powershell
Copy-Item db.example.properties db.properties
```

Then edit `db.properties` with your local MySQL password:

```properties
db.host=localhost
db.port=3306
db.user=root
db.password=your_mysql_password
```

Do not upload `db.properties` to GitHub. It is ignored because it contains local credentials.

## Build

```powershell
powershell -ExecutionPolicy Bypass -File .\build-dashboard.ps1
```

## Run

```powershell
powershell -ExecutionPolicy Bypass -File .\run-dashboard.ps1
```

## Test MySQL Logging

1. Run the app.
2. Click `Start Irrigation`.
3. Wait a few seconds for log entries.
4. In MySQL Workbench, run:

```sql
USE smart_irrigation;
SELECT * FROM irrigation_logs;
```

## Main Classes

- `SmartIrrigationGUI`: JavaFX dashboard and UI event handling.
- `Controller`: irrigation decision logic.
- `SensorData`: sensor value model.
- `MonitorThread`: background monitoring loop.
- `DataLogger`: text-file logging.
- `DatabaseManager`: MySQL connection, table creation, and log inserts.

## Decision Logic

- If rain is expected, skip irrigation.
- If soil moisture is below the threshold and temperature is high, increase watering.
- If soil moisture is below the threshold and temperature is normal, start irrigation.
- If soil moisture is sufficient, do not irrigate.

## Future Improvements

- Add login/authentication.
- Add CSV/PDF report export.
- Add hardware sensor support with Arduino, ESP32, or Raspberry Pi.
- Store weather API history for analytics.
