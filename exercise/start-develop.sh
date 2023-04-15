#!/bin/bash
# author: Makonike
# date: 2022-07-19
# Filename: start.sh
# Description: 启动exercise
cd  /data
nohup java -Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5003 -Duser.timezone=Asia/Shanghai -jar /app/exercise.jar --spring.profiles.active=develop >> /data/logs.txt
