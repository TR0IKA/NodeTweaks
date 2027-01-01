package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.util.ItemCatalog;
import dev.nodevin.tweaks.util.Notify;
import dev.nodevin.tweaks.util.I18n;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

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
    private static World world;
    private static long lastBreak;

    public GhostBlocks() {
        super(ID, "GhostBlocks", "Ставит и ломает блоки только у вас", new ItemStack(Items.GLASS));
    }

    @Override
    public void tick(MinecraftClient mc) {
    }

    /** Регистрирует перехват кликов. FAIL означает, что пакет на сервер не уходит. */
    public static void register() {
        UseBlockCallback.EVENT.register((player, w, hand, hit) -> {
            if (!active() || player != MinecraftClient.getInstance().player || player.isSpectator()) return ActionResult.PASS;
            if (hand == Hand.MAIN_HAND) place(hit);
            return ActionResult.FAIL;
        });
        AttackBlockCallback.EVENT.register((player, w, hand, pos, direction) -> {
            if (!active() || player != MinecraftClient.getInstance().player) return ActionResult.PASS;
            long now = System.currentTimeMillis();
            // без паузы удержание кнопки за секунду прокапывает длинный тоннель
            if (now - lastBreak >= 250) {
                lastBreak = now;
                breakAt(pos);
            }
            return ActionResult.FAIL;
        });
    }

    private static boolean active() {
        Module m = ModuleManager.get(ID);
        return m != null && m.isEnabled();
    }

    /** Забывает изменения при смене мира, измерения или выходе: сервер пришлёт настоящие блоки сам. */
    public static void checkWorld(MinecraftClient mc) {
        if (mc.world != world) {
            CHANGES.clear();
            world = mc.world;
        }
    }

    public static int count() {
        return CHANGES.size();
    }

    /** Предмет для гост-блока: выбранный в меню, иначе блок из руки, иначе камень. */
    private static ItemStack stackToPlace(MinecraftClient mc) {
        String id = ConfigManager.get().tweaks.ghostBlock;
        Item chosen = id.isEmpty() ? null : ItemCatalog.byId(id);
        if (chosen instanceof BlockItem) return new ItemStack(chosen);
        if (mc.player.getMainHandStack().getItem() instanceof BlockItem) return mc.player.getMainHandStack();
        if (mc.player.getOffHandStack().getItem() instanceof BlockItem) return mc.player.getOffHandStack();
        return new ItemStack(Items.STONE);
    }

    private static void place(BlockHitResult hit) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        ItemStack stack = stackToPlace(mc);
        if (!(stack.getItem() instanceof BlockItem item)) return;
        ItemPlacementContext ctx = new ItemPlacementContext(mc.player, Hand.MAIN_HAND, stack, hit);
        if (!ctx.canPlace()) return;
        Block block = item.getBlock();
        BlockState state = block.getPlacementState(ctx);
        set(mc, ctx.getBlockPos(), state != null ? state : block.getDefaultState());
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    private static void breakAt(BlockPos pos) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        BlockState old = mc.world.getBlockState(pos);
        if (old.isAir()) return;
        BlockState left = old.getFluidState().getBlockState();
        set(mc, pos, left == old ? Blocks.AIR.getDefaultState() : left);
    }

    private static void set(MinecraftClient mc, BlockPos pos, BlockState state) {
        checkWorld(mc);
        BlockPos key = pos.toImmutable();
        Change prev = CHANGES.get(key);
        BlockState original = prev != null ? prev.original() : mc.world.getBlockState(key);
        mc.world.setBlockState(key, state, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        CHANGES.put(key, new Change(original, state));
    }

    private static BlockHitResult target(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return null;
        if (mc.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) return hit;
        Notify.info(I18n.t("Наведите прицел на блок"));
        return null;
    }

    public static void placeAtCrosshair() {
        BlockHitResult hit = target(MinecraftClient.getInstance());
        if (hit != null) place(hit);
    }

    public static void breakAtCrosshair() {
        BlockHitResult hit = target(MinecraftClient.getInstance());
        if (hit != null) breakAt(hit.getBlockPos());
    }

    /** Возвращает всё как было. Блоки, которые сервер уже обновил сам, не трогает. */
    public static void reset() {
        MinecraftClient mc = MinecraftClient.getInstance();
        checkWorld(mc);
        if (mc.world == null) return;
        CHANGES.forEach((pos, c) -> {
            if (mc.world.getBlockState(pos) == c.ghost())
                mc.world.setBlockState(pos, c.original(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        });
        CHANGES.clear();
        Notify.info(I18n.t("Гост-блоки сброшены"));
    }
}
