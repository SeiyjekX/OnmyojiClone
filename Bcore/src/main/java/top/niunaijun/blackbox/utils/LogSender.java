package top.niunaijun.blackbox.utils;

import java.io.File;

/**
 * Disabled. The upstream engine uploaded full logcat dumps to a third party server after crashes.
 * This build never sends logs off the device.
 */
public class LogSender {
    public static String send(String chatId, File logFile, String caption) {
        return "Log upload is disabled in this build";
    }
}
