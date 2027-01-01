package dev.nodevin.tweaks.test;

import dev.nodevin.tweaks.gui.AfkWindowScreen;
import dev.nodevin.tweaks.gui.MainScreen;
import dev.nodevin.tweaks.gui.StudioScreen;
import dev.nodevin.tweaks.modules.Module;
import dev.nodevin.tweaks.modules.ModuleManager;
import java.lang.reflect.Field;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Проверка запуска: меню до входа в мир, затем все модули и все страницы в мире. */
public class SmokeTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        context.setScreen(() -> new MainScreen(null));
        context.waitTicks(10);
        context.takeScreenshot("title_menu");
        context.setScreen(() -> null);

        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            context.waitTicks(100);
            context.runOnClient(mc -> {
                for (Module m : ModuleManager.all()) if (!m.id.equals("safety")) m.setEnabled(true, false);
            });
            context.waitTicks(200);
            context.takeScreenshot("hud");

            context.setScreen(() -> new MainScreen(null));
            context.waitTicks(5);
            Object[] pages = pages();
            for (Object page : pages) {
                for (int tab = 0; tab < 5; tab++) {
                    int t = tab;
                    context.runOnClient(mc -> {
                        Object screen = mc.gui.screen();
                        set(screen, "page", page);
                        set(screen, "tab", t);
                        set(screen, "attackTab", t % 3);
                    });
                    context.waitTicks(3);
                    if (tab == 0) context.takeScreenshot("page_" + ((Enum<?>) page).name());
                }
            }
            context.setScreen(() -> new StudioScreen(null));
            context.waitTicks(10);
            context.takeScreenshot("studio");
            context.setScreen(() -> new AfkWindowScreen(null));
            context.waitTicks(10);
            context.takeScreenshot("window");
            context.setScreen(() -> null);
            context.runOnClient(mc -> {
                for (Module m : ModuleManager.all()) m.setEnabled(false, false);
            });
            context.waitTicks(10);
        }
    }

    private static Field field(String name) {
        try {
            Field f = MainScreen.class.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static Object[] pages() {
        return field("page").getType().getEnumConstants();
    }

    private static void set(Object target, String name, Object value) {
        try {
            field(name).set(target, value);
        } catch (IllegalAccessException e) {
            throw new AssertionError(e);
        }
    }
}
