#!/bin/sh
JH=/usr/lib/jvm/java-17-openjdk-arm64
rm -rf build/cc && mkdir -p build/cc
find src -name '*.java' > build/cc/srcs.txt
$JH/bin/javac -nowarn -Xlint:none -encoding UTF-8 -source 8 -target 8 \
  -bootclasspath /root/tools/android-35/android.jar -d build/cc @build/cc/srcs.txt 2>&1 | grep -v "^Note:" | head -40
