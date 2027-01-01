package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.util.ItemCatalog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Вставляет ключ в сейф под прицелом, когда сейф показывает выбранный предмет.
 * В обычной игре показанный предмет не влияет на награду.
 */
public final class AutoVault extends Module {
    /** Предметы из добычи сейфов, доступные для выбора. */
    public static final String[] ITEMS = {
            "minecraft:heavy_core", "minecraft:enchanted_golden_apple", "minecraft:trident",
            "minecraft:enchanted_book", "minecraft:flow_banner_pattern", "minecraft:guster_banner_pattern",
            "minecraft:flow_armor_trim_smithing_template", "minecraft:bolt_armor_trim_smithing_template",
            "minecraft:music_disc_creator", "minecraft:music_disc_precipice", "minecraft:diamond_block",
            "minecraft:diamond", "minecraft:diamond_axe", "minecraft:diamond_chestplate",
            "minecraft:emerald_block", "minecraft:golden_apple", "minecraft:crossbow", "minecraft:bow"};

    private int cooldown;
    private int restoreIn;
    private int previousSlot = -1;
    private int keySlot = -1;

    public AutoVault() {
        super("autovault", "Auto Vault", "Вставляет ключ, когда сейф показывает выбранный предмет", new ItemStack(ItemCatalog.byId("minecraft:trial_key")));
    }

    @Override
    protected void onEnable() {
        cooldown = 0;
    }

    @Override
    protected void onDisable() {
        restore(Minecraft.getInstance());
    }

    private void restore(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p != null && previousSlot >= 0 && p.getInventory().getSelectedSlot() == keySlot)
            p.getInventory().setSelectedSlot(previousSlot);
        previousSlot = -1;
        keySlot = -1;
        restoreIn = 0;
    }

    @Override
    public void tick(Minecraft mc) {
        if (restoreIn > 0 && --restoreIn == 0) restore(mc);
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (!FarmUtil.ready(mc)) return;
        LocalPlayer p = mc.player;
        if (p.isShiftKeyDown()) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockState st = mc.level.getBlockState(hit.getBlockPos());
        if (!(mc.level.getBlockEntity(hit.getBlockPos()) instanceof VaultBlockEntity vault)) return;
        if (!st.getValue(VaultBlock.STATE).getSerializedName().equals("active")) return;
        ItemStack shown = vault.getSharedData().getDisplayItem();
        if (shown.isEmpty() || !ItemCatalog.id(shown.getItem()).equals(ConfigManager.get().tweaks.vaultItem)) return;

        Item key = ItemCatalog.byId(st.getValue(VaultBlock.OMINOUS) ? "minecraft:ominous_trial_key" : "minecraft:trial_key");
        InteractionHand hand = InteractionHand.MAIN_HAND;
        if (!p.getMainHandItem().is(key)) {
            if (p.getOffhandItem().is(key)) hand = InteractionHand.OFF_HAND;
            else {
                int slot = FarmUtil.hotbar(p, s -> s.is(key));
                if (slot < 0) return;
                previousSlot = p.getInventory().getSelectedSlot();
                keySlot = slot;
                p.getInventory().setSelectedSlot(slot);
                restoreIn = 6;
            }
        }
        if (mc.gameMode.useItemOn(p, hand, hit).consumesAction()) p.swing(hand);
        cooldown = 100; // одна попытка за 5 секунд
    }
}
