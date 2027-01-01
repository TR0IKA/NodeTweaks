package dev.nodevin.tweaks.combat;

import dev.nodevin.tweaks.config.Settings.AttackCfg;
import dev.nodevin.tweaks.config.Settings.CategoryCfg;
import net.minecraft.world.entity.Entity;

/**
 * Порядок решений:
 * 1) чёрный список — всегда запрет (приоритет над всем);
 * 2) белый список — явное разрешение, даже если категория выключена;
 * 3) категория должна быть включена, и тип не должен быть отключён в ней
 *    (для «Прочих» — наоборот, тип должен быть явно разрешён).
 */
public final class TargetFilter {
    private TargetFilter() {}

    public static boolean allowed(Entity e, AttackCfg c) {
        if (e instanceof net.minecraft.world.entity.player.Player pl
                && c.friends.contains(pl.getName().getString().toLowerCase(java.util.Locale.ROOT))) return false;
        String id = EntityCatalog.id(e.getType());
        if (c.blacklist.contains(id)) return false;
        if (c.whitelist.contains(id)) return true;
        CategoryCfg cc = c.cat(EntityCatalog.classify(e));
        if (!cc.enabled) return false;
        if (cc.optIn) return cc.enabledTypes.contains(id);
        return !cc.disabledTypes.contains(id);
    }
}
