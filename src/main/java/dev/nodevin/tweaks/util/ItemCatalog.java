package dev.nodevin.tweaks.util;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.*;

public final class ItemCatalog {
    private static List<Item> foods;
    private static final Map<String, ItemStack> STACKS = new HashMap<>();

    private ItemCatalog() {}

    /** Все предметы с компонентом еды (включая добавленные модами). */
    public static List<Item> foods() {
        if (foods == null) {
            List<Item> l = new ArrayList<>();
            for (Item i : Registries.ITEM) {
                if (i.getDefaultStack().contains(DataComponentTypes.FOOD) && !isBucket(id(i))) l.add(i);
            }
            l.sort(Comparator.comparing(i -> i.getName().getString()));
            foods = l;
        }
        return foods;
    }

    private static List<Item> blocks;

    public static List<Item> blocks() {
        if (blocks == null) {
            List<Item> l = new ArrayList<>();
            for (Item i : Registries.ITEM) if (i instanceof net.minecraft.item.BlockItem) l.add(i);
            blocks = l;
        }
        return blocks;
    }

    private static List<Item> all;

    /** Все предметы (для выбора иконок), по алфавиту. */
    public static List<Item> all() {
        if (all == null) {
            List<Item> l = new ArrayList<>();
            for (Item i : Registries.ITEM) {
                if (i != net.minecraft.item.Items.AIR) l.add(i);
            }
            l.sort(Comparator.comparing(i -> i.getName().getString()));
            all = l;
        }
        return all;
    }

    /** Вёдра (с рыбой и т. п.) не считаются едой. */
    public static boolean isBucket(String id) {
        return id.contains("bucket");
    }

    public static String id(Item i) {
        return Registries.ITEM.getId(i).toString();
    }

    public static Item byId(String id) {
        Identifier ident = Identifier.tryParse(id);
        if (ident == null || !Registries.ITEM.containsId(ident)) return null;
        return Registries.ITEM.get(ident);
    }

    public static ItemStack stack(String id) {
        return STACKS.computeIfAbsent(id, k -> {
            Item i = byId(k);
            return i == null ? ItemStack.EMPTY : i.getDefaultStack();
        });
    }

    public static String name(String id) {
        Item i = byId(id);
        return i == null ? id : i.getName().getString();
    }
}
