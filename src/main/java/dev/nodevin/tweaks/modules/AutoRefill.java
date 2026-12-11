package dev.nodevin.tweaks.modules;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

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
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null || mc.currentScreen != null || UseCoordinator.isBusy()) {
            last = null;
            return;
        }
        int sel = p.getInventory().getSelectedSlot();
        ItemStack cur = p.getInventory().getStack(sel);
        if (cur.isEmpty() && sel == lastSlot && last != null) {
            for (int i = 9; i < 36; i++) {
                if (p.getInventory().getStack(i).isOf(last)) {
                    mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, i, sel, SlotActionType.SWAP, p);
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
