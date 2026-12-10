package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.ChatCfg;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.Random;

public final class AutoChat extends Module {
    public static final int MAX_LEN = 256;
    private static final Random RNG = new Random();
    private long nextAt;
    private int index;

    public AutoChat() {
        super("autochat", "Auto Chat", "Отправляет сообщения в чат по таймеру", new ItemStack(Items.WRITABLE_BOOK));
    }

    @Override
    protected void onEnable() {
        index = 0;
        nextAt = System.currentTimeMillis() + ConfigManager.get().chat.initialDelayMs;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || p.networkHandler == null) return;
        ChatCfg c = ConfigManager.get().chat;
        if (c.messages.isEmpty()) return;
        long now = System.currentTimeMillis();
        if (now < nextAt) return;

        String msg;
        if ("RANDOM".equals(c.mode)) msg = c.messages.get(RNG.nextInt(c.messages.size()));
        else {
            if (index >= c.messages.size()) index = 0;
            msg = c.messages.get(index++);
        }
        send(p, msg);
        dev.nodevin.tweaks.util.Stats.messages++;

        int delay = c.intervalMs;
        if (c.randomDelay) {
            int lo = Math.min(c.minDelayMs, c.maxDelayMs), hi = Math.max(c.minDelayMs, c.maxDelayMs);
            delay = lo + RNG.nextInt(hi - lo + 1);
        }
        nextAt = now + Math.max(1000, delay);
    }

    private static void send(ClientPlayerEntity p, String msg) {
        msg = msg.trim();
        if (msg.isEmpty()) return;
        if (msg.length() > MAX_LEN) msg = msg.substring(0, MAX_LEN);
        // штатная система чата клиента (подпись/сервер-фильтры работают как обычно)
        if (msg.startsWith("/")) p.networkHandler.sendChatCommand(msg.substring(1));
        else p.networkHandler.sendChatMessage(msg);
    }
}
