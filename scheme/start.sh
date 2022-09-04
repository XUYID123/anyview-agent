#!/bin/bash
# author: Makonike
# date: 2022-07-19
# Filename: start.sh
nohup java -Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5004 -Duser.timezone=Asia/Shanghai -jar /app/scheme.jar --spring.profiles.active=develop >> /datalogs.txt
