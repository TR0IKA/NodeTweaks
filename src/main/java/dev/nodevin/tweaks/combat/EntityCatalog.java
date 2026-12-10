package dev.nodevin.tweaks.combat;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.*;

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
        return Registries.ENTITY_TYPE.getId(t).toString();
    }

    public static EntityCategory classify(EntityType<?> t) {
        if (t == EntityType.PLAYER) return EntityCategory.PLAYERS;
        Identifier id = Registries.ENTITY_TYPE.getId(t);
        boolean vanilla = id.getNamespace().equals("minecraft");
        if (vanilla && NEUTRAL.contains(id.getPath())) return EntityCategory.NEUTRAL;
        SpawnGroup g = t.getSpawnGroup();
        if (g == SpawnGroup.MONSTER) return EntityCategory.HOSTILE;
        if (g == SpawnGroup.MISC) {
            if (vanilla && PEACEFUL_MISC.contains(id.getPath())) return EntityCategory.PEACEFUL;
            return EntityCategory.OTHER;
        }
        return EntityCategory.PEACEFUL;
    }

    public static EntityCategory classify(Entity e) {
        if (e instanceof PlayerEntity) return EntityCategory.PLAYERS;
        EntityCategory c = classify(e.getType());
        if (c == EntityCategory.PEACEFUL && e instanceof Monster) return EntityCategory.HOSTILE;
        if (c == EntityCategory.OTHER && e instanceof net.minecraft.entity.LivingEntity
                && !(e instanceof ArmorStandEntity)) {
            return e instanceof Monster ? EntityCategory.HOSTILE : EntityCategory.PEACEFUL;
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
        l.sort(Comparator.comparing(t -> t.getName().getString()));
        return l;
    }

    private static void build() {
        Map<EntityCategory, List<EntityType<?>>> m = new EnumMap<>(EntityCategory.class);
        for (EntityCategory c : EntityCategory.values()) m.put(c, new ArrayList<>());
        for (EntityType<?> t : Registries.ENTITY_TYPE) {
            Identifier id = Registries.ENTITY_TYPE.getId(t);
            if (t != EntityType.PLAYER && id.getNamespace().equals("minecraft") && HIDDEN.contains(id.getPath())) continue;
            if (t != EntityType.PLAYER && !t.isSummonable()) continue;
            m.get(classify(t)).add(t);
        }
        for (List<EntityType<?>> l : m.values()) l.sort(Comparator.comparing(t -> t.getName().getString()));
        cache = m;
    }

    /** Иконка сущности — яйцо призыва, если оно есть. */
    public static ItemStack icon(String typeId) {
        return ICONS.computeIfAbsent(typeId, k -> {
            Identifier id = Identifier.tryParse(k);
            if (id == null) return ItemStack.EMPTY;
            Identifier egg = Identifier.of(id.getNamespace(), id.getPath() + "_spawn_egg");
            if (Registries.ITEM.containsId(egg)) {
                Item i = Registries.ITEM.get(egg);
                return i.getDefaultStack();
            }
            return ItemStack.EMPTY;
        });
    }

    public static String name(String typeId) {
        Identifier id = Identifier.tryParse(typeId);
        if (id != null && Registries.ENTITY_TYPE.containsId(id)) return Registries.ENTITY_TYPE.get(id).getName().getString();
        return typeId;
    }
}
