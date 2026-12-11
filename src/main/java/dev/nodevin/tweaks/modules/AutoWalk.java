package dev.nodevin.tweaks.modules;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public final class AutoWalk extends Module {
    private boolean holding;

    public AutoWalk() {
        super("autowalk", "Auto Walk", "Идёт вперёд сам", new ItemStack(Items.IRON_BOOTS));
    }

    @Override
    protected void onDisable() {
        release(MinecraftClient.getInstance());
    }

    private void release(MinecraftClient mc) {
        if (holding && mc.options != null) mc.options.forwardKey.setPressed(false);
        holding = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (!FarmUtil.ready(mc)) {
            release(mc);
            return;
        }
        mc.options.forwardKey.setPressed(true);
        holding = true;
    }
}
