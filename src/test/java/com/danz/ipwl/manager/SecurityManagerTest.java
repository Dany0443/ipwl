package com.danz.ipwl.manager;

import com.danz.ipwl.IPWLMod;
import net.fabricmc.loader.api.FabricLoader;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SecurityManagerTest {
    private static final String IP = "192.0.2.1";
    private Path config;
    private String original;
    private long now = 10_000;
    private SecurityManager security;

    @BeforeEach
    void setUp(@TempDir Path dir) throws IOException {
        config = FabricLoader.getInstance().getConfigDir().resolve("ipwl.json");
        original = Files.exists(config) ? Files.readString(config) : null;
        reload("{}");
        security = new SecurityManager(() -> now, dir.resolve("stats.json").toFile());
    }

    private void reload(String settings) throws IOException {
        Files.writeString(config, settings);
        IPWLMod.reloadConfig();
    }

    @AfterEach
    void tearDown() throws IOException {
        if (security != null) security.shutdown();
        if (original == null) Files.deleteIfExists(config);
        else reload(original);
    }

    @Test
    void oldConfigKeepsDefaultsAndCountsNamesCaseInsensitively() {
        assertTrue(security.checkBruteForce(IP, "Alex"));
        assertTrue(security.checkBruteForce(IP, "ALEX"));
        assertTrue(security.checkBruteForce(IP, "Steve"));
        now += 60_000;
        assertFalse(security.checkBruteForce(IP, "Sam"));
        assertEquals(3_600_000, security.getActiveTempBans().get(IP).remainingMs(now));
        now += 3_600_000;
        assertTrue(security.getActiveTempBans().isEmpty());
        assertFalse(security.removeTempBan(IP));
        assertTrue(security.checkBruteForce(IP, "Sam"));
    }

    @Test
    void reloadAdjustsWindowThresholdAndDurationWithoutChangingActiveBans() throws IOException {
        reload("""
                {"bruteforceWindowMs":100,"bruteforceNameThreshold":2,"bruteforceBanMs":500}
                """);
        assertTrue(security.checkBruteForce(IP, "Alex"));
        now += 101;
        assertTrue(security.checkBruteForce(IP, "Steve"));
        assertFalse(security.checkBruteForce(IP, "Sam"));
        reload("{}");
        now += 499;
        assertTrue(security.isTempBanned(IP));
        now++;
        assertFalse(security.isTempBanned(IP));
    }

    @Test
    void removingBanResetsAttemptsAndCannotExpireAReplacementBan() throws IOException {
        reload("""
                {"bruteforceNameThreshold":2,"bruteforceBanMs":100,"bannedIps":["192.0.2.1"]}
                """);
        assertTrue(security.checkBruteForce(IP, "Alex"));
        assertFalse(security.checkBruteForce(IP, "Steve"));
        assertTrue(security.removeTempBan(IP));
        assertFalse(security.removeTempBan(IP));
        assertTrue(IPWLMod.getConfig().isBannedIp(IP));
        now += 50;
        assertTrue(security.checkBruteForce(IP, "Sam"));
        assertFalse(security.checkBruteForce(IP, "Alex"));
        now += 50;
        assertTrue(security.isTempBanned(IP));
    }

    @Test
    void rateLimitBansAreIndependentAndSupportIpv6Removal() throws IOException {
        reload("""
                {"maxFailuresBeforeTempBan":1,"tempBanDurationMs":1234,"bruteforceBanMs":500}
                """);
        String ip = "2001:db8:0:0:0:0:0:1";
        assertTrue(security.checkRateLimit(ip));
        assertFalse(security.checkRateLimit(ip));
        assertEquals(1234, security.getActiveTempBans().get(ip).remainingMs(now));
        assertTrue(security.removeTempBan("2001:db8::1"));
        assertTrue(security.checkRateLimit(ip));
        assertTrue(security.getActiveTempBans().isEmpty());
    }

    @Test
    void invalidValuesFallBackToDefaults() throws IOException {
        reload("""
                {"bruteforceWindowMs":-10,"bruteforceNameThreshold":0,"bruteforceBanMs":-1}
                """);
        var settings = IPWLMod.getConfig();
        assertEquals(60_000, settings.getBruteforceWindowMs());
        assertEquals(3, settings.getBruteforceNameThreshold());
        assertEquals(3_600_000, settings.getBruteforceBanMs());
    }
}
