package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.util.Stats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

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
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null || !ModuleManager.screenOk(mc)) return;
        if (UseCoordinator.isBusy()) return;
        if (!p.getMainHandStack().isOf(Items.FISHING_ROD)) return;

        FishingBobberEntity hook = p.fishHook;
        long now = System.currentTimeMillis();
        if (hook == null) {
            if (wasHooked) {
                wasHooked = false;
            }
            if (now >= nextCast) {
                mc.interactionManager.interactItem(p, Hand.MAIN_HAND); // заброс
                p.swingHand(Hand.MAIN_HAND);
                ticksSinceCast = 0;
                nextCast = now + 5000; // страховка, если заброс не удался
            }
            return;
        }
        wasHooked = true;
        ticksSinceCast++;
        boolean bite = ticksSinceCast > 30 && hook.isTouchingWater() && hook.getVelocity().y < -0.05;
        boolean stuck = ticksSinceCast > 20 * 60; // долго без клёва — перебросить
        if (bite || stuck) {
            mc.interactionManager.interactItem(p, Hand.MAIN_HAND); // подсечка
            p.swingHand(Hand.MAIN_HAND);
            nextCast = now + ConfigManager.get().fish.castDelayMs;
            if (bite) {
                Stats.fish++;
                Stats.logThrottled("fish", I18n.t("Клёв — подсечка"), 500);
            }
        }
    }
}
