package com.chaturthi.backup;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public record AppConfig(
        Path backupDirectory, Path logFile, int retentionDays,
        int backupHour, int backupMinute, int backupSecond,
        String dumpPath, String dbHost, int dbPort, String dbName, String dbUser,
        String smtpHost, int smtpPort, String mailFrom, String mailTo, String mailUsername
) {
    public static AppConfig load(Path file) throws Exception {
        if (!Files.exists(file)) {
            throw new IllegalArgumentException("Configuration file not found: " + file
                    + ". Copy config.example.properties to config.properties and edit it.");
        }
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file)) { p.load(in); }
        AppConfig c = new AppConfig(
                Path.of(p.getProperty("backup.directory", "backups")),
                Path.of(p.getProperty("log.file", "logs/backup.log")),
                Integer.parseInt(p.getProperty("backup.retention.days", "7")),
                Integer.parseInt(p.getProperty("backup.hour", "2")),
                Integer.parseInt(p.getProperty("backup.minute", "0")),
                Integer.parseInt(p.getProperty("backup.second", "0")),
                required(p, "mysqldump.path"), required(p, "database.host"),
                Integer.parseInt(p.getProperty("database.port", "3306")),
                required(p, "database.name"), required(p, "database.user"),
                required(p, "mail.smtp.host"), Integer.parseInt(p.getProperty("mail.smtp.port", "587")),
                required(p, "mail.from"), required(p, "mail.to"), required(p, "mail.username")
        );
        if (c.retentionDays < 1) throw new IllegalArgumentException("backup.retention.days must be at least 1");
        if (c.backupHour < 0 || c.backupHour > 23 || c.backupMinute < 0 || c.backupMinute > 59
                || c.backupSecond < 0 || c.backupSecond > 59) throw new IllegalArgumentException("Invalid backup time");
        return c;
    }
    private static String required(Properties p, String key) {
        String value = p.getProperty(key);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Missing configuration: " + key);
        return value.trim();
    }
}
