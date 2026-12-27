package com.danz.ipwl;

import com.danz.ipwl.commands.SecurityCommands;
import com.danz.ipwl.commands.WhitelistCommands;
import com.danz.ipwl.manager.WhitelistManager;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.server.command.CommandOutput;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.Bootstrap;
import net.minecraft.command.permission.PermissionPredicate;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;
import org.spongepowered.asm.mixin.MixinEnvironment;

import java.io.IOException;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerCompatibilityTest {
    @Test
    void serverLoadsIpwlAndAppliesMixins() {
        assertTrue(FabricLoader.getInstance().isModLoaded(IPWLMod.MOD_ID));
        MixinEnvironment.getCurrentEnvironment().audit();
    }

    @Test
    void registersServerCommands() {
        SharedConstants.createGameVersion();
        Bootstrap.initialize();
        var dispatcher = new CommandDispatcher<ServerCommandSource>();
        WhitelistCommands.register(dispatcher);
        SecurityCommands.register(dispatcher);
        var console = new ServerCommandSource(CommandOutput.DUMMY, Vec3d.ZERO, Vec2f.ZERO, null,
                PermissionPredicate.ALL, "Server", Text.literal("Server"), null, null);
        for (String command : new String[]{"ipwl add Alex 192.0.2.10", "lockdown on", "seen Alex",
                "connections", "security status", "ipwl tempban list", "ipwl tempban remove 2001:db8::1"}) {
            var parsed = dispatcher.parse(command, console);
            assertFalse(parsed.getReader().canRead(), command);
            assertNotNull(parsed.getContext().getCommand(), command);
        }
    }

    @Test
    void whitelistMatchesPlayerAndAddressAfterReload() throws IOException {
        IPWLMod.reloadConfig();
        // Refuse to overwrite an existing whitelist if run outside Gradle's test directory.
        var file = Files.createFile(FabricLoader.getInstance().getConfigDir().resolve("ipwl_whitelist.json"));
        WhitelistManager whitelist = new WhitelistManager();
        try {
            whitelist.addPlayer("Alex", "192.0.2.10");
            whitelist.addIpToPlayer("Alex", "2001:db8::/32");
            whitelist.reload();

            assertTrue(whitelist.checkPlayerIp("Alex", "192.0.2.10").allowed);
            assertTrue(whitelist.checkPlayerIp("Alex", "2001:db8::1").allowed);
            assertFalse(whitelist.checkPlayerIp("Alex", "192.0.2.11").allowed);
            assertFalse(whitelist.checkPlayerIp("Steve", "192.0.2.10").allowed);
        } finally {
            whitelist.shutdown();
            Files.deleteIfExists(file);
        }
    }
}
