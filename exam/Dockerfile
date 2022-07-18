# 该镜像需要依赖的基础镜像
FROM openjdk:8-jdk-alpine AS be_exam
# 指定维护者名称
MAINTAINER LvChengFeng 1694585033@qq.com
# 将targer目录下的jar包复制到docker容器/home/springboot目录下面目录下面
ADD ./exam.jar /home/springboot/exam.jar
# 声明服务运行在9002端口
EXPOSE 9002
# 执行命令
CMD ["java","-jar","/home/springboot/exam.jar", "-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=5005","--spring.profiles.active="]