package com.chaturthi.backup;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class BackupLogger {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final Path logFile;
    public BackupLogger(Path logFile) throws IOException {
        this.logFile = logFile;
        if (logFile.getParent() != null) Files.createDirectories(logFile.getParent());
        if (!Files.exists(logFile)) Files.createFile(logFile);
    }
    public synchronized void info(String message) { write("INFO", message); }
    public synchronized void error(String message) { write("ERROR", message); }
    private void write(String level, String message) {
        String line = "[" + LocalDateTime.now().format(FORMAT) + "] [" + level + "] " + message
                + System.lineSeparator();
        try { Files.writeString(logFile, line, java.nio.file.StandardOpenOption.APPEND); }
        catch (IOException e) { System.err.println("Could not write log: " + e.getMessage()); }
        System.out.print(line);
    }
}
