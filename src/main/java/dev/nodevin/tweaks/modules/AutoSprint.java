package dev.nodevin.tweaks.modules;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public final class AutoSprint extends Module {
    public AutoSprint() {
        super("autosprint", "Auto Sprint", "Удерживает спринт при ходьбе", new ItemStack(Items.LEATHER_BOOTS));
    }

    @Override
    protected void onDisable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options != null) mc.options.sprintKey.setPressed(false);
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (mc.player == null || !ModuleManager.screenOk(mc)) return;
        mc.options.sprintKey.setPressed(true);
    }
}
