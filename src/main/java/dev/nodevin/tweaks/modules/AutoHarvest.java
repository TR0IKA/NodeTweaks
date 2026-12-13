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
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Ломает созревший посев, на который вы смотрите. Недозревшие и другие блоки не трогает. */
public final class AutoHarvest extends Module {
    private int cooldown;

    public AutoHarvest() {
        super("autoharvest", "Auto Harvest", "Собирает созревший урожай, на который смотрите", new ItemStack(Items.WHEAT));
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (!FarmUtil.ready(mc) || mc.options.attackKey.isPressed()) return;
        ClientPlayerEntity p = mc.player;
        if (!(mc.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        BlockState st = mc.world.getBlockState(pos);
        boolean ripe = (st.getBlock() instanceof CropBlock crop && crop.isMature(st))
                || (st.getBlock() instanceof NetherWartBlock && st.get(NetherWartBlock.AGE) >= 3);
        if (!ripe) return;
        mc.interactionManager.attackBlock(pos, Direction.UP);
        p.swingHand(Hand.MAIN_HAND);
        cooldown = ConfigManager.get().tweaks.farmDelayTicks;
    }
}
