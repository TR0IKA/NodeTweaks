package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.SafetyCfg;
import dev.nodevin.tweaks.util.Notify;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Страховка: при низком здоровье или чужом игроке рядом останавливает модули или выходит с сервера. */
public final class Safety extends Module {
    public Safety() {
        super("safety", "Guard", "Остановка/выход при низком здоровье или игроке рядом", new ItemStack(Items.BARRIER));
    }

    @Override
    public void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) return;
        SafetyCfg c = ConfigManager.get().safety;

        if (c.lowHealthHearts > 0 && p.getHealth() <= c.lowHealthHearts * 2f) {
            act(mc, p, c.lowHealthAction, I18n.t("Низкое здоровье"));
            return;
        }
        if (c.playerRadius > 0) {
            double r = (double) c.playerRadius * c.playerRadius;
            for (AbstractClientPlayer o : mc.level.players()) {
                if (o == p) continue;
                if (ConfigManager.get().attack.friends.contains(o.getName().getString().toLowerCase(Locale.ROOT))) continue;
                if (p.distanceToSqr(o) <= r) {
                    act(mc, p, c.playerAction, I18n.t("Игрок рядом: ") + o.getName().getString());
                    return;
                }
            }
        }
    }

    private void act(Minecraft mc, LocalPlayer p, String action, String reason) {
        if ("LEAVE".equals(action) && p.connection != null) {
            Notify.info(I18n.t("Safety: выход с сервера — ") + reason);
            ModuleManager.stopAllExcept(null);
            p.connection.getConnection().disconnect(Component.literal("NodeTweaks: " + reason));
        } else {
            Notify.info(I18n.t("Safety: модули остановлены — ") + reason);
            ModuleManager.stopAllExcept(null);
        }
    }
}
