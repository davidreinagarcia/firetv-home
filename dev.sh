#!/bin/sh
# Dev loop on Windows: build, install to the running emulator, restart FireFrame, screenshot.
cd "$(dirname "$0")"
export JAVA_HOME="/c/Users/MSI Pulse/Android/jdk/jdk-17.0.21.1+2"
ADB="/c/Users/MSI Pulse/Android/Sdk/platform-tools/adb.exe"
sh build-win.sh | tail -1 && "$ADB" install -r out/fireframe.apk | tail -1 \
 && "$ADB" shell am force-stop com.fireframe.home && "$ADB" shell am start -n com.fireframe.home/.MainActivity >/dev/null \
 && sleep 3 && "$ADB" exec-out screencap -p > out/shot.png && echo "out/shot.png"
