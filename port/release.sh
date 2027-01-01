#!/usr/bin/env bash
# Добавляет сборку для 26.2 в релиз той же версии и подписывает, какой файл для какой игры.
set -eo pipefail
V=$(grep '^mod_version' gradle.properties | cut -d= -f2 | tr -d ' \r')
JAR="build/libs/nodetweaks-$V-mc26.2.jar"
gh release upload "v$V" "$JAR" --clobber

OLD=$(gh api "repos/$GITHUB_REPOSITORY/releases/tags/v$V" --jq ".assets[] | select(.name==\"nodetweaks-$V.jar\") | .id")
if [ -n "$OLD" ]; then
  gh api -X PATCH "repos/$GITHUB_REPOSITORY/releases/assets/$OLD" -f name="nodetweaks-$V-mc1.21.11.jar" >/dev/null
fi

gh release view "v$V" --json body --jq .body > /tmp/old.md
if ! grep -q "nodetweaks-$V-mc26.2.jar" /tmp/old.md; then
  {
    echo "| Minecraft | Файл / File | Java |"
    echo "|---|---|---|"
    echo "| **1.21.11** | \`nodetweaks-$V-mc1.21.11.jar\` | 21 |"
    echo "| **26.2** | \`nodetweaks-$V-mc26.2.jar\` | 25 |"
    echo
    cat /tmp/old.md
  } > /tmp/new.md
  gh release edit "v$V" --title "NodeTweaks $V (Minecraft 1.21.11 / 26.2)" --notes-file /tmp/new.md
fi
