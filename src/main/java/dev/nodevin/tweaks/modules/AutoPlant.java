package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.config.ConfigManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Сажает то, что у вас в руке, в блок, на который вы смотрите (грядка или песок душ). Ничего не переключает. */
public final class AutoPlant extends Module {
    /** {id предмета, название}; пустой id — любые семена в руке. */
    public static final String[][] CROPS = {
            {"", "Любые"}, {"minecraft:wheat_seeds", "Пшеница"}, {"minecraft:carrot", "Морковь"},
            {"minecraft:potato", "Картофель"}, {"minecraft:beetroot_seeds", "Свёкла"},
            {"minecraft:melon_seeds", "Арбуз"}, {"minecraft:pumpkin_seeds", "Тыква"},
            {"minecraft:torchflower_seeds", "Факельный цветок"}, {"minecraft:pitcher_pod", "Питчер"},
            {"minecraft:nether_wart", "Адский нарост"}};
    private int cooldown;

    public AutoPlant() {
        super("autoplant", "Auto Plant", "Сажает выбранную культуру туда, куда смотрите", new ItemStack(Items.WHEAT_SEEDS));
    }

    private static String id(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
    }

    private static boolean matches(ItemStack s, String want) {
        if (s.isEmpty()) return false;
        if (!want.isEmpty()) return id(s).equals(want);
        for (int i = 1; i < CROPS.length; i++) if (CROPS[i][0].equals(id(s))) return true;
        return false;
    }

    @Override
    public void tick(Minecraft mc) {
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (!FarmUtil.ready(mc)) return;
        LocalPlayer p = mc.player;
        String want = ConfigManager.get().tweaks.plantItem;
        InteractionHand hand;
        ItemStack held;
        if (matches(p.getMainHandItem(), want)) {
            hand = InteractionHand.MAIN_HAND;
            held = p.getMainHandItem();
        } else if (matches(p.getOffhandItem(), want)) {
            hand = InteractionHand.OFF_HAND;
            held = p.getOffhandItem();
        } else return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        BlockState st = mc.level.getBlockState(pos);
        boolean wart = held.is(Items.NETHER_WART);
        boolean farm = st.is(Blocks.FARMLAND);
        if (wart ? !st.is(Blocks.SOUL_SAND) : !farm) return;
        if (!mc.level.getBlockState(pos.above()).isAir()) return;
        Vec3 top = new Vec3(hit.getLocation().x, pos.getY() + (farm ? 0.9375 : 1.0), hit.getLocation().z);
        if (mc.gameMode.useItemOn(p, hand, new BlockHitResult(top, Direction.UP, pos, false)).consumesAction())
            p.swing(hand);
        cooldown = ConfigManager.get().tweaks.farmDelayTicks;
    }
}
