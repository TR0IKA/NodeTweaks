package dev.nodevin.tweaks;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.keybind.KeybindManager;
import dev.nodevin.tweaks.modules.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NodeTweaks implements ClientModInitializer {
    public static final String MOD_ID = "nodetweaks";
    public static final Logger LOG = LoggerFactory.getLogger("NodeTweaks");
    public static String VERSION = "dev";

    @Override
    public void onInitializeClient() {
        VERSION = FabricLoader.getInstance().getModContainer(MOD_ID)
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("dev");
        migrateOldConfig();
        ConfigManager.load();
        dev.nodevin.tweaks.util.ImageStore.init();
        dev.nodevin.tweaks.games.GameStore.load();
        ModuleManager.init();
        dev.nodevin.tweaks.modules.GhostBlocks.register();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            try {
                KeybindManager.tick(client);
                ModuleManager.tick(client);
                dev.nodevin.tweaks.games.GameStore.tick();
                ConfigManager.tickSave();
            } catch (Throwable t) {
                LOG.error("Ошибка в тике NodeTweaks", t);
            }
        });
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            dev.nodevin.tweaks.games.GameStore.saveNow();
            ConfigManager.saveNow();
        });
        dev.nodevin.tweaks.util.Hud.register();
        net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (player == net.minecraft.client.MinecraftClient.getInstance().player) {
                dev.nodevin.tweaks.modules.SprintReset.onAttack();
                dev.nodevin.tweaks.modules.AimAssist.onAttack();
                dev.nodevin.tweaks.combat.RotationController.triggerManual();
            }
            return net.minecraft.util.ActionResult.PASS;
        });
        // автоответ: входящие сообщения чата и системные сообщения
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.CHAT.register(
                (message, signed, sender, params, ts) -> dev.nodevin.tweaks.modules.AutoReply.onMessage(message.getString()));
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register(
                (message, overlay) -> {
                    if (!overlay) dev.nodevin.tweaks.modules.AutoReply.onMessage(message.getString());
                });
        // профиль, привязанный к серверу, включается при входе
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            var entry = client.getCurrentServerEntry();
            if (entry == null) return;
            String bound = ConfigManager.serverProfile(entry.address);
            if (bound != null && dev.nodevin.tweaks.profile.ProfileManager.list().contains(bound)) {
                dev.nodevin.tweaks.profile.ProfileManager.switchTo(bound);
                dev.nodevin.tweaks.util.Stats.log("Профиль «" + bound + "» для сервера " + entry.address);
            }
        });
        LOG.info("NodeTweaks {} загружен", VERSION);
    }

    /** Мод раньше назывался Nodevin AFK: при первом запуске копирует старую папку config/nodevinafk в config/nodetweaks. */
    private static void migrateOldConfig() {
        try {
            java.nio.file.Path cfg = FabricLoader.getInstance().getConfigDir();
            java.nio.file.Path old = cfg.resolve("nodevinafk"), neu = cfg.resolve("nodetweaks");
            if (!java.nio.file.Files.isDirectory(old) || java.nio.file.Files.exists(neu)) return;
            java.util.List<java.nio.file.Path> all;
            try (var s = java.nio.file.Files.walk(old)) {
                all = s.toList();
            }
            for (java.nio.file.Path p : all) {
                java.nio.file.Path t = neu.resolve(old.relativize(p).toString());
                if (java.nio.file.Files.isDirectory(p)) java.nio.file.Files.createDirectories(t);
                else {
                    java.nio.file.Files.createDirectories(t.getParent());
                    java.nio.file.Files.copy(p, t);
                }
            }
            LOG.info("Настройки перенесены из config/nodevinafk в config/nodetweaks");
        } catch (Throwable t) {
            LOG.warn("Не удалось перенести старые настройки", t);
        }
    }
}
