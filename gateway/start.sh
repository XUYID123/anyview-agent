#!/bin/bash
# author: Makonike
# date: 2022-07-19
# Filename: start.sh
nohup java -Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5000 -jar /app/gateway.jar --spring.profiles.active=develop > /data/logs.txt
