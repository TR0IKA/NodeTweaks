package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.config.ConfigManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Ломает созревший посев, на который вы смотрите. Недозревшие и другие блоки не трогает. */
public final class AutoHarvest extends Module {
    private int cooldown;

    public AutoHarvest() {
        super("autoharvest", "Auto Harvest", "Собирает созревший урожай, на который смотрите", new ItemStack(Items.WHEAT));
    }

    @Override
    public void tick(Minecraft mc) {
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (!FarmUtil.ready(mc) || mc.options.keyAttack.isDown()) return;
        LocalPlayer p = mc.player;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        BlockState st = mc.level.getBlockState(pos);
        boolean ripe = (st.getBlock() instanceof CropBlock crop && crop.isMaxAge(st))
                || (st.getBlock() instanceof NetherWartBlock && st.getValue(NetherWartBlock.AGE) >= 3);
        if (!ripe) return;
        mc.gameMode.startDestroyBlock(pos, Direction.UP);
        p.swing(InteractionHand.MAIN_HAND);
        cooldown = ConfigManager.get().tweaks.farmDelayTicks;
    }
}
