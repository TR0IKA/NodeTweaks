import pathlib

TEXT = {
    'README.md': ('Make sure you download the Fabric versions for Minecraft 1.21.11.',
                  'This branch is the Minecraft **26.2** version. For Minecraft **1.21.11** use the `mc1.21.11` file from [Releases](https://github.com/TR0IKA/NodeTweaks/releases).',
                  'Make sure you download the Fabric versions for Minecraft 26.2.'),
    'README.ru.md': ('Скачивайте именно сборки Fabric для Minecraft 1.21.11.',
                     'Эта ветка — версия для Minecraft **26.2**. Для Minecraft **1.21.11** берите файл `mc1.21.11` в [релизах](https://github.com/TR0IKA/NodeTweaks/releases).',
                     'Скачивайте именно сборки Fabric для Minecraft 26.2.'),
}
for name, (old, note, new) in TEXT.items():
    p = pathlib.Path(name)
    s = p.read_text(encoding='utf-8')
    for a, b in [(old, new + '\n\n' + note),
                 ('Minecraft Java Edition 1.21.11](', 'Minecraft Java Edition 26.2]('),
                 ('Fabric Loader 0.18.0+', 'Fabric Loader 0.19.0+'),
                 ('Fabric API 0.139.4+1.21.11', 'Fabric API 0.161.1+26.2'),
                 ('Java 21+](https://adoptium.net/temurin/releases/?version=21)', 'Java 25+](https://adoptium.net/temurin/releases/?version=25)'),
                 ('Mod Menu 17.0.1+', 'Mod Menu 20.0.3+')]:
        s = s.replace(a, b)
    p.write_text(s, encoding='utf-8')
