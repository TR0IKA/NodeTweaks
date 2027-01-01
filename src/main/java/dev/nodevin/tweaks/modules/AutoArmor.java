package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.util.Gear;
import dev.nodevin.tweaks.util.Stats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Надевает лучшую броню (по материалу) из инвентаря. */
public final class AutoArmor extends Module {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private int cooldown;

    public AutoArmor() {
        super("autoarmor", "Auto Armor", "Надевает лучшую броню из инвентаря", new ItemStack(Items.DIAMOND_CHESTPLATE));
    }

    @Override
    public void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.gameMode == null) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (!ModuleManager.screenOk(mc) || UseCoordinator.isBusy() || p.isUsingItem()) return;
        Inventory inv = p.getInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack s = inv.getItem(i);
            int slot = Gear.armorSlot(s);
            if (slot < 0) continue;
            ItemStack worn = p.getItemBySlot(SLOTS[slot]);
            int wornScore = worn.isEmpty() ? 0 : Gear.tier(Gear.path(worn));
            if (Gear.tier(Gear.path(s)) <= wornScore) continue;
            int invSlot = i < 9 ? 36 + i : i;
            int armorSlot = 5 + slot; // 5..8 = голова..ступни в обработчике игрока
            int sync = p.inventoryMenu.containerId;
            mc.gameMode.handleInventoryMouseClick(sync, invSlot, 0, ClickType.PICKUP, p);
            mc.gameMode.handleInventoryMouseClick(sync, armorSlot, 0, ClickType.PICKUP, p);
            mc.gameMode.handleInventoryMouseClick(sync, invSlot, 0, ClickType.PICKUP, p);
            cooldown = 10;
            Stats.armor++;
            Stats.log(I18n.t("Надета броня: ") + s.getHoverName().getString());
            return;
        }
    }
}
