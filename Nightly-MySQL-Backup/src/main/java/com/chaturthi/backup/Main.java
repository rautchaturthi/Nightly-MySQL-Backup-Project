package com.chaturthi.backup;

import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;

public class Main {
    public static void main(String[] args) throws Exception {
        Path configPath = Path.of(args.length > 0 ? args[0] : "config.properties");
        AppConfig config = AppConfig.load(configPath);
        BackupService service = new BackupService(config);
        service.start();
        System.out.println("Nightly backup scheduler started. Press Ctrl+C to stop.");
        Runtime.getRuntime().addShutdownHook(new Thread(service::stop));
        new CountDownLatch(1).await();
    }
}
