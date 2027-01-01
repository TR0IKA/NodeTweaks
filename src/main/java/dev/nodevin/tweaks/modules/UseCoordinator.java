package dev.nodevin.tweaks.modules;

import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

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
    public static boolean canConsume(LocalPlayer p, ItemStack s) {
        FoodProperties f = s.get(DataComponents.FOOD);
        if (f == null) return false;
        return p.canEat(f.canAlwaysEat());
    }

    public static boolean playerAllowsUse(Minecraft mc) {
        LocalPlayer p = mc.player;
        return p != null && p.isAlive() && !p.isSpectator() && !p.isCreative() && ModuleManager.screenOk(mc)
                && mc.gameMode != null;
    }

    /** Запускает использование первого подходящего предмета. Возвращает false, если подходящего нет. */
    public static boolean start(Minecraft mc, Predicate<ItemStack> match) {
        if (busy || cooldown > 0 || !playerAllowsUse(mc)) return false;
        LocalPlayer p = mc.player;
        // поднятый щит не мешает: мы его опустим. Любое другое использование предмета — мешает.
        if (p.isUsingItem() && !p.getUseItem().is(Items.SHIELD)) return false;
        Inventory inv = p.getInventory();
        int sel = inv.getSelectedSlot();

        boolean mainOk = ok(p, inv.getItem(sel), match);
        boolean offOk = ok(p, p.getOffhandItem(), match);
        if (!mainOk && !offOk) {
            int found = -1;
            for (int i = 0; i < 9 && found < 0; i++) if (ok(p, inv.getItem(i), match)) found = i;
            if (found >= 0) {
                prevSelected = sel;
                inv.setSelectedSlot(found);
            } else {
                for (int i = 9; i < 36 && found < 0; i++) if (ok(p, inv.getItem(i), match)) found = i;
                if (found < 0) return false;
                // меняем предмет из рюкзака с текущим слотом хотбара, потом вернём обратно
                mc.gameMode.handleContainerInput(p.inventoryMenu.containerId, found, sel, ContainerInput.SWAP, p);
                swapSlot = found;
                swapHotbar = sel;
            }
        }
        busy = true;
        started = false;
        ticks = 0;
        return true;
    }

    private static boolean ok(LocalPlayer p, ItemStack s, Predicate<ItemStack> match) {
        return !s.isEmpty() && match.test(s) && canConsume(p, s);
    }

    public static void tick(Minecraft mc) {
        if (cooldown > 0) cooldown--;
        if (!busy) return;
        LocalPlayer p = mc.player;
        if (!playerAllowsUse(mc)) {
            abort(mc);
            return;
        }
        ticks++;
        boolean usingShield = p.isUsingItem() && p.getUseItem().is(Items.SHIELD);
        if (usingShield && !started) {
            // щит ещё поднят — опускаем и ждём, пока клиент отпустит предмет
            mc.options.keyUse.setDown(false);
            mc.gameMode.releaseUsingItem(p);
            if (ticks > 12) abort(mc);
            return;
        }
        mc.options.keyUse.setDown(true);
        if (p.isUsingItem()) started = true;
        else if (started) {
            finish(mc, 4);
            return;
        }
        if ((!started && ticks > 12) || ticks > 100) abort(mc);
    }

    private static void finish(Minecraft mc, int cd) {
        mc.options.keyUse.setDown(false);
        restore(mc);
        busy = false;
        started = false;
        cooldown = cd;
    }

    public static void abort(Minecraft mc) {
        if (!busy && swapSlot < 0 && prevSelected < 0) return;
        if (mc != null && mc.player != null) {
            finish(mc, 40);
        } else {
            busy = false;
            swapSlot = swapHotbar = prevSelected = -1;
        }
    }

    private static void restore(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.gameMode == null) {
            swapSlot = swapHotbar = prevSelected = -1;
            return;
        }
        if (swapSlot >= 0) {
            mc.gameMode.handleContainerInput(p.inventoryMenu.containerId, swapSlot, swapHotbar, ContainerInput.SWAP, p);
        }
        if (prevSelected >= 0) p.getInventory().setSelectedSlot(prevSelected);
        swapSlot = swapHotbar = prevSelected = -1;
    }
}
