package com.chaturthi.backup;

import java.io.IOException;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.*;

public class BackupService {
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private final AppConfig config;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final BackupLogger logger;

    public BackupService(AppConfig config) throws IOException {
        this.config = config;
        this.logger = new BackupLogger(config.logFile());
        Files.createDirectories(config.backupDirectory());
    }

    public void start() {
        long initialDelay = secondsUntilNextRun();
        long period = TimeUnit.DAYS.toSeconds(1);
        scheduler.scheduleAtFixedRate(this::runSafely, initialDelay, period, TimeUnit.SECONDS);
        logger.info("Scheduler configured for " + String.format("%02d:%02d:%02d",
                config.backupHour(), config.backupMinute(), config.backupSecond()) + " local time.");
    }

    private long secondsUntilNextRun() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime next = now.withHour(config.backupHour()).withMinute(config.backupMinute())
                .withSecond(config.backupSecond()).withNano(0);
        if (!next.isAfter(now)) next = next.plusDays(1);
        return Duration.between(now, next).getSeconds();
    }

    public void runSafely() {
        try {
            Path backup = createBackup();
            int deleted = rotateOldBackups();
            String message = "Backup successful: " + backup.getFileName() + ". Removed " + deleted + " old backup(s).";
            logger.info(message);
            EmailNotifier.send(config, "MySQL backup succeeded", message);
        } catch (Exception e) {
            String message = "Backup failed: " + e.getMessage();
            logger.error(message);
            try { EmailNotifier.send(config, "MySQL backup FAILED", message); }
            catch (Exception mailError) { logger.error("Failure notification could not be sent: " + mailError.getMessage()); }
        }
    }

    Path createBackup() throws Exception {
        String fileName = config.dbName() + "_" + LocalDateTime.now().format(STAMP) + ".sql";
        Path output = config.backupDirectory().resolve(fileName);
        ProcessBuilder pb = new ProcessBuilder(config.dumpPath(),
                "--host=" + config.dbHost(), "--port=" + config.dbPort(),
                "--user=" + config.dbUser(), "--single-transaction", "--routines", "--triggers",
                config.dbName());
        // MYSQL_PWD avoids exposing the password as a command-line argument.
        String password = System.getenv("DB_PASSWORD");
        if (password != null && !password.isBlank()) pb.environment().put("MYSQL_PWD", password);
        pb.redirectOutput(output.toFile());
        pb.redirectError(ProcessBuilder.Redirect.PIPE);
        Process process = pb.start();
        String errorText;
        try (var error = process.getErrorStream()) { errorText = new String(error.readAllBytes()); }
        int exit = process.waitFor();
        if (exit != 0) {
            Files.deleteIfExists(output);
            throw new IOException("mysqldump exited with code " + exit + ": " + errorText);
        }
        if (!Files.exists(output) || Files.size(output) == 0) {
            Files.deleteIfExists(output);
            throw new IOException("mysqldump produced an empty backup file.");
        }
        return output;
    }

    int rotateOldBackups() throws IOException {
        Instant cutoff = Instant.now().minus(Duration.ofDays(config.retentionDays()));
        int deleted = 0;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(config.backupDirectory(), "*.sql")) {
            for (Path file : stream) {
                if (Files.getLastModifiedTime(file).toInstant().isBefore(cutoff)) {
                    Files.deleteIfExists(file);
                    deleted++;
                    logger.info("Deleted expired backup: " + file.getFileName());
                }
            }
        }
        return deleted;
    }

    public void stop() {
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(10, TimeUnit.SECONDS)) scheduler.shutdownNow();
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
        logger.info("Backup scheduler stopped.");
    }
}
