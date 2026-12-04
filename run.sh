#!/usr/bin/env bash
echo "=================================================================="
echo " Starting Shreya Hospital Redesigned Web Server (Java)"
echo "=================================================================="

mkdir -p bin
javac -encoding UTF-8 -d bin src/com/shreya/hospital/util/*.java src/com/shreya/hospital/model/*.java src/com/shreya/hospital/handler/*.java src/com/shreya/hospital/*.java

if [ $? -eq 0 ]; then
    echo "Server running at: http://localhost:8080/"
    echo "Staff Admin Portal: http://localhost:8080/admin"
    java -cp bin com.shreya.hospital.HospitalServer 8080 web
else
    echo "Compilation failed."
fi
