package dev.nodevin.tweaks.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Ночное зрение только на вашей стороне: сервер о нём не знает. */
public final class NightVision extends Module {
    private boolean added;

    public NightVision() {
        super("nightvision", "Night Vision", "Видно в темноте", new ItemStack(Items.GOLDEN_CARROT));
    }

    @Override
    protected void onDisable() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (added && p != null) p.removeEffect(MobEffects.NIGHT_VISION);
        added = false;
    }

    @Override
    public void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || p.hasEffect(MobEffects.NIGHT_VISION)) return;
        p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false, false));
        added = true;
    }
}
