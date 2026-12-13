package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.config.ConfigManager;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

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
        return Registries.ITEM.getId(s.getItem()).toString();
    }

    private static boolean matches(ItemStack s, String want) {
        if (s.isEmpty()) return false;
        if (!want.isEmpty()) return id(s).equals(want);
        for (int i = 1; i < CROPS.length; i++) if (CROPS[i][0].equals(id(s))) return true;
        return false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (!FarmUtil.ready(mc)) return;
        ClientPlayerEntity p = mc.player;
        String want = ConfigManager.get().tweaks.plantItem;
        Hand hand;
        ItemStack held;
        if (matches(p.getMainHandStack(), want)) {
            hand = Hand.MAIN_HAND;
            held = p.getMainHandStack();
        } else if (matches(p.getOffHandStack(), want)) {
            hand = Hand.OFF_HAND;
            held = p.getOffHandStack();
        } else return;
        if (!(mc.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        BlockState st = mc.world.getBlockState(pos);
        boolean wart = held.isOf(Items.NETHER_WART);
        boolean farm = st.isOf(Blocks.FARMLAND);
        if (wart ? !st.isOf(Blocks.SOUL_SAND) : !farm) return;
        if (!mc.world.getBlockState(pos.up()).isAir()) return;
        Vec3d top = new Vec3d(hit.getPos().x, pos.getY() + (farm ? 0.9375 : 1.0), hit.getPos().z);
        if (mc.interactionManager.interactBlock(p, hand, new BlockHitResult(top, Direction.UP, pos, false)).isAccepted())
            p.swingHand(hand);
        cooldown = ConfigManager.get().tweaks.farmDelayTicks;
    }
}
