package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.config.ConfigManager;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.NetherWartBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Ломает только созревшие посевы в пределах досягаемости. */
public final class AutoHarvest extends Module {
    private int cooldown;

    public AutoHarvest() {
        super("autoharvest", "Auto Harvest", "Собирает созревший урожай рядом", new ItemStack(Items.WHEAT));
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
            boolean ripe = (st.getBlock() instanceof CropBlock crop && crop.isMature(st))
                    || (st.getBlock() instanceof NetherWartBlock && st.get(NetherWartBlock.AGE) >= 3);
            if (!ripe || p.getEyePos().squaredDistanceTo(pos.toCenterPos()) > reach * reach) continue;
            mc.interactionManager.attackBlock(pos.toImmutable(), Direction.UP);
            p.swingHand(Hand.MAIN_HAND);
            cooldown = ConfigManager.get().tweaks.farmDelayTicks;
            return;
        }
    }
}
