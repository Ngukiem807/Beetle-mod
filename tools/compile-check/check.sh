#!/bin/sh
# Biên dịch thử toàn bộ mã với thư viện GIẢ LẬP (không thay thế được build thật bằng Gradle), rồi chạy test lõi.
cd "$(dirname "$0")/../.." || exit 1
G=tools/compile-check
rm -rf $G/out $G/classes; mkdir -p $G/out $G/classes $G/classes/sim
python3 -I $G/stubs.py && python3 -I $G/stubs2.py && python3 -I $G/stubs3.py && python3 -I $G/stubs4.py || exit 1
javac --release 17 -encoding utf-8 -Xmaxerrs 200 -proc:none -d $G/classes $(find $G/out common/src/main/java forge/src/main/java fabric/src/main/java -name '*.java') || exit 1
echo "BIÊN DỊCH THỬ: sạch"
javac --release 17 -encoding utf-8 -d $G/classes/sim test/stubs/net/minecraft/nbt/*.java common/src/main/java/com/example/beetle/core/*.java test/java/SimTest.java test/java/Gd4Test.java || exit 1
java -cp $G/classes/sim SimTest > $G/classes/sim.log 2>&1; r=$?
java -cp $G/classes/sim Gd4Test >> $G/classes/sim.log 2>&1 || r=1
echo "TEST LÕI: exit=$r, đạt $(grep -c '^OK' $G/classes/sim.log) phép kiểm"
[ $r -ne 0 ] && tail -8 $G/classes/sim.log
rm -rf $G/out $G/classes; exit $r
