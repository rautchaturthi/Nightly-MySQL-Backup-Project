# Nightly MySQL Backup Manager (Java)

A small Java 17 + Maven application that:
1. Schedules a nightly backup with `ScheduledExecutorService`.
2. Runs `mysqldump` and saves a timestamped `.sql` file.
3. Deletes `.sql` backups older than the configured retention period (7 days by default).
4. Sends a success/failure email using Jakarta Mail.
5. Logs each run to a local log file.

## Requirements
- JDK 17 or newer
- Maven 3.8+
- MySQL client tools (`mysqldump`) installed and available on PATH, or configure its full path
- Network access to your MySQL server
- SMTP account credentials (an app password may be required)

## Setup
1. Clone/download this repository.
2. Copy `config.example.properties` to `config.properties`.
3. Edit the database, backup, schedule, and SMTP values in `config.properties`.
4. Set environment variables before running:
   - `DB_PASSWORD`: MySQL password for the configured database user
   - `MAIL_PASSWORD`: SMTP password/app password for the configured email account
5. Build:
   ```bash
   mvn clean package
   ```
6. Run from the project root:
   ```bash
   java -jar target/nightly-mysql-backup-1.0.0.jar
   ```
   Or specify another properties file:
   ```bash
   java -jar target/nightly-mysql-backup-1.0.0.jar path/to/config.properties
   ```

### Windows PowerShell environment variables (current terminal)
```powershell
$env:DB_PASSWORD="your-mysql-password"
$env:MAIL_PASSWORD="your-smtp-app-password"
```
Set `mysqldump.path` to a path such as `C:/Program Files/MySQL/MySQL Server 8.0/bin/mysqldump.exe` if it is not on PATH.

### Linux/macOS
```bash
export DB_PASSWORD='your-mysql-password'
export MAIL_PASSWORD='your-smtp-app-password'
```

## Configuration
See `config.example.properties`. Default schedule is 02:00:00 local machine time. Retention is based on each backup file's last-modified timestamp. The scheduler runs while this Java process remains running; configure your operating system/service manager to start it automatically and keep it alive.

## Output
- Backups: `backups/`
- Logs: `logs/backup.log`

## Important notes
- Never commit `config.properties`, database passwords, or SMTP credentials.
- The MySQL user needs permission to read the database objects being dumped.
- Test `mysqldump` manually before relying on scheduled backups.
- A successful dump and a successful email are separate operations. If email settings are missing, the backup may still be created but the run will be recorded as an error when notification is attempted.
- This project uses `mysqldump` (not the deprecated `SHOW SLAVE STATUS` task); it implements the exact nightly backup, retention, email, and logging steps shown in the supplied task screenshot.

## Project structure
```text
nightly-mysql-backup/
├── pom.xml
├── config.example.properties
├── README.md
├── .gitignore
└── src/main/java/com/chaturthi/backup/
    ├── Main.java
    ├── AppConfig.java
    ├── BackupLogger.java
    ├── BackupService.java
    └── EmailNotifier.java
```
