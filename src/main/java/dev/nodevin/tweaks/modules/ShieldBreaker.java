package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.util.Gear;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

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

    public static boolean shielding(Player t) {
        return (t.isUsingItem() && t.getUseItem().is(Items.SHIELD)) || t.isBlocking();
    }

    @Override
    protected void onDisable() {
        restore(Minecraft.getInstance().player);
    }

    private static void restore(LocalPlayer p) {
        if (p != null && prevSlot >= 0) p.getInventory().setSelectedSlot(prevSlot);
        prevSlot = -1;
    }

    @Override
    public void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.gameMode == null) return;
        if (prevSlot >= 0 && --restoreIn <= 0) restore(p);
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (!ModuleManager.screenOk(mc) || UseCoordinator.isBusy() || p.isUsingItem()) return;
        if (!(mc.crosshairPickEntity instanceof Player t) || !t.isAlive() || !shielding(t)) return;
        if (ConfigManager.get().attack.friends.contains(t.getName().getString().toLowerCase(Locale.ROOT))) return;
        // режим 1: только когда вы сами бьёте
        if (ConfigManager.get().tweaks.breakerMode == 1 && !mc.options.keyAttack.isDown() && !p.swinging) return;

        int axe = -1;
        for (int i = 0; i < 9 && axe < 0; i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!s.isEmpty() && Gear.path(s).endsWith("_axe")) axe = i;
        }
        if (axe < 0) return;
        int sel = p.getInventory().getSelectedSlot();
        if (sel != axe) {
            prevSlot = sel;
            restoreIn = 3;
            p.getInventory().setSelectedSlot(axe);
        }
        mc.gameMode.attack(p, t);
        p.swing(InteractionHand.MAIN_HAND);
        cooldown = 12;
    }
}
