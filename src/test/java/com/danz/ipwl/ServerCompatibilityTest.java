package com.danz.ipwl;

import com.danz.ipwl.commands.SecurityCommands;
import com.danz.ipwl.commands.WhitelistCommands;
import com.danz.ipwl.manager.WhitelistManager;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseBox;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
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
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var dispatcher = new CommandDispatcher<CommandSourceStack>();
        WhitelistCommands.register(dispatcher);
        SecurityCommands.register(dispatcher);
        ParseBox.fromFullTree(dispatcher);
        SuggestionBox.fromFullTree(dispatcher);
        var console = new CommandSourceStack(CommandSource.NULL, Vec3.ZERO, Vec2.ZERO, null,
                PermissionSet.ALL_PERMISSIONS, Component.literal("Server"), null);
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

            assertTrue(whitelist.checkPlayerIp("aLeX", "192.0.2.10").allowed);
            assertTrue(whitelist.checkPlayerIp("alex", "2001:db8::1").allowed);
            assertFalse(whitelist.checkPlayerIp("Alex", "192.0.2.11").allowed);
            assertFalse(whitelist.checkPlayerIp("Steve", "192.0.2.10").allowed);
        } finally {
            whitelist.shutdown();
            Files.deleteIfExists(file);
        }
    }
}
