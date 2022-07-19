#!/bin/bash
# author: Makonike
# date: 2022-07-19
# Filename: start.sh
# Description: 启动exam
nohup java -Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5003 -jar /app/exercise.jar --spring.profiles.active=develop > logs.txt 2>&1 &
