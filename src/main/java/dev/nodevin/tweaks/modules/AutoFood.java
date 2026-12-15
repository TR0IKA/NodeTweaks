package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.FoodCfg;
import dev.nodevin.tweaks.util.ItemCatalog;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public final class AutoFood extends Module {
    private long nextCheck;

    public AutoFood() {
        super("autofood", "Auto Food", "Ест выбранную еду при низком голоде", new ItemStack(Items.COOKED_BEEF));
    }

    @Override
    protected void onEnable() {
        nextCheck = 0;
    }

    @Override
    protected void onDisable() {
        // если этот модуль запустил еду — она доедется сама; задачу прерываем только при потере игрока
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || UseCoordinator.isBusy() || UseCoordinator.onCooldown()) return;
        long now = System.currentTimeMillis();
        if (now < nextCheck) return;
        FoodCfg c = ConfigManager.get().food;
        nextCheck = now + c.checkIntervalMs;

        if (c.item.isEmpty() || ItemCatalog.isBucket(c.item)) return;
        Item item = ItemCatalog.byId(c.item);
        if (item == null) return;

        // «единица» = одна куриная ножка (2 очка голода)
        int units = (p.getHungerManager().getFoodLevel() + 1) / 2;
        if (units > c.thresholdUnits) return;

        // Только выбранный предмет. Если его нет — ничего не делаем и никакую другую еду не берём.
        if (UseCoordinator.start(mc, s -> s.isOf(item))) {
            dev.nodevin.tweaks.util.Stats.eaten++;
            dev.nodevin.tweaks.util.Stats.logThrottled("eat", I18n.t("Автоеда: ") + ItemCatalog.name(c.item), 1000);
        }
    }
}
