package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.combat.TargetFilter;
import dev.nodevin.tweaks.config.ConfigManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

import java.util.Locale;

/** В падении бьёт цель под прицелом булавой из хотбара (удар сверху) и возвращает слот. */
public final class AutoMace extends Module {
    private int cooldown, restoreIn, prevSlot = -1;
    private double peak;

    public AutoMace() {
        super("automace", "Auto Mace", "Удар булавой в падении", new ItemStack(Items.MACE));
    }

    @Override
    protected void onDisable() {
        restore(MinecraftClient.getInstance().player);
    }

    private void restore(ClientPlayerEntity p) {
        if (p != null && prevSlot >= 0) p.getInventory().setSelectedSlot(prevSlot);
        prevSlot = -1;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null) return;
        if (prevSlot >= 0 && --restoreIn <= 0) restore(p);
        // высота падения считается сама: от самой высокой точки с последнего касания земли
        if (p.isOnGround() || p.isTouchingWater() || p.isClimbing() || p.isGliding() || p.hasVehicle()) peak = p.getY();
        else peak = Math.max(peak, p.getY());
        double fall = peak - p.getY();
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        var cfg = ConfigManager.get();
        if (p.isOnGround() || fall < cfg.tweaks.maceMinFall || !ModuleManager.screenOk(mc)
                || UseCoordinator.isBusy() || ShieldBreaker.busy() || p.isUsingItem()) return;
        if (!(mc.targetedEntity instanceof LivingEntity t) || !t.isAlive()) return;
        if (t instanceof PlayerEntity pl) {
            if (cfg.attack.friends.contains(pl.getName().getString().toLowerCase(Locale.ROOT))) return;
            if (ShieldBreaker.shielding(pl)) return; // щит гасит удар: ждём, пока его собьют
        } else if (!TargetFilter.allowed(t, cfg.attack)) return;
        if (cfg.tweaks.maceOnAttack && !mc.options.attackKey.isPressed()) return;

        int mace = FarmUtil.hotbar(p, s -> s.isOf(Items.MACE));
        if (mace < 0) return;
        int sel = p.getInventory().getSelectedSlot();
        if (sel != mace) {
            prevSlot = sel;
            restoreIn = 3;
            p.getInventory().setSelectedSlot(mace);
        }
        mc.interactionManager.attackEntity(p, t);
        p.swingHand(Hand.MAIN_HAND);
        cooldown = 15;
        peak = p.getY();
    }
}
