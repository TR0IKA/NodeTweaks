#!/usr/bin/env bash
# Порт на 26.2: перевод имён, сборка, лог в ветку build-log-26.2, релиз.
set -eo pipefail
git config user.name "github-actions"
git config user.email "actions@users.noreply.github.com"

save() { git add -A; git commit -m "$1" || true; git push; }

fetch_gradle() {
  [ -x "/tmp/gradle-$1/bin/gradle" ] && return
  curl -sSfL "https://services.gradle.org/distributions/gradle-$1-bin.zip" -o "/tmp/g$1.zip"
  unzip -q "/tmp/g$1.zip" -d /tmp
}

if [ -f port/migrate ]; then
  fetch_gradle 9.2.1
  JAVA_HOME="$JAVA_HOME_21_X64" /tmp/gradle-9.2.1/bin/gradle migrateMappings --mappings "net.minecraft:mappings:1.21.11" --no-daemon --stacktrace
  cp -r remappedSrc/. src/main/java/
  rm -rf remappedSrc .gradle build
  cp port/build.gradle build.gradle
  cp port/gradle.properties gradle.properties
  sed -i 's/"minecraft": "~1.21.11"/"minecraft": "~26.2"/; s/"java": ">=21"/"java": ">=25"/; s/"fabricloader": ">=0.18.0"/"fabricloader": ">=0.19.0"/' src/main/resources/fabric.mod.json
  rm port/migrate port/build.gradle port/gradle.properties
  save "26.2: Mojang names and build setup"
fi

if [ -f apply_update.py ]; then
  python3 apply_update.py
  rm apply_update.py
  save "26.2: source changes"
fi

export JAVA_HOME="$JAVA_HOME_25_X64"
fetch_gradle 9.5.1
G=/tmp/gradle-9.5.1/bin/gradle
mkdir -p /tmp/log
set +e
$G build --no-daemon --stacktrace > /tmp/log/build.log 2>&1
code=$?
set -e
git rev-parse HEAD > /tmp/log/commit.txt
echo "$code" > /tmp/log/status.txt

# Список классов и сигнатуры тех, что использует мод: по ним исправляются ошибки
CP=$($G -q printCp --no-daemon 2>/dev/null | grep '^CP=' | cut -c4- || true)
if [ -n "$CP" ]; then
  for j in $(echo "$CP" | tr ':' ' '); do unzip -Z1 "$j" 2>/dev/null | grep '\.class$' || true; done | grep -E '^(net/minecraft|com/mojang/blaze3d|net/fabricmc/fabric/api)' | sed 's/\.class$//' | tr '/' '.' | sort -u > /tmp/log/classes.txt || true
  { grep -rhoE '^import net\.(minecraft|fabricmc)[A-Za-z0-9_.]+' src/main/java | awk '{print $NF}'; cat port/javap.txt; } | sort -u > /tmp/want.txt
  : > /tmp/log/javap.txt
  while read -r c; do
    [ -z "$c" ] && continue
    n=$(awk -F. '{s=$1; up=($1 ~ /^[A-Z]/); for(i=2;i<=NF;i++){ if(up) s=s"$"$i; else { s=s"."$i; if($i ~ /^[A-Z]/) up=1 } } print s}' <<< "$c")
    "$JAVA_HOME/bin/javap" -cp "$CP" "$n" >> /tmp/log/javap.txt 2>&1 || true
  done < /tmp/want.txt
fi

( cd /tmp/log && git init -q && git add -A && git -c user.name=ci -c user.email=ci@local commit -qm log &&
  git push -qf "https://x-access-token:${GH_TOKEN}@github.com/${GITHUB_REPOSITORY}" HEAD:refs/heads/build-log-26.2 )

[ "$code" = 0 ] || exit "$code"
if [ -f port/release ]; then bash port/release.sh; fi
