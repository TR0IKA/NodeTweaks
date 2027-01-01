package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.combat.TargetFilter;
import dev.nodevin.tweaks.config.ConfigManager;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** В падении бьёт цель под прицелом булавой из хотбара (удар сверху) и возвращает слот. */
public final class AutoMace extends Module {
    private int cooldown, restoreIn, prevSlot = -1;
    private double peak;

    public AutoMace() {
        super("automace", "Auto Mace", "Удар булавой в падении", new ItemStack(Items.MACE));
    }

    @Override
    protected void onDisable() {
        restore(Minecraft.getInstance().player);
    }

    private void restore(LocalPlayer p) {
        if (p != null && prevSlot >= 0) p.getInventory().setSelectedSlot(prevSlot);
        prevSlot = -1;
    }

    @Override
    public void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.gameMode == null) return;
        if (prevSlot >= 0 && --restoreIn <= 0) restore(p);
        // высота падения считается сама: от самой высокой точки с последнего касания земли
        if (p.onGround() || p.isInWater() || p.onClimbable() || p.isFallFlying() || p.isPassenger()) peak = p.getY();
        else peak = Math.max(peak, p.getY());
        double fall = peak - p.getY();
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        var cfg = ConfigManager.get();
        if (p.onGround() || fall < cfg.tweaks.maceMinFall || !ModuleManager.screenOk(mc)
                || UseCoordinator.isBusy() || ShieldBreaker.busy() || p.isUsingItem()) return;
        if (!(mc.crosshairPickEntity instanceof LivingEntity t) || !t.isAlive()) return;
        if (t instanceof Player pl) {
            if (cfg.attack.friends.contains(pl.getName().getString().toLowerCase(Locale.ROOT))) return;
            if (ShieldBreaker.shielding(pl)) return; // щит гасит удар: ждём, пока его собьют
        } else if (!TargetFilter.allowed(t, cfg.attack)) return;
        if (cfg.tweaks.maceOnAttack && !mc.options.keyAttack.isDown()) return;

        int mace = FarmUtil.hotbar(p, s -> s.is(Items.MACE));
        if (mace < 0) return;
        int sel = p.getInventory().getSelectedSlot();
        if (sel != mace) {
            prevSlot = sel;
            restoreIn = 3;
            p.getInventory().setSelectedSlot(mace);
        }
        mc.gameMode.attack(p, t);
        p.swing(InteractionHand.MAIN_HAND);
        cooldown = 15;
        peak = p.getY();
    }
}
