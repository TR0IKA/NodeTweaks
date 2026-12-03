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
        ModuleManager.init();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            try {
                KeybindManager.tick(client);
                ModuleManager.tick(client);
                ConfigManager.tickSave();
            } catch (Throwable t) {
                LOG.error("Ошибка в тике Nodevin AFK", t);
            }
        });
        LOG.info("Nodevin AFK {} загружен", VERSION);
    }
}
