package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.util.Gear;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

import java.util.Locale;

/** Если игрок под прицелом закрылся щитом — на один удар берёт топор из хотбара и возвращает прежний слот. */
public final class ShieldBreaker extends Module {
    private static int prevSlot = -1;
    private int cooldown, restoreIn;

    public ShieldBreaker() {
        super("shieldbreaker", "Shield Breaker", "Сбивает щит противника топором", new ItemStack(Items.IRON_AXE));
    }

    /** Идёт смена слота на топор (другие модули ждут). */
    public static boolean busy() {
        return prevSlot >= 0;
    }

    public static boolean shielding(PlayerEntity t) {
        return (t.isUsingItem() && t.getActiveItem().isOf(Items.SHIELD)) || t.isBlocking();
    }

    @Override
    protected void onDisable() {
        restore(MinecraftClient.getInstance().player);
    }

    private static void restore(ClientPlayerEntity p) {
        if (p != null && prevSlot >= 0) p.getInventory().setSelectedSlot(prevSlot);
        prevSlot = -1;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null) return;
        if (prevSlot >= 0 && --restoreIn <= 0) restore(p);
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (!ModuleManager.screenOk(mc) || UseCoordinator.isBusy() || p.isUsingItem()) return;
        if (!(mc.targetedEntity instanceof PlayerEntity t) || !t.isAlive() || !shielding(t)) return;
        if (ConfigManager.get().attack.friends.contains(t.getName().getString().toLowerCase(Locale.ROOT))) return;
        // режим 1: только когда вы сами бьёте
        if (ConfigManager.get().tweaks.breakerMode == 1 && !mc.options.attackKey.isPressed() && !p.handSwinging) return;

        int axe = -1;
        for (int i = 0; i < 9 && axe < 0; i++) {
            ItemStack s = p.getInventory().getStack(i);
            if (!s.isEmpty() && Gear.path(s).endsWith("_axe")) axe = i;
        }
        if (axe < 0) return;
        int sel = p.getInventory().getSelectedSlot();
        if (sel != axe) {
            prevSlot = sel;
            restoreIn = 3;
            p.getInventory().setSelectedSlot(axe);
        }
        mc.interactionManager.attackEntity(p, t);
        p.swingHand(Hand.MAIN_HAND);
        cooldown = 12;
    }
}
