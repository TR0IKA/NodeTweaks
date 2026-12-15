package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.util.Gear;
import dev.nodevin.tweaks.util.Stats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

/** Надевает лучшую броню (по материалу) из инвентаря. */
public final class AutoArmor extends Module {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private int cooldown;

    public AutoArmor() {
        super("autoarmor", "Auto Armor", "Надевает лучшую броню из инвентаря", new ItemStack(Items.DIAMOND_CHESTPLATE));
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (!ModuleManager.screenOk(mc) || UseCoordinator.isBusy() || p.isUsingItem()) return;
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack s = inv.getStack(i);
            int slot = Gear.armorSlot(s);
            if (slot < 0) continue;
            ItemStack worn = p.getEquippedStack(SLOTS[slot]);
            int wornScore = worn.isEmpty() ? 0 : Gear.tier(Gear.path(worn));
            if (Gear.tier(Gear.path(s)) <= wornScore) continue;
            int invSlot = i < 9 ? 36 + i : i;
            int armorSlot = 5 + slot; // 5..8 = голова..ступни в обработчике игрока
            int sync = p.playerScreenHandler.syncId;
            mc.interactionManager.clickSlot(sync, invSlot, 0, SlotActionType.PICKUP, p);
            mc.interactionManager.clickSlot(sync, armorSlot, 0, SlotActionType.PICKUP, p);
            mc.interactionManager.clickSlot(sync, invSlot, 0, SlotActionType.PICKUP, p);
            cooldown = 10;
            Stats.armor++;
            Stats.log(I18n.t("Надета броня: ") + s.getName().getString());
            return;
        }
    }
}
