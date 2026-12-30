import re

def edit(f, pattern, new):
    s = open(f, encoding='utf-8').read()
    s, n = re.subn(pattern, lambda m: new(m), s, count=1, flags=re.M)
    assert n == 1, (f, pattern)
    open(f, 'w', encoding='utf-8', newline='').write(s)

def after(f, pattern, text):
    edit(f, pattern, lambda m: m.group(0) + text)

def before(f, pattern, text):
    edit(f, pattern, lambda m: text + m.group(0))

def swap(f, old, new):
    edit(f, re.escape(old), lambda m: new)

J = 'src/main/java/dev/nodevin/tweaks/'
after(J + 'modules/ModuleManager.java', r'^.*new AutoShear\(\)\);\n', '        MODULES.add(new AutoVault());\n')

S = J + 'config/Settings.java'
swap(S, '"automace", "armorhud"', '"autovault", "automace", "armorhud"')
after(S, r'^.*public String plantItem = "";\n', '        public String vaultItem = "minecraft:heavy_core";\n')
after(S, r'^.*tweaks\.plantItem == null.*\n', '        if (tweaks.vaultItem == null) tweaks.vaultItem = "minecraft:heavy_core";\n')

M = J + 'gui/MainScreen.java'
swap(M, '"autoshear" -> Page.FARM', '"autoshear", "autovault" -> Page.FARM')
after(M, r'^.*case "antiidle" -> 1;\n', '            case "autovault" -> 3;\n')

P = J + 'gui/Pages2.java'
after(P, r'^import dev\.nodevin\.tweaks\.modules\.AutoPlant;\n',
      'import net.minecraft.item.Item;\nimport dev.nodevin.tweaks.modules.AutoVault;\n')
swap(P, 'I18n.t("Рыбалка и клики")}', 'I18n.t("Рыбалка и клики"), I18n.t("Сейфы")}')
swap(P, '} else {\n            ClickCfg ck', '} else if (s.tab == 2) {\n            ClickCfg ck')
after(P, r'^.*Клёв определяется.*\n', '        } else {\n            vault(ui);\n')
before(P, r'^    // -+ ANTI-AFK', '''    private static void vault(Ui ui) {
        TweakCfg t = cfg().tweaks;
        module(ui, "autovault");
        ui.hint(I18n.t("Смотрите на сейф: когда он покажет выбранный предмет, мод вставит ключ. Ключ берётся из рук или хотбара."));
        ui.note(I18n.t("В обычной игре показанный предмет не влияет на награду. Шанс получить его не растёт, а ключ тратится."));
        ui.title(I18n.t("Какой предмет ждать"));
        ui.flowBegin();
        for (String id : AutoVault.ITEMS) {
            Item item = ItemCatalog.byId(id);
            if (item == null) continue;
            R c = ui.flow(22, 22);
            boolean on = id.equals(t.vaultItem);
            if (ui.tapped(c) && !on) {
                t.vaultItem = id;
                ConfigManager.markDirty();
                on = true;
            }
            ui.buttonBox(c, ui.hovered(c), on);
            ui.item(item.getDefaultStack(), c.x + 3, c.y + 3);
        }
        ui.flowEnd();
        Item chosen = ItemCatalog.byId(t.vaultItem);
        if (chosen != null) ui.hint(I18n.t("Выбрано:") + " " + chosen.getName().getString());
        ui.hint(I18n.t("Зачарованные книги не различаются по зачарованию."));
    }

''')

rows = [
    ('Сейфы', 'Vaults'),
    ('Вставляет ключ, когда сейф показывает выбранный предмет', 'Inserts a key when the vault shows the chosen item'),
    ('Смотрите на сейф: когда он покажет выбранный предмет, мод вставит ключ. Ключ берётся из рук или хотбара.', 'Look at a vault: when it shows the chosen item, the mod inserts a key. The key is taken from your hands or hotbar.'),
    ('В обычной игре показанный предмет не влияет на награду. Шанс получить его не растёт, а ключ тратится.', 'In vanilla the shown item does not affect the reward. Your odds do not improve, and the key is used up.'),
    ('Какой предмет ждать', 'Item to wait for'),
    ('Выбрано:', 'Selected:'),
    ('Зачарованные книги не различаются по зачарованию.', 'Enchanted books are not told apart by enchantment.'),
]
with open('src/main/resources/assets/nodetweaks/lang/en.tsv', 'a', encoding='utf-8') as out:
    out.write(''.join(a + '\t' + b + '\n' for a, b in rows))

swap('gradle.properties', 'mod_version=3.3.0', 'mod_version=3.4.0')
swap('src/main/resources/fabric.mod.json', '"Claude Sonnet 5.5" ]', '"Claude Sonnet 5.5", "Claude Sonnet 5.6" ]')

AUTHORS = '- Troika\n- Claude Sonnet 5.5\n- Claude Sonnet 5.6\n\n'
for f, ver, old, new, head, lic in [
    ('README.md', '**Version:** 3.4.0', r'^- Enabled/disabled module states.*\n',
     '- Enabled modules are remembered and restored after you join a world. This can be turned off in the settings.\n'
     '- **Auto Vault** inserts a trial key when the vault under your crosshair displays the item you chose. Ominous vaults use an ominous key. In vanilla the displayed item is cosmetic and does not change the reward or your odds; this only matters on servers that hand out the displayed item.\n',
     '## Authors', r'^## License\n'),
    ('README.ru.md', '**Версия:** 3.4.0', r'^- Состояния включения и выключения.*\n',
     '- Включённые модули запоминаются и восстанавливаются после входа в мир. Это можно отключить в настройках.\n'
     '- **Auto Vault** вставляет ключ испытаний, когда сейф под прицелом показывает выбранный предмет. Для зловещего сейфа берётся зловещий ключ. В обычной игре показанный предмет — только картинка: награду и шансы он не меняет. Смысл есть лишь на серверах, которые выдают именно показанное.\n',
     '## Авторы', r'^## Лицензия\n')]:
    after(f, r'^# NodeTweaks\n\n', ver + '\n\n')
    swap(f, 'Auto Use, Auto Fish |', 'Auto Use, Auto Fish, Auto Vault |')
    edit(f, old, lambda m: new)
    before(f, lic, head + '\n\n' + AUTHORS)
