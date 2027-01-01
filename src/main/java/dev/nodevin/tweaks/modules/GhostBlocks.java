package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.util.ItemCatalog;
import dev.nodevin.tweaks.util.Notify;
import dev.nodevin.tweaks.util.I18n;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Гост-блоки: блоки ставятся и ломаются только на клиенте, серверу ничего не отправляется.
 * Пока модуль включён, клики по блокам перехватываются.
 */
public final class GhostBlocks extends Module {
    public static final String ID = "ghostblocks";

    /** Что было до изменения и что показано сейчас. */
    private record Change(BlockState original, BlockState ghost) {}

    private static final Map<BlockPos, Change> CHANGES = new LinkedHashMap<>();
    private static Level world;
    private static long lastBreak;

    public GhostBlocks() {
        super(ID, "GhostBlocks", "Ставит и ломает блоки только у вас", new ItemStack(Items.GLASS));
    }

    @Override
    public void tick(Minecraft mc) {
    }

    /** Регистрирует перехват кликов. FAIL означает, что пакет на сервер не уходит. */
    public static void register() {
        UseBlockCallback.EVENT.register((player, w, hand, hit) -> {
            if (!active() || player != Minecraft.getInstance().player || player.isSpectator()) return InteractionResult.PASS;
            if (hand == InteractionHand.MAIN_HAND) place(hit);
            return InteractionResult.FAIL;
        });
        AttackBlockCallback.EVENT.register((player, w, hand, pos, direction) -> {
            if (!active() || player != Minecraft.getInstance().player) return InteractionResult.PASS;
            long now = System.currentTimeMillis();
            // без паузы удержание кнопки за секунду прокапывает длинный тоннель
            if (now - lastBreak >= 250) {
                lastBreak = now;
                breakAt(pos);
            }
            return InteractionResult.FAIL;
        });
    }

    private static boolean active() {
        Module m = ModuleManager.get(ID);
        return m != null && m.isEnabled();
    }

    /** Забывает изменения при смене мира, измерения или выходе: сервер пришлёт настоящие блоки сам. */
    public static void checkWorld(Minecraft mc) {
        if (mc.level != world) {
            CHANGES.clear();
            world = mc.level;
        }
    }

    public static int count() {
        return CHANGES.size();
    }

    /** Предмет для гост-блока: выбранный в меню, иначе блок из руки, иначе камень. */
    private static ItemStack stackToPlace(Minecraft mc) {
        String id = ConfigManager.get().tweaks.ghostBlock;
        Item chosen = id.isEmpty() ? null : ItemCatalog.byId(id);
        if (chosen instanceof BlockItem) return new ItemStack(chosen);
        if (mc.player.getMainHandItem().getItem() instanceof BlockItem) return mc.player.getMainHandItem();
        if (mc.player.getOffhandItem().getItem() instanceof BlockItem) return mc.player.getOffhandItem();
        return new ItemStack(Items.STONE);
    }

    private static void place(BlockHitResult hit) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        ItemStack stack = stackToPlace(mc);
        if (!(stack.getItem() instanceof BlockItem item)) return;
        BlockPlaceContext ctx = new BlockPlaceContext(mc.player, InteractionHand.MAIN_HAND, stack, hit);
        if (!ctx.canPlace()) return;
        Block block = item.getBlock();
        BlockState state = block.getStateForPlacement(ctx);
        set(mc, ctx.getClickedPos(), state != null ? state : block.defaultBlockState());
        mc.player.swing(InteractionHand.MAIN_HAND);
    }

    private static void breakAt(BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        BlockState old = mc.level.getBlockState(pos);
        if (old.isAir()) return;
        BlockState left = old.getFluidState().createLegacyBlock();
        set(mc, pos, left == old ? Blocks.AIR.defaultBlockState() : left);
    }

    private static void set(Minecraft mc, BlockPos pos, BlockState state) {
        checkWorld(mc);
        BlockPos key = pos.immutable();
        Change prev = CHANGES.get(key);
        BlockState original = prev != null ? prev.original() : mc.level.getBlockState(key);
        mc.level.setBlock(key, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        CHANGES.put(key, new Change(original, state));
    }

    private static BlockHitResult target(Minecraft mc) {
        if (mc.player == null || mc.level == null) return null;
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) return hit;
        Notify.info(I18n.t("Наведите прицел на блок"));
        return null;
    }

    public static void placeAtCrosshair() {
        BlockHitResult hit = target(Minecraft.getInstance());
        if (hit != null) place(hit);
    }

    public static void breakAtCrosshair() {
        BlockHitResult hit = target(Minecraft.getInstance());
        if (hit != null) breakAt(hit.getBlockPos());
    }

    /** Возвращает всё как было. Блоки, которые сервер уже обновил сам, не трогает. */
    public static void reset() {
        Minecraft mc = Minecraft.getInstance();
        checkWorld(mc);
        if (mc.level == null) return;
        CHANGES.forEach((pos, c) -> {
            if (mc.level.getBlockState(pos) == c.ghost())
                mc.level.setBlock(pos, c.original(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        });
        CHANGES.clear();
        Notify.info(I18n.t("Гост-блоки сброшены"));
    }
}
