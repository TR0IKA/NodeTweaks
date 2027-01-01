import pathlib, re

ROOT = pathlib.Path('src/main/java/dev/nodevin/tweaks')

(ROOT / 'util/Icons.java').write_text('''package dev.nodevin.tweaks.util;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Значки предметов. В 26.x стопку можно создать только после загрузки компонентов (в мире). */
public final class Icons {
    private Icons() {}

    public static boolean ready() {
        return Items.APPLE.builtInRegistryHolder().areComponentsBound();
    }

    public static ItemStack of(Item item) {
        if (item == null || !item.builtInRegistryHolder().areComponentsBound()) return ItemStack.EMPTY;
        return new ItemStack(item);
    }

    public static String name(Item item) {
        return Component.translatable(item.getDescriptionId()).getString();
    }
}
''', encoding='utf-8')

def sub(s, old, new, name):
    if old not in s:
        raise SystemExit('нет фрагмента в ' + name + ': ' + old)
    return s.replace(old, new)

for f in ROOT.rglob('*.java'):
    if f.name == 'Icons.java':
        continue
    n = f.name
    s = f.read_text(encoding='utf-8')
    o = s
    s = re.sub(r'\bGuiGraphics\b', 'GuiGraphicsExtractor', s)
    s = s.replace('.renderItem(', '.item(').replace('.drawString(', '.text(')
    s = s.replace('public void render(GuiGraphicsExtractor g, int mouseX', 'public void extractRenderState(GuiGraphicsExtractor g, int mouseX')
    s = re.sub(r'\b(mc|minecraft)\.setScreen\(', r'\1.gui.setScreen(', s)
    s = re.sub(r'\b(mc|minecraft)\.screen\b', r'\1.gui.screen()', s)
    s = s.replace('mc.options.hideGui', 'mc.gui.hud.isHidden()')
    s = re.sub(r'\bClickType\b', 'ContainerInput', s)
    s = s.replace('handleInventoryMouseClick(', 'handleContainerInput(')
    s = s.replace('EntityType.PLAYER', 'net.minecraft.world.entity.EntityTypes.PLAYER')
    s = s.replace('Items.RED_BED', 'dev.nodevin.tweaks.util.ItemCatalog.byId("minecraft:red_bed")')
    s = re.sub(r'\b(it|i|chosen)\.getName\(\)\.getString\(\)', r'Icons.name(\1)', s)
    s = re.sub(r'\b(it|item)\.getDefaultInstance\(\)', r'Icons.of(\1)', s)
    s = re.sub(r'\bui\.item\((m|gm|p)\.icon,', r'ui.item(Icons.of(\1.icon),', s)

    if f.parent.name == 'modules':
        s = '\n'.join(
            l if 'return' in l else re.sub(r'new ItemStack\((Items\.\w+|(?:[\w.]+\.)?ItemCatalog\.byId\("[^"]+"\))\)\)?(?=\);)',
                                           lambda m: m.group(1), l)
            for l in s.split('\n'))

    if n == 'Module.java':
        s = sub(s, 'public final ItemStack icon;', 'public final net.minecraft.world.item.Item icon;', n)
        s = sub(s, 'String description, ItemStack icon)', 'String description, net.minecraft.world.item.Item icon)', n)
    if n == 'Game.java':
        s = sub(s, 'public final ItemStack icon;', 'public final Item icon;', n)
        s = sub(s, 'this.icon = new ItemStack(icon);', 'this.icon = icon;', n)
    if n == 'MainScreen.java':
        s = sub(s, 'final ItemStack icon;', 'final net.minecraft.world.item.Item icon;', n)
        s = sub(s, 'icon = new ItemStack(i);', 'icon = i;', n)
    if n == 'Pages2.java':
        s = sub(s, 'new ItemStack(Items.COOKED_CHICKEN)', 'Icons.of(Items.COOKED_CHICKEN)', n)
    if n == 'ItemCatalog.java':
        s = sub(s, 'if (foods == null) {', 'if (foods == null && !Icons.ready()) return new ArrayList<>();\n        if (foods == null) {', n)
        s = sub(s, '''        return STACKS.computeIfAbsent(id, k -> {
            Item i = byId(k);
            return i == null ? ItemStack.EMPTY : i.getDefaultInstance();
        });''', '''        ItemStack cached = STACKS.get(id);
        if (cached != null) return cached;
        ItemStack made = Icons.of(byId(id));
        if (!made.isEmpty()) STACKS.put(id, made);
        return made;''', n)
        s = s.replace('i.getDefaultInstance().has(', 'Icons.of(i).has(')
    if n == 'EntityCatalog.java':
        a = s.index('    public static ItemStack icon(String typeId) {')
        b = s.index('    public static String name(String typeId)', a)
        s = s[:a] + '''    public static ItemStack icon(String typeId) {
        ItemStack cached = ICONS.get(typeId);
        if (cached != null) return cached;
        Identifier id = Identifier.tryParse(typeId);
        if (id == null) return ItemStack.EMPTY;
        Identifier egg = Identifier.fromNamespaceAndPath(id.getNamespace(), id.getPath() + "_spawn_egg");
        if (!BuiltInRegistries.ITEM.containsKey(egg)) return ItemStack.EMPTY;
        ItemStack made = dev.nodevin.tweaks.util.Icons.of(BuiltInRegistries.ITEM.getValue(egg));
        if (!made.isEmpty()) ICONS.put(typeId, made);
        return made;
    }

''' + s[b:]
    if n == 'Notify.java':
        s = re.sub(r'displayClientMessage\(((?:[^;]|\n)*?),\s*true\);', r'sendOverlayMessage(\1);', s)
        s = re.sub(r'displayClientMessage\(((?:[^;]|\n)*?),\s*false\);', r'sendSystemMessage(\1);', s)
    if n == 'AutoShear.java':
        s = sub(s, 'mc.gameMode.interact(p, sheep, hand);',
                'mc.gameMode.interact(p, sheep, new net.minecraft.world.phys.EntityHitResult(sheep, sheep.getBoundingBox().getCenter()), hand);', n)

    if re.search(r'\bIcons\.', s) and 'package dev.nodevin.tweaks.util;' not in s:
        s = re.sub(r'^(package [^\n]+\n)', r'\1\nimport dev.nodevin.tweaks.util.Icons;', s, count=1, flags=re.M)
    if s != o:
        f.write_text(s, encoding='utf-8')
