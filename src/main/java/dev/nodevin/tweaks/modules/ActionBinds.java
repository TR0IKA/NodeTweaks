package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.util.Gear;
import dev.nodevin.tweaks.util.Notify;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

import java.util.List;
import java.util.function.Predicate;

/** Одноразовые действия по клавише: бросить жемчуг, заряд ветра, фейерверк, зелье, выпад копьём. */
public final class ActionBinds {
    public record Action(String id, String title, String hint) {}

    public static final List<Action> ALL = List.of(
            new Action("act:pearl", "Эндер-жемчуг", "Бросает жемчуг туда, куда смотрите, и возвращает прежний слот."),
            new Action("act:windcharge", "Заряд ветра", "Бросает заряд ветра. Чтобы подпрыгнуть, смотрите вниз."),
            new Action("act:firework", "Фейерверк (ускорение на элитрах)", "Запускает фейерверк из хотбара или второй руки."),
            new Action("act:potion", "Взрывное зелье", "Бросает взрывное зелье из хотбара."),
            new Action("act:spear", "Рывок копьём (Lunge)", "Берёт копьё, делает выпад (рывок даёт зачарование «Рывок») и возвращает слот."));

    private static int spearTicks = 0, spearPrev = -1;

    private ActionBinds() {}

    public static boolean has(String id) {
        return id != null && id.startsWith("act:");
    }

    public static String title(String id) {
        for (Action a : ALL) if (a.id.equals(id)) return a.title;
        return id;
    }

    private static Predicate<ItemStack> matcher(String id) {
        return switch (id) {
            case "act:pearl" -> s -> s.isOf(Items.ENDER_PEARL);
            case "act:windcharge" -> s -> s.isOf(Items.WIND_CHARGE);
            case "act:firework" -> s -> s.isOf(Items.FIREWORK_ROCKET);
            case "act:potion" -> s -> s.isOf(Items.SPLASH_POTION);
            default -> s -> false;
        };
    }

    public static void run(String id) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null || mc.currentScreen != null || !p.isAlive()) return;
        if ("act:spear".equals(id)) {
            spear(mc, p);
            return;
        }
        Predicate<ItemStack> m = matcher(id);
        Hand hand = Hand.MAIN_HAND;
        int prev = p.getInventory().getSelectedSlot();
        if (m.test(p.getOffHandStack())) hand = Hand.OFF_HAND;
        else {
            int slot = FarmUtil.hotbar(p, m);
            if (slot < 0) {
                Notify.info("Нет предмета в хотбаре: " + title(id));
                return;
            }
            p.getInventory().setSelectedSlot(slot);
        }
        ActionResult r = mc.interactionManager.interactItem(p, hand);
        if (r.isAccepted()) p.swingHand(hand);
        p.getInventory().setSelectedSlot(prev);
    }

    private static void spear(MinecraftClient mc, ClientPlayerEntity p) {
        if (spearPrev >= 0) return; // предыдущий выпад ещё идёт
        int slot = FarmUtil.hotbar(p, s -> !s.isEmpty() && Gear.path(s).endsWith("_spear"));
        if (slot < 0) {
            Notify.info("Нет копья в хотбаре");
            return;
        }
        spearPrev = p.getInventory().getSelectedSlot();
        p.getInventory().setSelectedSlot(slot);
        // обычный клик «атаковать»: игра обработает его в начале следующего тика уже с копьём в руке
        KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(mc.options.attackKey.getBoundKeyTranslationKey()));
        spearTicks = 2;
    }

    /** Возвращает слот после выпада. */
    public static void tick(MinecraftClient mc) {
        if (spearPrev < 0) return;
        if (mc.player == null) {
            spearPrev = -1;
            return;
        }
        if (--spearTicks <= 0) {
            mc.player.getInventory().setSelectedSlot(spearPrev);
            spearPrev = -1;
        }
    }
}
