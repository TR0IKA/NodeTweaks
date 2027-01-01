package dev.nodevin.tweaks.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Пока вы ломаете блок, берёт самый быстрый инструмент из хотбара, потом возвращает слот. */
public final class AutoTool extends Module {
    private int prevSlot = -1;

    public AutoTool() {
        super("autotool", "Auto Tool", "Берёт лучший инструмент для блока", new ItemStack(Items.IRON_SHOVEL));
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
        if (p == null) return;
        if (!FarmUtil.ready(mc) || p.isCreative() || !mc.options.keyAttack.isDown()) {
            restore(p);
            return;
        }
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockState st = mc.level.getBlockState(hit.getBlockPos());
        int sel = p.getInventory().getSelectedSlot(), best = sel;
        float speed = p.getInventory().getItem(sel).getDestroySpeed(st);
        for (int i = 0; i < 9; i++) {
            float s = p.getInventory().getItem(i).getDestroySpeed(st);
            if (s > speed) {
                speed = s;
                best = i;
            }
        }
        if (best != sel) {
            if (prevSlot < 0) prevSlot = sel;
            p.getInventory().setSelectedSlot(best);
        }
    }
}
