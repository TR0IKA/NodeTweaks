package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.util.Stats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Автоподсечка: когда поплавок резко уходит вниз (клёв) — вытаскивает удочку и забрасывает снова.
 * Удочка должна быть в основной руке.
 */
public final class AutoFish extends Module {
    private long nextCast;
    private int ticksSinceCast;
    private boolean wasHooked;

    public AutoFish() {
        super("autofish", "Auto Fish", "Сама ловит рыбу удочкой в руке", new ItemStack(Items.FISHING_ROD));
    }

    @Override
    protected void onEnable() {
        nextCast = 0;
        ticksSinceCast = 0;
        wasHooked = false;
    }

    @Override
    public void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.gameMode == null || !ModuleManager.screenOk(mc)) return;
        if (UseCoordinator.isBusy()) return;
        if (!p.getMainHandItem().is(Items.FISHING_ROD)) return;

        FishingHook hook = p.fishing;
        long now = System.currentTimeMillis();
        if (hook == null) {
            if (wasHooked) {
                wasHooked = false;
            }
            if (now >= nextCast) {
                mc.gameMode.useItem(p, InteractionHand.MAIN_HAND); // заброс
                p.swing(InteractionHand.MAIN_HAND);
                ticksSinceCast = 0;
                nextCast = now + 5000; // страховка, если заброс не удался
            }
            return;
        }
        wasHooked = true;
        ticksSinceCast++;
        boolean bite = ticksSinceCast > 30 && hook.isInWater() && hook.getDeltaMovement().y < -0.05;
        boolean stuck = ticksSinceCast > 20 * 60; // долго без клёва — перебросить
        if (bite || stuck) {
            mc.gameMode.useItem(p, InteractionHand.MAIN_HAND); // подсечка
            p.swing(InteractionHand.MAIN_HAND);
            nextCast = now + ConfigManager.get().fish.castDelayMs;
            if (bite) {
                Stats.fish++;
                Stats.logThrottled("fish", I18n.t("Клёв — подсечка"), 500);
            }
        }
    }
}
