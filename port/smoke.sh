#!/usr/bin/env bash
# Запуск настоящего клиента: мир, все модули, все страницы меню, скриншоты.
sudo apt-get update -qq && sudo apt-get install -y -qq xvfb libgl1-mesa-dri >/dev/null
timeout 900 xvfb-run -a -s "-screen 0 1280x720x24" /tmp/gradle-9.5.1/bin/gradle runClientGameTest --no-daemon --stacktrace > /tmp/log/smoke.log 2>&1
code=$?
mkdir -p /tmp/log/shots
find build/run -name '*.png' -path '*screenshots*' -exec cp {} /tmp/log/shots/ \; 2>/dev/null
echo "$code" > /tmp/log/smoke-status.txt
exit $code
