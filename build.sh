#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p out
find out -type f -name "*.class" -delete
find actions gui logic shapes -name '*.java' | sort > out/sources.txt
javac --release 17 -encoding UTF-8 -d out @out/sources.txt
