package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.util.Notify;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

public abstract class Module {
    public final String id;
    public final String name;
    public final String description;
    public final net.minecraft.world.item.Item icon;
    private boolean enabled;

    protected Module(String id, String name, String description, net.minecraft.world.item.Item icon) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.icon = icon;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean e) {
        setEnabled(e, true);
    }

    public void setEnabled(boolean e, boolean notify) {
        if (e == enabled) return;
        enabled = e;
        try {
            if (e) onEnable();
            else onDisable();
        } catch (Throwable t) {
            dev.nodevin.tweaks.NodeTweaks.LOG.error("Ошибка в модуле {}", id, t);
        }
        if (notify) Notify.toggled(name, e);
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    protected void onEnable() {}

    protected void onDisable() {}

    /** Вызывается каждый клиентский тик, только пока модуль включён. */
    public abstract void tick(Minecraft mc);
}
