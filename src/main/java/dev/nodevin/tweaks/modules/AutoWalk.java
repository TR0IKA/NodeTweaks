package dev.nodevin.tweaks.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class AutoWalk extends Module {
    private boolean holding;

    public AutoWalk() {
        super("autowalk", "Auto Walk", "Идёт вперёд сам", new ItemStack(Items.IRON_BOOTS));
    }

    @Override
    protected void onDisable() {
        release(Minecraft.getInstance());
    }

    private void release(Minecraft mc) {
        if (holding && mc.options != null) mc.options.keyUp.setDown(false);
        holding = false;
    }

    @Override
    public void tick(Minecraft mc) {
        if (!FarmUtil.ready(mc)) {
            release(mc);
            return;
        }
        mc.options.keyUp.setDown(true);
        holding = true;
    }
}
