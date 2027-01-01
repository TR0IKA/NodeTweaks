package dev.nodevin.tweaks.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Стрижёт овцу, на которую вы смотрите, если ножницы у вас в руке. */
public final class AutoShear extends Module {
    private int cooldown;

    public AutoShear() {
        super("autoshear", "Auto Shear", "Стрижёт овцу, на которую смотрите", Items.SHEARS);
    }

    @Override
    public void tick(Minecraft mc) {
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (!FarmUtil.ready(mc)) return;
        LocalPlayer p = mc.player;
        if (!(mc.crosshairPickEntity instanceof Sheep sheep) || !sheep.isAlive() || !sheep.readyForShearing()) return;
        InteractionHand hand = p.getMainHandItem().is(Items.SHEARS) ? InteractionHand.MAIN_HAND
                : p.getOffhandItem().is(Items.SHEARS) ? InteractionHand.OFF_HAND : null;
        if (hand == null) return;
        mc.gameMode.interact(p, sheep, new net.minecraft.world.phys.EntityHitResult(sheep, sheep.getBoundingBox().getCenter()), hand);
        p.swing(hand);
        cooldown = 10;
    }
}
