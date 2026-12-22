#!/bin/sh
# Compiles and tests everything that does not need ANTLR (JDK 17+ only).
set -e
rm -rf out && mkdir out
java -m jdk.compiler/com.sun.tools.javac.Main -Xlint:all -d out $(find src -name '*.java' ! -name PolicyLoader.java ! -name Main.java)
java -ea -cp out agri.CoreTest
