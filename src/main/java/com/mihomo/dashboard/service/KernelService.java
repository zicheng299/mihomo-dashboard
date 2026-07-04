package com.mihomo.dashboard.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Manages the mihomo kernel process lifecycle — start / stop / status.
 * Captures stdout when started from this dashboard and serves it as logs.
 */
@Slf4j
@Service
public class KernelService {

    private final MihomoApiClient apiClient;

    private static final String MIHOMO_DIR = System.getenv().getOrDefault("MIHOMO_PATH", "C:\\Develop\\mihomo");
    private static final String MIHOMO_EXE = "mihomo-windows-386-go125.exe";
    private static final int LOG_CAPACITY = 500;

    private Process process;
    private final List<Map<String, String>> logBuffer = new CopyOnWriteArrayList<>();
    private boolean selfStarted = false;

    public KernelService(MihomoApiClient apiClient) {
        this.apiClient = apiClient;
    }

    // ── Public API ──────────────────────────────────────────────

    public boolean isRunning() {
        return apiClient.getVersion() != null;
    }

    /**
     * Start mihomo. Captures stdout into a ring buffer for the logs view.
     */
    public synchronized boolean start() {
        if (isRunning()) {
            log.info("mihomo already running (API reachable), skip start");
            return true;
        }
        if (process != null && process.isAlive()) {
            log.info("Process already alive, skip start");
            return true;
        }

        ProcessBuilder pb = new ProcessBuilder(
                "cmd.exe", "/c",
                "cd /d " + MIHOMO_DIR + " && "
                + MIHOMO_DIR + "\\" + MIHOMO_EXE
                + " -d " + MIHOMO_DIR
                + " -f " + MIHOMO_DIR + "\\config.yaml"
        );
        pb.directory(new File(MIHOMO_DIR));
        pb.redirectErrorStream(true);

        try {
            process = pb.start();
            logBuffer.clear();
            selfStarted = true;

            // Capture stdout into ring buffer
            new Thread(() -> {
                try (var reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        appendLog(line);
                    }
                } catch (IOException ignored) {
                }
            }, "mihomo-stdout-logger").start();

            log.info("mihomo started, PID={}", process.pid());
            return true;
        } catch (IOException e) {
            log.error("Failed to start mihomo: {}", e.getMessage());
            return false;
        }
    }

    public synchronized boolean stop() {
        selfStarted = false;
        boolean killed = false;

        // Try graceful destroy on tracked Process reference
        if (process != null && process.isAlive()) {
            process.destroy();
            try {
                killed = process.waitFor(3, java.util.concurrent.TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            if (!killed) {
                process.destroyForcibly();
            }
        }

        // Fallback: kill by executable name on Windows
        if (isRunning()) {
            try {
                new ProcessBuilder("taskkill", "/F", "/IM", MIHOMO_EXE)
                        .start().waitFor(5, java.util.concurrent.TimeUnit.SECONDS);
            } catch (Exception e) {
                log.warn("taskkill fallback failed: {}", e.getMessage());
            }
        }

        // Wait a moment for sockets to release
        try { Thread.sleep(800); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }

        boolean stillRunning = isRunning();
        if (!stillRunning) {
            logBuffer.clear();  // ← 清空日志，避免前端看到残留
            log.info("mihomo stopped");
        }
        return !stillRunning;
    }

    /**
     * Returns the captured log entries (newest first).
     */
    public List<Map<String, String>> getLogs(int limit) {
        List<Map<String, String>> snapshot = new ArrayList<>(logBuffer);
        int from = Math.max(0, snapshot.size() - Math.min(limit, snapshot.size()));
        List<Map<String, String>> tail = snapshot.subList(from, snapshot.size());
        // reverse so newest is first
        List<Map<String, String>> reversed = new ArrayList<>(tail);
        Collections.reverse(reversed);
        return reversed;
    }

    public Map<String, Object> getStatus() {
        boolean running = isRunning();
        String version = running ? apiClient.getVersion() : null;
        return Map.of(
                "running", running,
                "version", version != null ? version : "unknown",
                "mode", getMode(),
                "exe", MIHOMO_DIR + "\\" + MIHOMO_EXE,
                "workDir", MIHOMO_DIR,
                "startCmd", "cd " + MIHOMO_DIR + " && .\\" + MIHOMO_EXE + " -d . -f config.yaml",
                "selfStarted", selfStarted,
                "logSource", selfStarted ? "进程 stdout" : "外部进程（日志不可用，请通过面板启动）"
        );
    }

    // ── Mode ─────────────────────────────────────────────────

    public String getMode() {
        return readConfigValue("mode", "rule");
    }

    public boolean setMode(String newMode) {
        String oldMode = getMode();
        if (oldMode.equals(newMode)) return true;

        try {
            updateConfigValue("mode", newMode);
            hotReload();
            log.info("Mode changed: {} → {}", oldMode, newMode);
            return true;
        } catch (IOException e) {
            log.error("Failed to change mode: {}", e.getMessage());
            return false;
        }
    }

    // ── Config helpers ───────────────────────────────────────

    private String readConfigValue(String key, String defaultVal) {
        try {
            Path configPath = Path.of(MIHOMO_DIR, "config.yaml");
            List<String> lines = Files.readAllLines(configPath);
            for (String line : lines) {
                String trimmed = line.strip();
                if (trimmed.startsWith(key + ":")) {
                    String val = trimmed.substring(key.length() + 1).strip();
                    // strip quotes
                    if (val.startsWith("\"") && val.endsWith("\"")) val = val.substring(1, val.length() - 1);
                    return val;
                }
            }
        } catch (IOException e) {
            log.debug("Failed to read {} from config: {}", key, e.getMessage());
        }
        return defaultVal;
    }

    private void updateConfigValue(String key, String value) throws IOException {
        Path configPath = Path.of(MIHOMO_DIR, "config.yaml");
        List<String> lines = Files.readAllLines(configPath);
        boolean found = false;
        for (int i = 0; i < lines.size(); i++) {
            String trimmed = lines.get(i).strip();
            if (trimmed.startsWith(key + ":")) {
                int indent = lines.get(i).indexOf(key);
                String prefix = " ".repeat(Math.max(0, indent));
                lines.set(i, prefix + key + ": \"" + value + "\"");
                found = true;
                break;
            }
        }
        if (!found) {
            lines.add(0, key + ": \"" + value + "\"");
        }
        Files.write(configPath, lines);
    }

    private void hotReload() throws IOException {
        String rawYaml = Files.readString(Path.of(MIHOMO_DIR, "config.yaml"));
        apiClient.updateConfig(rawYaml);
    }

    // ── Internal ────────────────────────────────────────────────

    private void appendLog(String line) {
        String level = "info";
        String payload = line;

        // Try to parse mihomo's structured log format:
        // time="2026-07-04T01:41:54.160+08:00" level=info msg="Initial configuration complete..."
        if (line.contains("level=")) {
            int li = line.indexOf("level=");
            int le = line.indexOf(' ', li + 6);
            if (le < 0) le = line.length();
            level = line.substring(li + 6, le);
        }

        Map<String, String> entry = new LinkedHashMap<>();
        entry.put("payload", payload);
        entry.put("level", level);
        logBuffer.add(entry);

        // Ring buffer: drop oldest when full
        while (logBuffer.size() > LOG_CAPACITY) {
            logBuffer.remove(0);
        }
    }
}
