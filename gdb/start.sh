#!/bin/bash
# author: Makonike
# date: 2022-07-19
# Filename: start.sh
nohup java -Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5005 -Duser.timezone=Asia/Shanghai -jar /app/gdb.jar -Dfile.encoding=utf-8 --spring.profiles.active=develop >> /data/logs.txt
