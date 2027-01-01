package dev.nodevin.tweaks.util;

import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ItemCatalog {
    private static List<Item> foods;
    private static final Map<String, ItemStack> STACKS = new HashMap<>();

    private ItemCatalog() {}

    /** Все предметы с компонентом еды (включая добавленные модами). */
    public static List<Item> foods() {
        if (foods == null && !Icons.ready()) return new ArrayList<>();
        if (foods == null) {
            List<Item> l = new ArrayList<>();
            for (Item i : BuiltInRegistries.ITEM) {
                if (Icons.of(i).has(DataComponents.FOOD) && !isBucket(id(i))) l.add(i);
            }
            l.sort(Comparator.comparing(i -> Icons.name(i)));
            foods = l;
        }
        return foods;
    }

    private static List<Item> blocks;

    public static List<Item> blocks() {
        if (blocks == null) {
            List<Item> l = new ArrayList<>();
            for (Item i : BuiltInRegistries.ITEM) if (i instanceof net.minecraft.world.item.BlockItem) l.add(i);
            blocks = l;
        }
        return blocks;
    }

    private static List<Item> all;

    /** Все предметы (для выбора иконок), по алфавиту. */
    public static List<Item> all() {
        if (all == null) {
            List<Item> l = new ArrayList<>();
            for (Item i : BuiltInRegistries.ITEM) {
                if (i != net.minecraft.world.item.Items.AIR) l.add(i);
            }
            l.sort(Comparator.comparing(i -> Icons.name(i)));
            all = l;
        }
        return all;
    }

    /** Вёдра (с рыбой и т. п.) не считаются едой. */
    public static boolean isBucket(String id) {
        return id.contains("bucket");
    }

    public static String id(Item i) {
        return BuiltInRegistries.ITEM.getKey(i).toString();
    }

    public static Item byId(String id) {
        Identifier ident = Identifier.tryParse(id);
        if (ident == null || !BuiltInRegistries.ITEM.containsKey(ident)) return null;
        return BuiltInRegistries.ITEM.getValue(ident);
    }

    public static ItemStack stack(String id) {
        ItemStack cached = STACKS.get(id);
        if (cached != null) return cached;
        ItemStack made = Icons.of(byId(id));
        if (!made.isEmpty()) STACKS.put(id, made);
        return made;
    }

    public static String name(String id) {
        Item i = byId(id);
        return i == null ? id : Icons.name(i);
    }
}
