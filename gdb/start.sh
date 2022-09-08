#!/bin/bash
# author: Makonike
# date: 2022-07-19
# Filename: start.sh
cd  /data
nohup java -Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5005 -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai -jar /app/gdb.jar --spring.profiles.active=develop >> /data/logs.txt
