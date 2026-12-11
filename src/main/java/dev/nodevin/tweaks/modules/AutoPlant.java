package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.config.ConfigManager;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Сажает семена на свободные грядки (и адский нарост на песок душ) в пределах досягаемости. */
public final class AutoPlant extends Module {
    private int cooldown;

    public AutoPlant() {
        super("autoplant", "Auto Plant", "Сажает семена на грядки рядом", new ItemStack(Items.WHEAT_SEEDS));
    }

    private static boolean seed(ItemStack s) {
        return s.isOf(Items.WHEAT_SEEDS) || s.isOf(Items.CARROT) || s.isOf(Items.POTATO) || s.isOf(Items.BEETROOT_SEEDS)
                || s.isOf(Items.MELON_SEEDS) || s.isOf(Items.PUMPKIN_SEEDS) || s.isOf(Items.TORCHFLOWER_SEEDS)
                || s.isOf(Items.PITCHER_POD);
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (!FarmUtil.ready(mc)) return;
        ClientPlayerEntity p = mc.player;
        int r = ConfigManager.get().tweaks.farmRadius;
        double reach = p.getBlockInteractionRange();
        for (BlockPos pos : BlockPos.iterateOutwards(p.getBlockPos(), r, 2, r)) {
            BlockState st = mc.world.getBlockState(pos);
            boolean farm = st.isOf(Blocks.FARMLAND), soul = st.isOf(Blocks.SOUL_SAND);
            if ((!farm && !soul) || !mc.world.getBlockState(pos.up()).isAir()) continue;
            Vec3d top = new Vec3d(pos.getX() + 0.5, pos.getY() + (farm ? 0.94 : 1.0), pos.getZ() + 0.5);
            if (p.getEyePos().squaredDistanceTo(top) > reach * reach) continue;

            Hand hand = Hand.MAIN_HAND;
            int prev = p.getInventory().getSelectedSlot();
            ItemStack off = p.getOffHandStack();
            if (soul ? off.isOf(Items.NETHER_WART) : seed(off)) hand = Hand.OFF_HAND;
            else {
                int slot = FarmUtil.hotbar(p, s -> soul ? s.isOf(Items.NETHER_WART) : seed(s));
                if (slot < 0) continue;
                p.getInventory().setSelectedSlot(slot);
            }
            if (mc.interactionManager.interactBlock(p, hand, new BlockHitResult(top, Direction.UP, pos.toImmutable(), false)).isAccepted())
                p.swingHand(hand);
            p.getInventory().setSelectedSlot(prev);
            cooldown = ConfigManager.get().tweaks.farmDelayTicks;
            return;
        }
    }
}
