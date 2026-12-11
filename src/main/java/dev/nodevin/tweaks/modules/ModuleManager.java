package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.combat.RotationController;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;

public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();
    private static boolean wasInWorld;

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
        MODULES.add(new SprintReset());
        MODULES.add(new TargetHud());
        MODULES.add(new AutoPlant());
        MODULES.add(new AutoHarvest());
        MODULES.add(new AutoShear());
        MODULES.add(new AutoTool());
        MODULES.add(new AutoRefill());
        MODULES.add(new AutoRespawn());
        MODULES.add(new NightVision());
        MODULES.add(new InfoHud());
        MODULES.add(new AutoWalk());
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
        boolean inWorld = mc.player != null && mc.world != null;
        if (!inWorld) {
            if (wasInWorld) stopAll();
            wasInWorld = false;
            return;
        }
        wasInWorld = true;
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

    public static void stopAllExcept(Module keep) {
        for (Module m : MODULES) if (m != keep) m.setEnabled(false, false);
        UseCoordinator.abort(MinecraftClient.getInstance());
    }

    public static void stopAll() {
        for (Module m : MODULES) m.setEnabled(false, false);
        UseCoordinator.abort(MinecraftClient.getInstance());
    }
}
