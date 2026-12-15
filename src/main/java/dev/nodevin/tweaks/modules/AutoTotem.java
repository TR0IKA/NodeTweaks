package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.util.Stats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

/** Держит тотем бессмертия во второй руке. Если там щит и включён Auto Shield — не трогает. */
public final class AutoTotem extends Module {
    private int cooldown;

    public AutoTotem() {
        super("autototem", "Auto Totem", "Кладёт тотем бессмертия во вторую руку", new ItemStack(Items.TOTEM_OF_UNDYING));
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
        ItemStack off = p.getOffHandStack();
        if (off.isOf(Items.TOTEM_OF_UNDYING)) return;
        Module shield = ModuleManager.get("autoshield");
        if (off.isOf(Items.SHIELD) && shield != null && shield.isEnabled()) return;

        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < 36; i++) {
            if (inv.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
                int handlerSlot = i < 9 ? 36 + i : i;
                mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, handlerSlot, 40, SlotActionType.SWAP, p);
                cooldown = 6;
                Stats.totems++;
                Stats.log(I18n.t("Тотем во вторую руку"));
                return;
            }
        }
    }
}
