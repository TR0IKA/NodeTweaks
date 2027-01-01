package dev.nodevin.tweaks.combat;

import dev.nodevin.tweaks.util.Icons;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Классификация сущностей по категориям. Список строится из реестра, поэтому включает модовых существ. */
public final class EntityCatalog {
    private static final Set<String> NEUTRAL = Set.of("enderman", "bee", "wolf", "iron_golem", "zombified_piglin",
            "piglin", "spider", "cave_spider", "llama", "trader_llama", "polar_bear", "panda", "dolphin", "goat",
            "pufferfish");
    private static final Set<String> PEACEFUL_MISC = Set.of("villager", "wandering_trader", "snow_golem", "copper_golem");
    private static final Set<String> HIDDEN = Set.of("player", "item", "experience_orb", "area_effect_cloud", "marker",
            "lightning_bolt", "text_display", "block_display", "item_display", "falling_block", "experience_bottle",
            "ominous_item_spawner", "evoker_fangs");

    private static Map<EntityCategory, List<EntityType<?>>> cache;
    private static final Map<String, ItemStack> ICONS = new HashMap<>();

    private EntityCatalog() {}

    public static String id(EntityType<?> t) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(t).toString();
    }

    public static EntityCategory classify(EntityType<?> t) {
        if (t == net.minecraft.world.entity.EntityTypes.PLAYER) return EntityCategory.PLAYERS;
        Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(t);
        boolean vanilla = id.getNamespace().equals("minecraft");
        if (vanilla && NEUTRAL.contains(id.getPath())) return EntityCategory.NEUTRAL;
        MobCategory g = t.getCategory();
        if (g == MobCategory.MONSTER) return EntityCategory.HOSTILE;
        if (g == MobCategory.MISC) {
            if (vanilla && PEACEFUL_MISC.contains(id.getPath())) return EntityCategory.PEACEFUL;
            return EntityCategory.OTHER;
        }
        return EntityCategory.PEACEFUL;
    }

    public static EntityCategory classify(Entity e) {
        if (e instanceof Player) return EntityCategory.PLAYERS;
        EntityCategory c = classify(e.getType());
        if (c == EntityCategory.PEACEFUL && e instanceof Enemy) return EntityCategory.HOSTILE;
        if (c == EntityCategory.OTHER && e instanceof net.minecraft.world.entity.LivingEntity
                && !(e instanceof ArmorStand)) {
            return e instanceof Enemy ? EntityCategory.HOSTILE : EntityCategory.PEACEFUL;
        }
        return c;
    }

    public static List<EntityType<?>> list(EntityCategory cat) {
        if (cache == null) build();
        return cache.getOrDefault(cat, List.of());
    }

    /** Все типы, доступные для белого/чёрного списка (включая игрока). */
    public static List<EntityType<?>> all() {
        if (cache == null) build();
        List<EntityType<?>> l = new ArrayList<>();
        for (EntityCategory c : EntityCategory.values()) l.addAll(cache.getOrDefault(c, List.of()));
        l.sort(Comparator.comparing(t -> t.getDescription().getString()));
        return l;
    }

    private static void build() {
        Map<EntityCategory, List<EntityType<?>>> m = new EnumMap<>(EntityCategory.class);
        for (EntityCategory c : EntityCategory.values()) m.put(c, new ArrayList<>());
        for (EntityType<?> t : BuiltInRegistries.ENTITY_TYPE) {
            Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(t);
            if (t != net.minecraft.world.entity.EntityTypes.PLAYER && id.getNamespace().equals("minecraft") && HIDDEN.contains(id.getPath())) continue;
            if (t != net.minecraft.world.entity.EntityTypes.PLAYER && !t.canSummon()) continue;
            m.get(classify(t)).add(t);
        }
        for (List<EntityType<?>> l : m.values()) l.sort(Comparator.comparing(t -> t.getDescription().getString()));
        cache = m;
    }

    /** Иконка сущности — яйцо призыва, если оно есть. */
    public static ItemStack icon(String typeId) {
        ItemStack cached = ICONS.get(typeId);
        if (cached != null) return cached;
        Identifier id = Identifier.tryParse(typeId);
        if (id == null) return ItemStack.EMPTY;
        Identifier egg = Identifier.fromNamespaceAndPath(id.getNamespace(), id.getPath() + "_spawn_egg");
        if (!BuiltInRegistries.ITEM.containsKey(egg)) return ItemStack.EMPTY;
        ItemStack made = dev.nodevin.tweaks.util.Icons.of(BuiltInRegistries.ITEM.getValue(egg));
        if (!made.isEmpty()) ICONS.put(typeId, made);
        return made;
    }

    public static String name(String typeId) {
        Identifier id = Identifier.tryParse(typeId);
        if (id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id)) return BuiltInRegistries.ENTITY_TYPE.getValue(id).getDescription().getString();
        return typeId;
    }
}
