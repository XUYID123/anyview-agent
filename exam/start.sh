#!/bin/bash
# author: Makonike
# date: 2022-07-19
# Filename: start.sh
# Description: 启动exam
cd  /data
nohup java -Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5002 -Duser.timezone=Asia/Shanghai -jar /app/exam.jar --spring.profiles.active=develop >> /data/logs.txt
