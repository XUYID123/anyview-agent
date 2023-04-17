#!/bin/bash
# author: Makonike
# date: 2022-07-19
# Filename: start.sh
# Description: 启动websocket
cd  /data
nohup java -Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5006 -Duser.timezone=Asia/Shanghai -jar /app/websocket.jar --spring.profiles.active=dev-res >> /data/logs.txt
