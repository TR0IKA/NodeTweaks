package dev.nodevin.tweaks.modules;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Только отображение: прочность брони и предмета в руке, рисуется в util/Hud. */
public final class ArmorHud extends Module {
    public ArmorHud() {
        super("armorhud", "Armor HUD", "Прочность брони на экране", new ItemStack(Items.IRON_CHESTPLATE));
    }

    @Override
    public void tick(MinecraftClient mc) {}
}
