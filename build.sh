#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p out
find out -type f -name "*.class" -delete
find . -name '*.java' -not -path './out/*' | sort > out/sources.txt
java com.sun.tools.javac.Main -source 17 -target 17 -Xlint:-options -encoding UTF-8 -d out @out/sources.txt
java -Djava.awt.headless=true -cp out tests.AllTests
