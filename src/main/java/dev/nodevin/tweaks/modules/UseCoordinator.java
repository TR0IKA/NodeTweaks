package dev.nodevin.tweaks.modules;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

import java.util.function.Predicate;

/**
 * Единая точка «использования предмета» (еда, восстановление). Одновременно выполняется одна задача;
 * пока она идёт, автоатака ждёт (isBusy). После завершения слот и инвентарь возвращаются как были.
 */
public final class UseCoordinator {
    private static boolean busy;
    private static boolean started;
    private static int ticks;
    private static int cooldown;
    private static int prevSelected = -1;
    private static int swapSlot = -1;
    private static int swapHotbar = -1;

    private UseCoordinator() {}

    public static boolean isBusy() {
        return busy;
    }

    public static boolean onCooldown() {
        return cooldown > 0;
    }

    /** Можно ли сейчас съесть/выпить этот предмет (учитывает сытость и «всегда съедобные»). */
    public static boolean canConsume(ClientPlayerEntity p, ItemStack s) {
        FoodComponent f = s.get(DataComponentTypes.FOOD);
        if (f == null) return false;
        return p.canConsume(f.canAlwaysEat());
    }

    public static boolean playerAllowsUse(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        return p != null && p.isAlive() && !p.isSpectator() && !p.isCreative() && ModuleManager.screenOk(mc)
                && mc.interactionManager != null;
    }

    /** Запускает использование первого подходящего предмета. Возвращает false, если подходящего нет. */
    public static boolean start(MinecraftClient mc, Predicate<ItemStack> match) {
        if (busy || cooldown > 0 || !playerAllowsUse(mc)) return false;
        ClientPlayerEntity p = mc.player;
        // поднятый щит не мешает: мы его опустим. Любое другое использование предмета — мешает.
        if (p.isUsingItem() && !p.getActiveItem().isOf(Items.SHIELD)) return false;
        PlayerInventory inv = p.getInventory();
        int sel = inv.getSelectedSlot();

        boolean mainOk = ok(p, inv.getStack(sel), match);
        boolean offOk = ok(p, p.getOffHandStack(), match);
        if (!mainOk && !offOk) {
            int found = -1;
            for (int i = 0; i < 9 && found < 0; i++) if (ok(p, inv.getStack(i), match)) found = i;
            if (found >= 0) {
                prevSelected = sel;
                inv.setSelectedSlot(found);
            } else {
                for (int i = 9; i < 36 && found < 0; i++) if (ok(p, inv.getStack(i), match)) found = i;
                if (found < 0) return false;
                // меняем предмет из рюкзака с текущим слотом хотбара, потом вернём обратно
                mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, found, sel, SlotActionType.SWAP, p);
                swapSlot = found;
                swapHotbar = sel;
            }
        }
        busy = true;
        started = false;
        ticks = 0;
        return true;
    }

    private static boolean ok(ClientPlayerEntity p, ItemStack s, Predicate<ItemStack> match) {
        return !s.isEmpty() && match.test(s) && canConsume(p, s);
    }

    public static void tick(MinecraftClient mc) {
        if (cooldown > 0) cooldown--;
        if (!busy) return;
        ClientPlayerEntity p = mc.player;
        if (!playerAllowsUse(mc)) {
            abort(mc);
            return;
        }
        ticks++;
        boolean usingShield = p.isUsingItem() && p.getActiveItem().isOf(Items.SHIELD);
        if (usingShield && !started) {
            // щит ещё поднят — опускаем и ждём, пока клиент отпустит предмет
            mc.options.useKey.setPressed(false);
            mc.interactionManager.stopUsingItem(p);
            if (ticks > 12) abort(mc);
            return;
        }
        mc.options.useKey.setPressed(true);
        if (p.isUsingItem()) started = true;
        else if (started) {
            finish(mc, 4);
            return;
        }
        if ((!started && ticks > 12) || ticks > 100) abort(mc);
    }

    private static void finish(MinecraftClient mc, int cd) {
        mc.options.useKey.setPressed(false);
        restore(mc);
        busy = false;
        started = false;
        cooldown = cd;
    }

    public static void abort(MinecraftClient mc) {
        if (!busy && swapSlot < 0 && prevSelected < 0) return;
        if (mc != null && mc.player != null) {
            finish(mc, 40);
        } else {
            busy = false;
            swapSlot = swapHotbar = prevSelected = -1;
        }
    }

    private static void restore(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null) {
            swapSlot = swapHotbar = prevSelected = -1;
            return;
        }
        if (swapSlot >= 0) {
            mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, swapSlot, swapHotbar, SlotActionType.SWAP, p);
        }
        if (prevSelected >= 0) p.getInventory().setSelectedSlot(prevSelected);
        swapSlot = swapHotbar = prevSelected = -1;
    }
}
