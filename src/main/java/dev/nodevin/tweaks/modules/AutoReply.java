package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.ReplyCfg;
import dev.nodevin.tweaks.util.Stats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.Locale;
import java.util.Random;

/** Если в чате упомянули ваш ник — через пару секунд отправляет случайный заготовленный ответ. */
public final class AutoReply extends Module {
    private static final Random RNG = new Random();
    private static long pendingAt;
    private static long lastReply;

    public AutoReply() {
        super("autoreply", "Auto Reply", "Отвечает в чате, когда упомянули ваш ник", new ItemStack(Items.OAK_SIGN));
    }

    @Override
    protected void onEnable() {
        pendingAt = 0;
    }

    /** Вызывается для каждого входящего сообщения чата. */
    public static void onMessage(String text) {
        Module m = ModuleManager.get("autoreply");
        MinecraftClient mc = MinecraftClient.getInstance();
        if (m == null || !m.isEnabled() || mc.player == null || text == null) return;
        String me = mc.player.getName().getString();
        String low = text.toLowerCase(Locale.ROOT);
        String meLow = me.toLowerCase(Locale.ROOT);
        if (!low.contains(meLow)) return;
        // собственные сообщения не считаем: «<Ник> текст» или «Ник: текст» в начале строки
        if (low.startsWith("<" + meLow + ">") || low.startsWith(meLow + ":") || low.startsWith(meLow + " »")) return;
        long now = System.currentTimeMillis();
        ReplyCfg c = ConfigManager.get().reply;
        if (pendingAt != 0 || now - lastReply < c.cooldownMs) return;
        pendingAt = now + 1500 + RNG.nextInt(2500);
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || pendingAt == 0 || System.currentTimeMillis() < pendingAt) return;
        pendingAt = 0;
        ReplyCfg c = ConfigManager.get().reply;
        if (c.replies.isEmpty() || p.networkHandler == null) return;
        String msg = c.replies.get(RNG.nextInt(c.replies.size())).trim();
        if (msg.isEmpty()) return;
        if (msg.length() > 256) msg = msg.substring(0, 256);
        if (msg.startsWith("/")) p.networkHandler.sendChatCommand(msg.substring(1));
        else p.networkHandler.sendChatMessage(msg);
        lastReply = System.currentTimeMillis();
        Stats.messages++;
        Stats.log(I18n.t("Автоответ: ") + msg);
    }
}
