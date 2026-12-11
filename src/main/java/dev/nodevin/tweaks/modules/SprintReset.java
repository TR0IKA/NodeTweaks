package dev.nodevin.tweaks.modules;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Сбрасывает спринт сразу после удара, чтобы следующий удар снова отбрасывал. */
public final class SprintReset extends Module {
    private static boolean attacked;

    public SprintReset() {
        super("sprintreset", "Sprint Reset", "Сбрасывает спринт после удара", new ItemStack(Items.SUGAR));
    }

    public static void onAttack() {
        attacked = true;
    }

    @Override
    protected void onEnable() {
        attacked = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (attacked && mc.player != null && mc.player.isSprinting()) mc.player.setSprinting(false);
        attacked = false;
    }
}
