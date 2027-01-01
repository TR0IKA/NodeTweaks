package dev.nodevin.tweaks.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Ранжирование снаряжения по материалу (по id предмета). */
public final class Gear {
    private Gear() {}

    public static String path(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
    }

    public static int tier(String path) {
        if (path.startsWith("netherite_")) return 7;
        if (path.startsWith("diamond_")) return 6;
        if (path.startsWith("iron_")) return 5;
        if (path.startsWith("copper_")) return 4;
        if (path.startsWith("chainmail_")) return 4;
        if (path.startsWith("stone_")) return 3;
        if (path.startsWith("golden_") || path.startsWith("turtle_")) return 3;
        if (path.startsWith("wooden_") || path.startsWith("leather_")) return 2;
        return 1;
    }

    public static boolean isWeapon(ItemStack s) {
        if (s.isEmpty()) return false;
        String p = path(s);
        return p.endsWith("_sword") || p.endsWith("_axe") || p.equals("mace") || p.equals("trident");
    }

    public static boolean isMeleeOrTool(ItemStack s) {
        if (s.isEmpty()) return true;
        String p = path(s);
        return isWeapon(s) || p.endsWith("_pickaxe") || p.endsWith("_shovel") || p.endsWith("_hoe");
    }

    /** 0..3 = голова, грудь, ноги, ступни; -1 если не броня. */
    public static int armorSlot(ItemStack s) {
        if (s.isEmpty()) return -1;
        String p = path(s);
        if (p.endsWith("_helmet")) return 0;
        if (p.endsWith("_chestplate")) return 1;
        if (p.endsWith("_leggings")) return 2;
        if (p.endsWith("_boots")) return 3;
        return -1;
    }
}
