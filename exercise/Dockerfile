# 该镜像需要依赖的基础镜像
FROM openjdk:8-jdk-alpine AS be_exercise
# 指定维护者名称
MAINTAINER LvChengFeng 1694585033@qq.com
# 将targer目录下的jar包复制到docker容器/home/springboot目录下面目录下面
ADD ./exercise.jar /app/exercise.jar
# 声明服务运行在9003端口
VOLUME ["/app"]
EXPOSE 5003
EXPOSE 9003
# 执行命令
CMD ["nohup","java","-Xdebug","-Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5003","-jar","/app/exercise.jar","--spring.profiles.active=develop", "> logs.txt 2>&1 &"]
