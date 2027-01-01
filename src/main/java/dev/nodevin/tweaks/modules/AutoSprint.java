package dev.nodevin.tweaks.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class AutoSprint extends Module {
    public AutoSprint() {
        super("autosprint", "Auto Sprint", "Удерживает спринт при ходьбе", new ItemStack(Items.LEATHER_BOOTS));
    }

    @Override
    protected void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options != null) mc.options.keySprint.setDown(false);
    }

    @Override
    public void tick(Minecraft mc) {
        if (mc.player == null || !ModuleManager.screenOk(mc)) return;
        mc.options.keySprint.setDown(true);
    }
}
