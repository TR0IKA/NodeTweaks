package dev.nodevin.tweaks.modules;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

/** Стрижёт овцу, на которую вы смотрите, если ножницы у вас в руке. */
public final class AutoShear extends Module {
    private int cooldown;

    public AutoShear() {
        super("autoshear", "Auto Shear", "Стрижёт овцу, на которую смотрите", new ItemStack(Items.SHEARS));
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (!FarmUtil.ready(mc)) return;
        ClientPlayerEntity p = mc.player;
        if (!(mc.targetedEntity instanceof SheepEntity sheep) || !sheep.isAlive() || !sheep.isShearable()) return;
        Hand hand = p.getMainHandStack().isOf(Items.SHEARS) ? Hand.MAIN_HAND
                : p.getOffHandStack().isOf(Items.SHEARS) ? Hand.OFF_HAND : null;
        if (hand == null) return;
        mc.interactionManager.interactEntity(p, sheep, hand);
        p.swingHand(hand);
        cooldown = 10;
    }
}
