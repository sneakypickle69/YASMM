package com.daniel.services.logger;

import com.daniel.services.create.VersionPickerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AwesomeLogger {
    private static Logger getLogger() {
        return LoggerFactory.getLogger(VersionPickerService.class);
    }

    public static void info(String message) {
        getLogger().info(message);
    }

    public static void warn(String message) {
        getLogger().warn(message);
    }

    public static void error(String message) {
        getLogger().error(message);
    }
}
