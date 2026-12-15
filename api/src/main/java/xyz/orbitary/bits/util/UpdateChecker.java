/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.jetbrains.annotations.Nullable;

import xyz.orbitary.bits.config.loader.ConfigLoader;
import xyz.orbitary.bits.log.Logger;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;


public final class UpdateChecker {
    public static final String PROJECT_URL = "https://modrinth.com/mod/orbits";

    private static final String PROJECT_ID = "8ZZ61TMj";
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final ScheduledExecutorService SCHEDULER = Executors.newSingleThreadScheduledExecutor(runnable -> {
        var thread = new Thread(runnable, "Bits-UpdateChecker");
        thread.setDaemon(true);
        return thread;
    });

    private static volatile @Nullable String latestBaseVersion;

    private UpdateChecker() {}

    public static void checkAsync(String loader, String currentVersion) {
        if (disabledByProperty() || currentVersion.isBlank()) return;
        CompletableFuture.runAsync(() -> runCheck(loader, currentVersion));
    }

    public static void startDailyChecks(String loader, String currentVersion) {
        if (disabledByProperty()) return;
        checkAsync(loader, currentVersion);
        SCHEDULER.scheduleWithFixedDelay(() -> runCheck(loader, currentVersion), 24, 24, TimeUnit.HOURS);
    }

    public static void startDailyChecks(Path configFile, String loader, String currentVersion) {
        writeDefaultConfig(configFile);
        if (isEnabled(configFile)) startDailyChecks(loader, currentVersion);
    }

    public static @Nullable Component getMessage(String currentVersion) {
        var text = messageText(currentVersion);
        return text == null ? null : Component.text(text, NamedTextColor.YELLOW);
    }

    private static @Nullable String messageText(String currentVersion) {
        var latest = latestBaseVersion;
        if (latest == null || currentVersion.isBlank()) return null;
        var current = baseVersion(currentVersion);
        if (compareVersions(latest, current) <= 0) return null;
        return "Bits " + latest + " is available (you have " + current + "). Download: " + PROJECT_URL;
    }

    static void writeDefaultConfig(Path configFile) {
        try {
            if (Files.isRegularFile(configFile)) return;
            var loader = ConfigLoader.yaml(configFile);
            var config = loader.load();
            config.set("update-checker.enabled", true);
            loader.save(config);
        } catch (Exception ignored) {}
    }

    static boolean isEnabled(Path configFile) {
        try {
            return ConfigLoader.yaml(configFile).load().getOrDefault("update-checker.enabled", Boolean.class, true);
        } catch (Exception ignored) {
            return true;
        }
    }

    private static boolean disabledByProperty() {
        return Boolean.getBoolean("bits.updateChecker.disabled");
    }

    private static void runCheck(String loader, String currentVersion) {
        var latest = fetchLatestBaseVersion(loader);
        if (latest == null) return;
        latestBaseVersion = latest;

        var message = messageText(currentVersion);
        if (message != null) Logger.warn(message);
    }

    private static @Nullable String fetchLatestBaseVersion(String loader) {
        try {
            var uri = URI.create("https://api.modrinth.com/v2/project/" + PROJECT_ID + "/version?loaders="
              + URLEncoder.encode("[\"" + loader + "\"]", StandardCharsets.UTF_8));
            var request = HttpRequest.newBuilder(uri)
              .header("User-Agent", "Orbitary/Bits-UpdateChecker (https://github.com/Orbitary/Bits)")
              .timeout(Duration.ofSeconds(5))
              .GET()
              .build();
            var response = HttpClient.newBuilder()
              .connectTimeout(Duration.ofSeconds(5))
              .build()
              .send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) return null;

            JsonNode versions = MAPPER.readTree(response.body());
            String latest = null;
            if (versions.isArray()) {
                for (JsonNode version : versions) {
                    JsonNode number = version.path("version_number");
                    if (number.isTextual()) {
                        var base = baseVersion(number.asText());
                        if (latest == null || compareVersions(base, latest) > 0) latest = base;
                    }
                }
            }
            return latest;
        } catch (Exception ignored) {
            return null;
        }
    }

    static String baseVersion(String version) {
        var dash = version.indexOf('-');
        return (dash < 0 ? version : version.substring(0, dash)).trim();
    }

    static int compareVersions(String a, String b) {
        var partsA = a.split("\\.");
        var partsB = b.split("\\.");
        for (int i = 0; i < Math.max(partsA.length, partsB.length); i++) {
            var cmp = Integer.compare(segment(partsA, i), segment(partsB, i));
            if (cmp != 0) return cmp;
        }
        return 0;
    }

    private static int segment(String[] parts, int index) {
        if (index >= parts.length) return 0;
        var value = parts[index].trim();
        var end = 0;
        while (end < value.length() && Character.isDigit(value.charAt(end))) {
            end++;
        }
        return end == 0 ? 0 : Integer.parseInt(value.substring(0, end));
    }

}
