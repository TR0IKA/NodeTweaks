package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.combat.RotationController;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;

public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();
    private static boolean wasInWorld, restored;
    private static int restoreIn;
    private static String lastSaved = "";

    private ModuleManager() {}

    public static void init() {
        MODULES.clear();
        // Порядок = порядок тиков: восстановление и еда получают приоритет над атакой.
        MODULES.add(new Safety());
        MODULES.add(new AutoTotem());
        MODULES.add(new AutoRecovery());
        MODULES.add(new AutoFood());
        MODULES.add(new AutoShield());
        MODULES.add(new AutoArmor());
        MODULES.add(new AutoAttack());
        MODULES.add(new AutoChat());
        MODULES.add(new AutoReply());
        MODULES.add(new AntiAfkStudio());
        MODULES.add(new AntiIdle());
        MODULES.add(new AutoJump());
        MODULES.add(new AutoTurn());
        MODULES.add(new AutoSprint());
        MODULES.add(new AutoMine());
        MODULES.add(new AutoClick());
        MODULES.add(new AutoFish());
        MODULES.add(new AimAssist());
        MODULES.add(new ShieldBreaker());
        MODULES.add(new AutoMace());
        MODULES.add(new ArmorHud());
        MODULES.add(new SprintReset());
        MODULES.add(new TargetHud());
        MODULES.add(new AutoPlant());
        MODULES.add(new AutoHarvest());
        MODULES.add(new AutoShear());
        MODULES.add(new AutoVault());
        MODULES.add(new AutoTool());
        MODULES.add(new AutoRefill());
        MODULES.add(new AutoRespawn());
        MODULES.add(new NightVision());
        MODULES.add(new InfoHud());
        MODULES.add(new AutoWalk());
        MODULES.add(new GhostBlocks());
    }

    public static List<Module> all() {
        return MODULES;
    }

    public static Module get(String id) {
        for (Module m : MODULES) if (m.id.equals(id)) return m;
        return null;
    }

    public static int activeCount() {
        int n = 0;
        for (Module m : MODULES) if (m.isEnabled()) n++;
        return n;
    }

    /** Модули работают без экрана и при открытых окнах самого мода (меню, Студия, окно Anti-AFK). */
    public static boolean screenOk(MinecraftClient mc) {
        net.minecraft.client.gui.screen.Screen sc = mc.currentScreen;
        return sc == null || sc instanceof dev.nodevin.tweaks.gui.UiScreen || sc instanceof dev.nodevin.tweaks.gui.MainScreen;
    }

    public static void tick(MinecraftClient mc) {
        GhostBlocks.checkWorld(mc);
        boolean inWorld = mc.player != null && mc.world != null;
        if (!inWorld) {
            if (wasInWorld) stopAll();
            wasInWorld = false;
            restored = false;
            return;
        }
        if (!wasInWorld) {
            wasInWorld = true;
            restored = false;
            restoreIn = 40; // даём миру загрузиться
        }
        ActionBinds.tick(mc);
        if (!restored) {
            if (--restoreIn <= 0) {
                restoreSaved();
                restored = true;
            }
        } else saveIfChanged();
        UseCoordinator.tick(mc);
        for (Module m : MODULES) {
            if (m.isEnabled()) {
                try {
                    m.tick(mc);
                } catch (Throwable t) {
                    dev.nodevin.tweaks.NodeTweaks.LOG.error("Ошибка тика модуля {}", m.id, t);
                }
            }
        }
        RotationController.tick(mc);
    }

    private static java.nio.file.Path file() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("nodetweaks").resolve("active-modules.txt");
    }

    private static String current() {
        StringBuilder sb = new StringBuilder();
        for (Module m : MODULES) if (m.isEnabled() && !GhostBlocks.ID.equals(m.id)) sb.append(m.id).append('\n');
        return sb.toString();
    }

    private static void restoreSaved() {
        lastSaved = "";
        try {
            if (dev.nodevin.tweaks.config.ConfigManager.get().tweaks.rememberModules && java.nio.file.Files.exists(file())) {
                for (String id : java.nio.file.Files.readAllLines(file())) {
                    Module m = get(id.trim());
                    if (m != null && !GhostBlocks.ID.equals(m.id)) m.setEnabled(true, false);
                }
            }
        } catch (Throwable t) {
            dev.nodevin.tweaks.NodeTweaks.LOG.error("Не удалось прочитать список включённых модулей", t);
        }
        lastSaved = current();
    }

    private static void saveIfChanged() {
        String now = current();
        if (now.equals(lastSaved)) return;
        lastSaved = now;
        try {
            java.nio.file.Files.createDirectories(file().getParent());
            java.nio.file.Files.writeString(file(), now);
        } catch (Throwable t) {
            dev.nodevin.tweaks.NodeTweaks.LOG.error("Не удалось сохранить список включённых модулей", t);
        }
    }

    public static void stopAllExcept(Module keep) {
        for (Module m : MODULES) if (m != keep) m.setEnabled(false, false);
        UseCoordinator.abort(MinecraftClient.getInstance());
    }

    public static void stopAll() {
        for (Module m : MODULES) m.setEnabled(false, false);
        UseCoordinator.abort(MinecraftClient.getInstance());
    }
}
