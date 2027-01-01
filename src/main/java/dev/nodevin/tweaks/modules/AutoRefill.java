package dev.nodevin.tweaks.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Когда стопка в руке закончилась, кладёт такой же предмет из рюкзака. */
public final class AutoRefill extends Module {
    private Item last;
    private int lastSlot = -1;

    public AutoRefill() {
        super("autorefill", "Auto Refill", "Пополняет предмет в руке из рюкзака", new ItemStack(Items.CHEST));
    }

    @Override
    protected void onEnable() {
        last = null;
    }

    @Override
    public void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.gameMode == null || mc.screen != null || UseCoordinator.isBusy()) {
            last = null;
            return;
        }
        int sel = p.getInventory().getSelectedSlot();
        ItemStack cur = p.getInventory().getItem(sel);
        if (cur.isEmpty() && sel == lastSlot && last != null) {
            for (int i = 9; i < 36; i++) {
                if (p.getInventory().getItem(i).is(last)) {
                    mc.gameMode.handleInventoryMouseClick(p.inventoryMenu.containerId, i, sel, ClickType.SWAP, p);
                    break;
                }
            }
            last = null;
            return;
        }
        last = cur.isEmpty() ? null : cur.getItem();
        lastSlot = sel;
    }
}
