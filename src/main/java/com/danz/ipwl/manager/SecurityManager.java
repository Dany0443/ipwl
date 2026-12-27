package com.danz.ipwl.manager;

import com.danz.ipwl.IPWLMod;
import com.danz.ipwl.config.IPWLMessages;
import com.google.gson.*;
import net.minecraft.network.chat.Component;

import java.io.File;
import net.fabricmc.loader.api.FabricLoader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.net.InetAddress;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

public class SecurityManager {
    private final Map<String, AtomicInteger> connectionCounts = new ConcurrentHashMap<>();
    private final Map<String, LoginHistory> history = new ConcurrentHashMap<>();
    private final Map<String, TempBan> tempBans = new ConcurrentHashMap<>();
    private final LongSupplier clock;
    private final ScheduledExecutorService cleanup = Executors.newSingleThreadScheduledExecutor(
            Thread.ofPlatform().daemon().name("ipwl-ban-cleaner").factory());

    public record TempBan(long startedAt, long durationMs, String reason) {
        public long remainingMs(long now) {
            return durationMs - Math.max(0, now - startedAt);
        }
    }

    private static final class LoginHistory {
        final Map<String, Long> names = new HashMap<>();
        long lastConnection = -1;
        int failures;
    }

    private final File statsFile;
    private SecurityStats stats = new SecurityStats();
    private volatile boolean lockdownMode = false;

    public SecurityManager() {
        this(System::currentTimeMillis, FabricLoader.getInstance().getConfigDir().resolve("ipwl-stats.json").toFile());
    }

    SecurityManager(LongSupplier clock, File statsFile) {
        this.clock = clock;
        this.statsFile = statsFile;
        loadStats();
        cleanup.scheduleWithFixedDelay(this::purgeExpiredBans, 1, 1, TimeUnit.MINUTES);
    }

    // -------------------------------------------------------------------------
    // Stats
    // -------------------------------------------------------------------------

    public void recordAllowedConnection()  { stats.sessionAllowed.incrementAndGet();      stats.totalAllowed.incrementAndGet(); }
    public void recordBlockedConnection()  { stats.sessionBlocked.incrementAndGet();      stats.totalBlocked.incrementAndGet(); }
    public void recordDuplicateAttempt()   { stats.sessionDuplicates.incrementAndGet();   stats.totalDuplicates.incrementAndGet(); }

    // -------------------------------------------------------------------------
    // Bruteforce detection
    // -------------------------------------------------------------------------

    public boolean checkBruteForce(String ip, String username) {
        var config = IPWLMod.getConfig();
        LoginHistory data = history.computeIfAbsent(ip, key -> new LoginHistory());
        synchronized (data) {
            if (isTempBanned(ip)) return false;
            long now = clock.getAsLong();
            data.names.values().removeIf(time -> now - time > config.getBruteforceWindowMs());
            data.names.put(username.toLowerCase(Locale.ROOT), now);
            if (data.names.size() < config.getBruteforceNameThreshold()) return true;

            applyTempBan(ip, data, config.getBruteforceBanMs(), "bruteforce (" + data.names.size()
                    + " names in " + config.getBruteforceWindowMs() + " ms)");
            return false;
        }
    }

    public boolean checkRateLimit(String ip) {
        var config = IPWLMod.getConfig();
        if (!config.isEnableRateLimit()) return true;

        LoginHistory data = history.computeIfAbsent(ip, key -> new LoginHistory());
        synchronized (data) {
            if (isTempBanned(ip)) return false;
            long now = clock.getAsLong();
            if (data.lastConnection < 0 || now - data.lastConnection >= config.getRateLimitWindowMs()) {
                data.lastConnection = now;
                return true;
            }
            stats.sessionRateLimitHits.incrementAndGet();
            stats.totalRateLimitHits.incrementAndGet();
            if (++data.failures >= config.getMaxFailuresBeforeTempBan()) {
                applyTempBan(ip, data, config.getTempBanDurationMs(), "rate limit (" + data.failures + " rapid attempts)");
            }
            return false;
        }
    }

    // -------------------------------------------------------------------------
    // Connection counting
    // -------------------------------------------------------------------------

    public boolean addConnection(String ip) {
        int max = IPWLMod.getConfig().getMaxConnectionsPerIp();
        if (max <= 0) return true;
        AtomicInteger count = connectionCounts.computeIfAbsent(ip, k -> new AtomicInteger(0));
        if (count.incrementAndGet() > max) { count.decrementAndGet(); return false; }
        return true;
    }

    public void removeConnection(String ip) {
        AtomicInteger count = connectionCounts.get(ip);
        if (count != null && count.decrementAndGet() <= 0) connectionCounts.remove(ip);
    }

    // -------------------------------------------------------------------------
    // Temp bans
    // -------------------------------------------------------------------------

    // Drop both counters when a ban starts so expiry and manual removal give a fresh start.
    private void applyTempBan(String ip, LoginHistory data, long durationMs, String reason) {
        TempBan ban = new TempBan(clock.getAsLong(), durationMs, reason);
        if (tempBans.putIfAbsent(ip, ban) == null) {
            history.remove(ip, data);
            IPWLMod.LOGGER.warn("[IPWL SECURITY] IP {} temp-banned for {} ms - {}", ip, durationMs, reason);
        }
    }

    public boolean isTempBanned(String ip) {
        TempBan ban = tempBans.get(ip);
        if (ban == null) return false;
        if (ban.remainingMs(clock.getAsLong()) > 0) return true;
        tempBans.remove(ip, ban);
        return false;
    }

    public boolean removeTempBan(String ip) {
        TempBan ban = tempBans.remove(ip);
        if (ban == null && ip.contains(":")) {
            // Minecraft records expanded IPv6 literals. Also accept compressed input without DNS lookups.
            try {
                ban = tempBans.remove(InetAddress.ofLiteral(ip).getHostAddress());
            } catch (IllegalArgumentException invalidIp) {
                return false;
            }
        }
        return ban != null && ban.remainingMs(clock.getAsLong()) > 0;
    }

    private void purgeExpiredBans() {
        long now = clock.getAsLong();
        tempBans.values().removeIf(ban -> ban.remainingMs(now) <= 0);
    }

    public Map<String, TempBan> getActiveTempBans() {
        purgeExpiredBans();
        return new TreeMap<>(tempBans);
    }

    // -------------------------------------------------------------------------
    // Lockdown
    // -------------------------------------------------------------------------

    public boolean isLockdownMode() { return lockdownMode; }

    public void setLockdownMode(boolean enabled) {
        this.lockdownMode = enabled;
        if (enabled) IPWLMod.LOGGER.warn("[IPWL SECURITY] LOCKDOWN MODE ENABLED - only admins can join.");
        else         IPWLMod.LOGGER.info("[IPWL SECURITY] Lockdown mode disabled. Normal joining resumed.");
    }

    // -------------------------------------------------------------------------
    // Status report
    // -------------------------------------------------------------------------

    public List<Component> getStatus() {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(IPWLMessages.get("ipwl.status.header")));
        lines.add(Component.literal(IPWLMessages.fmt("ipwl.status.lockdown",
            lockdownMode ? "§cENABLED" : "§aDISABLED")));
        lines.add(Component.literal(IPWLMessages.fmt("ipwl.status.connections",  connectionCounts.size())));
        purgeExpiredBans();
        lines.add(Component.literal(IPWLMessages.fmt("ipwl.status.temp_bans",    tempBans.size())));
        lines.add(Component.literal(IPWLMessages.get("ipwl.status.session_header")));
        lines.add(Component.literal(IPWLMessages.fmt("ipwl.status.allowed",      stats.sessionAllowed.get())));
        lines.add(Component.literal(IPWLMessages.fmt("ipwl.status.blocked",      stats.sessionBlocked.get())));
        lines.add(Component.literal(IPWLMessages.fmt("ipwl.status.dupes",        stats.sessionDuplicates.get())));
        lines.add(Component.literal(IPWLMessages.fmt("ipwl.status.ratelimit",    stats.sessionRateLimitHits.get())));
        lines.add(Component.literal(IPWLMessages.get("ipwl.status.alltime_header")));
        lines.add(Component.literal(IPWLMessages.fmt("ipwl.status.allowed",      stats.totalAllowed.get())));
        lines.add(Component.literal(IPWLMessages.fmt("ipwl.status.blocked",      stats.totalBlocked.get())));
        return lines;
    }

    // -------------------------------------------------------------------------
    // Persistence
    // -------------------------------------------------------------------------

    private void loadStats() {
        if (!statsFile.exists()) return;
        try (FileReader reader = new FileReader(statsFile)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            if (json.has("totalAllowed"))       stats.totalAllowed.set(json.get("totalAllowed").getAsInt());
            if (json.has("totalBlocked"))       stats.totalBlocked.set(json.get("totalBlocked").getAsInt());
            if (json.has("totalDuplicates"))    stats.totalDuplicates.set(json.get("totalDuplicates").getAsInt());
            if (json.has("totalRateLimitHits")) stats.totalRateLimitHits.set(json.get("totalRateLimitHits").getAsInt());
        } catch (Exception e) {
            IPWLMod.LOGGER.error("Failed to load security stats", e);
        }
    }

    public void saveStats() {
        try (FileWriter writer = new FileWriter(statsFile)) {
            JsonObject json = new JsonObject();
            json.addProperty("totalAllowed",       stats.totalAllowed.get());
            json.addProperty("totalBlocked",       stats.totalBlocked.get());
            json.addProperty("totalDuplicates",    stats.totalDuplicates.get());
            json.addProperty("totalRateLimitHits", stats.totalRateLimitHits.get());
            new GsonBuilder().setPrettyPrinting().create().toJson(json, writer);
        } catch (IOException e) {
            IPWLMod.LOGGER.error("Failed to save security stats", e);
        }
    }

    public void shutdown() {
        cleanup.shutdownNow();
        saveStats();
        IPWLMod.LOGGER.info("Security manager shutdown, statistics saved");
    }

    // -------------------------------------------------------------------------
    // Inner types
    // -------------------------------------------------------------------------

    private static class SecurityStats {
        public final AtomicInteger sessionAllowed      = new AtomicInteger(0);
        public final AtomicInteger sessionBlocked      = new AtomicInteger(0);
        public final AtomicInteger sessionDuplicates   = new AtomicInteger(0);
        public final AtomicInteger sessionRateLimitHits = new AtomicInteger(0);

        public final AtomicInteger totalAllowed        = new AtomicInteger(0);
        public final AtomicInteger totalBlocked        = new AtomicInteger(0);
        public final AtomicInteger totalDuplicates     = new AtomicInteger(0);
        public final AtomicInteger totalRateLimitHits  = new AtomicInteger(0);
    }
}