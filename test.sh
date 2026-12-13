#!/bin/sh
# Runs the checks in test/ on the parts of FireFrame that are plain Java (no Android needed, just a JDK).
set -e
cd "$(dirname "$0")"
rm -rf out/test; mkdir -p out/test
S=app/src/com/fireframe/home
# BusRules reads Cards, which draws with Android classes, so the compiler needs android.jar (it is not run).
AJ=$(ls "$HOME"/Android/Sdk/platforms/*/android.jar "$HOME"/Library/Android/sdk/platforms/*/android.jar 2>/dev/null | tail -1)
javac -encoding UTF-8 ${AJ:+-cp "$AJ"} -sourcepath app/src -implicit:none -d out/test $S/BusRules.java $S/Cards.java $S/Ui.java $S/Version.java $S/Wmo.java $S/L.java $S/CrashMath.java $S/Pictures.java $S/CsvList.java $S/NightMath.java $S/AztecLogic.java $S/DealersLogic.java $S/MovieMath.java $S/Banks.java $S/Prompts.java $S/Prompts2.java $S/BankNever.java $S/BankLikely.java $S/BankRather.java $S/BankTruth.java $S/BankWords.java $S/BankConfess.java test/com/fireframe/home/Tests.java
java -cp out/test com.fireframe.home.Tests
