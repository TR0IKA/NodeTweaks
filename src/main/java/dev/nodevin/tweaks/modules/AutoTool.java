package dev.nodevin.tweaks.modules;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

/** Пока вы ломаете блок, берёт самый быстрый инструмент из хотбара, потом возвращает слот. */
public final class AutoTool extends Module {
    private int prevSlot = -1;

    public AutoTool() {
        super("autotool", "Auto Tool", "Берёт лучший инструмент для блока", new ItemStack(Items.IRON_SHOVEL));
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
        if (p == null) return;
        if (!FarmUtil.ready(mc) || p.isCreative() || !mc.options.attackKey.isPressed()) {
            restore(p);
            return;
        }
        if (!(mc.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockState st = mc.world.getBlockState(hit.getBlockPos());
        int sel = p.getInventory().getSelectedSlot(), best = sel;
        float speed = p.getInventory().getStack(sel).getMiningSpeedMultiplier(st);
        for (int i = 0; i < 9; i++) {
            float s = p.getInventory().getStack(i).getMiningSpeedMultiplier(st);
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
