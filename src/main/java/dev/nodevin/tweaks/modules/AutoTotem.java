package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.util.Stats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Держит тотем бессмертия во второй руке. Если там щит и включён Auto Shield — не трогает. */
public final class AutoTotem extends Module {
    private int cooldown;

    public AutoTotem() {
        super("autototem", "Auto Totem", "Кладёт тотем бессмертия во вторую руку", new ItemStack(Items.TOTEM_OF_UNDYING));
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
        ItemStack off = p.getOffhandItem();
        if (off.is(Items.TOTEM_OF_UNDYING)) return;
        Module shield = ModuleManager.get("autoshield");
        if (off.is(Items.SHIELD) && shield != null && shield.isEnabled()) return;

        Inventory inv = p.getInventory();
        for (int i = 0; i < 36; i++) {
            if (inv.getItem(i).is(Items.TOTEM_OF_UNDYING)) {
                int handlerSlot = i < 9 ? 36 + i : i;
                mc.gameMode.handleInventoryMouseClick(p.inventoryMenu.containerId, handlerSlot, 40, ClickType.SWAP, p);
                cooldown = 6;
                Stats.totems++;
                Stats.log(I18n.t("Тотем во вторую руку"));
                return;
            }
        }
    }
}
