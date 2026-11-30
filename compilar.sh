#!/bin/bash
mkdir -p bin
javac -encoding UTF-8 -d bin $(find src -name "*.java") && echo "Compilado com sucesso."
