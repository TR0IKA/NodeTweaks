package dev.nodevin.tweaks.modules;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

/** Стрижёт овец в пределах досягаемости ножницами из руки или хотбара. */
public final class AutoShear extends Module {
    private int cooldown;

    public AutoShear() {
        super("autoshear", "Auto Shear", "Стрижёт овец рядом", new ItemStack(Items.SHEARS));
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (!FarmUtil.ready(mc)) return;
        ClientPlayerEntity p = mc.player;
        double reach = p.getEntityInteractionRange();
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof SheepEntity sheep) || !sheep.isAlive() || !sheep.isShearable()
                    || p.squaredDistanceTo(e) > reach * reach) continue;
            Hand hand = Hand.MAIN_HAND;
            int prev = p.getInventory().getSelectedSlot();
            if (p.getOffHandStack().isOf(Items.SHEARS)) hand = Hand.OFF_HAND;
            else {
                int slot = FarmUtil.hotbar(p, s -> s.isOf(Items.SHEARS));
                if (slot < 0) return;
                p.getInventory().setSelectedSlot(slot);
            }
            mc.interactionManager.interactEntity(p, sheep, hand);
            p.swingHand(hand);
            p.getInventory().setSelectedSlot(prev);
            cooldown = 10;
            return;
        }
    }
}
