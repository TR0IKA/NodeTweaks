package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.SafetyCfg;
import dev.nodevin.tweaks.util.Notify;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.Locale;

/** Страховка: при низком здоровье или чужом игроке рядом останавливает модули или выходит с сервера. */
public final class Safety extends Module {
    public Safety() {
        super("safety", "Guard", "Остановка/выход при низком здоровье или игроке рядом", new ItemStack(Items.BARRIER));
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) return;
        SafetyCfg c = ConfigManager.get().safety;

        if (c.lowHealthHearts > 0 && p.getHealth() <= c.lowHealthHearts * 2f) {
            act(mc, p, c.lowHealthAction, I18n.t("Низкое здоровье"));
            return;
        }
        if (c.playerRadius > 0) {
            double r = (double) c.playerRadius * c.playerRadius;
            for (AbstractClientPlayerEntity o : mc.world.getPlayers()) {
                if (o == p) continue;
                if (ConfigManager.get().attack.friends.contains(o.getName().getString().toLowerCase(Locale.ROOT))) continue;
                if (p.squaredDistanceTo(o) <= r) {
                    act(mc, p, c.playerAction, I18n.t("Игрок рядом: ") + o.getName().getString());
                    return;
                }
            }
        }
    }

    private void act(MinecraftClient mc, ClientPlayerEntity p, String action, String reason) {
        if ("LEAVE".equals(action) && p.networkHandler != null) {
            Notify.info(I18n.t("Safety: выход с сервера — ") + reason);
            ModuleManager.stopAllExcept(null);
            p.networkHandler.getConnection().disconnect(Text.literal("NodeTweaks: " + reason));
        } else {
            Notify.info(I18n.t("Safety: модули остановлены — ") + reason);
            ModuleManager.stopAllExcept(null);
        }
    }
}
