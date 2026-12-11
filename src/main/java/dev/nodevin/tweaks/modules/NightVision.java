package dev.nodevin.tweaks.modules;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Ночное зрение только на вашей стороне: сервер о нём не знает. */
public final class NightVision extends Module {
    private boolean added;

    public NightVision() {
        super("nightvision", "Night Vision", "Видно в темноте", new ItemStack(Items.GOLDEN_CARROT));
    }

    @Override
    protected void onDisable() {
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (added && p != null) p.removeStatusEffect(StatusEffects.NIGHT_VISION);
        added = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || p.hasStatusEffect(StatusEffects.NIGHT_VISION)) return;
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, -1, 0, false, false, false));
        added = true;
    }
}
