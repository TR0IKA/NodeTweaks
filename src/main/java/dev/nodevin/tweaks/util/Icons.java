package dev.nodevin.tweaks.util;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Значки предметов. В 26.x стопку можно создать только после загрузки компонентов (в мире). */
public final class Icons {
    private Icons() {}

    public static boolean ready() {
        return Items.APPLE.builtInRegistryHolder().areComponentsBound();
    }

    public static ItemStack of(Item item) {
        if (item == null || !item.builtInRegistryHolder().areComponentsBound()) return ItemStack.EMPTY;
        return new ItemStack(item);
    }

    public static String name(Item item) {
        return Component.translatable(item.getDescriptionId()).getString();
    }
}
