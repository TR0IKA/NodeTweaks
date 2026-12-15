package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.AfkBlock;
import dev.nodevin.tweaks.util.Stats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** Конструктор Anti-AFK: любое число блоков, у каждого своё действие, интервал, иконка. */
public final class AntiAfkStudio extends Module {
    public static final String[] TYPES = {"SWING", "LOOK", "JUMP", "SNEAK", "STEP", "CLICK", "HOTBAR", "CHAT"};
    public static final String[] TYPE_NAMES = {"Взмах рукой", "Поворот взгляда", "Прыжок", "Приседание", "Шаг вперёд-назад",
            I18n.t("Клик «использовать»"), I18n.t("Смена слота"), I18n.t("Сообщение/команда")};
    private static final Random RNG = new Random();

    private static final Map<String, long[]> TIMERS = new HashMap<>(); // id -> {start, due}
    private int jumpTicks, sneakTicks, fwdTicks, backTicks, useTicks;
    private float lookLeft, lookApplied;

    private static AntiAfkStudio instance;

    /** Выполнить блок один раз (кнопка в окне). Работает, пока включён движок Anti-AFK. */
    public static void runNow(AfkBlock b) {
        MinecraftClient mc = MinecraftClient.getInstance();
        AntiAfkStudio s = instance;
        if (s == null || mc.player == null) return;
        if (!s.isEnabled()) {
            dev.nodevin.tweaks.util.Notify.info(I18n.t("Сначала включите Anti-AFK Studio"));
            return;
        }
        s.run(mc, mc.player, b);
    }

    public AntiAfkStudio() {
        super("antiafk", "Anti-AFK Studio", "Конструктор окна с несколькими анти-АФК действиями", new ItemStack(Items.CLOCK));
        instance = this;
    }

    public static String typeName(String type) {
        for (int i = 0; i < TYPES.length; i++) if (TYPES[i].equals(type)) return TYPE_NAMES[i];
        return type;
    }

    /** 0..1 — сколько времени прошло до следующего срабатывания блока. */
    public static float progress(AfkBlock b) {
        long[] t = TIMERS.get(b.id);
        if (t == null) return 0f;
        long now = System.currentTimeMillis();
        if (t[1] <= t[0]) return 0f;
        return Math.max(0f, Math.min(1f, (now - t[0]) / (float) (t[1] - t[0])));
    }

    public static long remainingMs(AfkBlock b) {
        long[] t = TIMERS.get(b.id);
        return t == null ? b.intervalMs : Math.max(0, t[1] - System.currentTimeMillis());
    }

    private static void schedule(AfkBlock b, long now) {
        double j = 1.0 + (RNG.nextDouble() * 2 - 1) * b.randomPct / 100.0;
        long wait = Math.max(500, (long) (b.intervalMs * j));
        TIMERS.put(b.id, new long[]{now, now + wait});
    }

    @Override
    protected void onEnable() {
        TIMERS.clear();
        long now = System.currentTimeMillis();
        for (AfkBlock b : ConfigManager.get().studio.blocks) schedule(b, now);
    }

    @Override
    protected void onDisable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options != null) {
            if (jumpTicks > 0) mc.options.jumpKey.setPressed(false);
            if (sneakTicks > 0) mc.options.sneakKey.setPressed(false);
            if (fwdTicks > 0) mc.options.forwardKey.setPressed(false);
            if (backTicks > 0) mc.options.backKey.setPressed(false);
            if (useTicks > 0) mc.options.useKey.setPressed(false);
        }
        jumpTicks = sneakTicks = fwdTicks = backTicks = useTicks = 0;
        if (mc.player != null && lookApplied != 0) mc.player.setYaw(mc.player.getYaw() - lookApplied);
        lookApplied = lookLeft = 0;
        TIMERS.clear();
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) return;

        if (jumpTicks > 0 && --jumpTicks == 0) mc.options.jumpKey.setPressed(false);
        if (sneakTicks > 0 && --sneakTicks == 0) mc.options.sneakKey.setPressed(false);
        if (useTicks > 0 && --useTicks == 0 && !UseCoordinator.isBusy()) mc.options.useKey.setPressed(false);
        if (fwdTicks > 0 && --fwdTicks == 0) {
            mc.options.forwardKey.setPressed(false);
            backTicks = 6;
            mc.options.backKey.setPressed(true);
        } else if (backTicks > 0 && --backTicks == 0) mc.options.backKey.setPressed(false);

        if (lookLeft != 0) {
            float step = Math.signum(lookLeft) * Math.min(Math.abs(lookLeft), 3f);
            p.setYaw(p.getYaw() + step);
            lookApplied += step;
            lookLeft -= step;
        } else if (lookApplied != 0) {
            float step = -Math.signum(lookApplied) * Math.min(Math.abs(lookApplied), 3f);
            p.setYaw(p.getYaw() + step);
            lookApplied += step;
            if (Math.abs(lookApplied) < 0.01f) lookApplied = 0;
        }

        if (!ModuleManager.screenOk(mc) || UseCoordinator.isBusy()) return;
        long now = System.currentTimeMillis();
        for (AfkBlock b : ConfigManager.get().studio.blocks) {
            if (!b.enabled) {
                TIMERS.remove(b.id);
                continue;
            }
            long[] t = TIMERS.get(b.id);
            if (t == null) {
                schedule(b, now);
                continue;
            }
            if (now < t[1]) continue;
            run(mc, p, b);
            schedule(b, now);
        }
    }

    private void run(MinecraftClient mc, ClientPlayerEntity p, AfkBlock b) {
        switch (b.type) {
            case "SWING" -> p.swingHand(Hand.MAIN_HAND);
            case "LOOK" -> lookLeft = (RNG.nextBoolean() ? 1 : -1) * Math.max(3, b.param);
            case "JUMP" -> {
                if (p.isOnGround()) {
                    mc.options.jumpKey.setPressed(true);
                    jumpTicks = 2;
                }
            }
            case "SNEAK" -> {
                mc.options.sneakKey.setPressed(true);
                sneakTicks = Math.max(2, b.param);
            }
            case "STEP" -> {
                mc.options.forwardKey.setPressed(true);
                fwdTicks = Math.max(2, b.param);
            }
            case "CLICK" -> {
                mc.options.useKey.setPressed(true);
                useTicks = 2;
            }
            case "HOTBAR" -> {
                PlayerInventory inv = p.getInventory();
                inv.setSelectedSlot((inv.getSelectedSlot() + 1) % 9);
            }
            case "CHAT" -> {
                String msg = b.text == null ? "" : b.text.trim();
                if (!msg.isEmpty() && p.networkHandler != null) {
                    if (msg.length() > 256) msg = msg.substring(0, 256);
                    if (msg.startsWith("/")) p.networkHandler.sendChatCommand(msg.substring(1));
                    else p.networkHandler.sendChatMessage(msg);
                    Stats.messages++;
                }
            }
            default -> {
            }
        }
        Stats.logThrottled("afk" + b.id, "Anti-AFK: " + b.name, 5000);
    }
}
