#!/bin/bash
# author: Makonike
# date: 2022-07-19
# Filename: start.sh
nohup java -Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5001 -Duser.timezone=Asia/Shanghai -jar /app/user.jar --spring.profiles.active=develop >> /data/logs.txt
