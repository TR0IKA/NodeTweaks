package dev.nodevin.afk;

import dev.nodevin.afk.config.ConfigManager;
import dev.nodevin.afk.keybind.KeybindManager;
import dev.nodevin.afk.modules.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NodevinAFK implements ClientModInitializer {
    public static final String MOD_ID = "nodevinafk";
    public static final Logger LOG = LoggerFactory.getLogger("NodevinAFK");
    public static String VERSION = "dev";

    @Override
    public void onInitializeClient() {
        VERSION = FabricLoader.getInstance().getModContainer(MOD_ID)
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("dev");
        ConfigManager.load();
        dev.nodevin.afk.util.ImageStore.init();
        dev.nodevin.afk.games.GameStore.load();
        ModuleManager.init();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            try {
                KeybindManager.tick(client);
                ModuleManager.tick(client);
                dev.nodevin.afk.games.GameStore.tick();
                ConfigManager.tickSave();
            } catch (Throwable t) {
                LOG.error("Ошибка в тике Nodevin AFK", t);
            }
        });
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            dev.nodevin.afk.games.GameStore.saveNow();
            ConfigManager.saveNow();
        });
        dev.nodevin.afk.util.Hud.register();
        // автоответ: входящие сообщения чата и системные сообщения
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.CHAT.register(
                (message, signed, sender, params, ts) -> dev.nodevin.afk.modules.AutoReply.onMessage(message.getString()));
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register(
                (message, overlay) -> {
                    if (!overlay) dev.nodevin.afk.modules.AutoReply.onMessage(message.getString());
                });
        // профиль, привязанный к серверу, включается при входе
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            var entry = client.getCurrentServerEntry();
            if (entry == null) return;
            String bound = ConfigManager.serverProfile(entry.address);
            if (bound != null && dev.nodevin.afk.profile.ProfileManager.list().contains(bound)) {
                dev.nodevin.afk.profile.ProfileManager.switchTo(bound);
                dev.nodevin.afk.util.Stats.log("Профиль «" + bound + "» для сервера " + entry.address);
            }
        });
        LOG.info("Nodevin AFK {} загружен", VERSION);
    }
}
