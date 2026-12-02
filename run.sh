#!/bin/sh
set -eu
mkdir -p out
find src -name '*.java' -print > sources.txt
javac -encoding UTF-8 -d out @sources.txt
rm sources.txt
java -cp out main.WebServerApp
