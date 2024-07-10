FROM maven:3.9-eclipse-temurin-8 as build

WORKDIR /app

# 安装 gdb 需要的依赖
RUN apt-get update \
    && apt-get install -y \
    seccomp gdb gcc g++ \
    && apt-get clean


# 给 maven 配置阿里云镜像
RUN --mount=type=cache,target=/root/.m2 \
    mkdir -p /root/.m2 \
    && echo "<settings>\
    <mirrors>\
    <mirror>\
#    <id>gdutnic</id>\
#    <name>gdutnic maven</name>\
#    <url>http://mirrors.gdut.edu.cn/nexus/repository/maven-public/</url>\
#    <mirrorOf>central</mirrorOf>\
#    </mirror>\
#   <mirror>\
    <id>alimaven</id>\
    <mirrorOf>central</mirrorOf>\
    <name>aliyun maven</name>\
    <url>https://maven.aliyun.com/repository/public</url>\
    </mirror>\
    </mirrors>\
    </settings>" > /root/.m2/settings.xml

COPY /basic /app/basic
COPY /gdb /app/gdb

RUN --mount=type=bind,source=pom.xml,target=pom.xml \
    --mount=type=bind,source=./basic/pom.xml,target=./basic/pom.xml \
    --mount=type=bind,source=./exam/pom.xml,target=./exam/pom.xml \
    --mount=type=bind,source=./exercise/pom.xml,target=./exercise/pom.xml \
    --mount=type=bind,source=./gateway/pom.xml,target=./gateway/pom.xml \
    --mount=type=bind,source=./gdb/pom.xml,target=./gdb/pom.xml \
    --mount=type=bind,source=./scheme/pom.xml,target=./scheme/pom.xml \
    --mount=type=bind,source=./user/pom.xml,target=./user/pom.xml \
    --mount=type=cache,target=/root/.m2 \
    mvn package -pl gdb -am -DskipTests

FROM eclipse-temurin:8-jre as runtime

COPY --from=build /app/gdb/target/gdb-1.0.jar /app/gdb.jar

COPY ./gdb/start-develop.sh /app/start.sh

RUN mkdir -p /app \
    && mv -f /etc/localtime /etc/localtime_bak \
    && cp /usr/share/zoneinfo/Asia/Shanghai /etc/localtime \
    && echo "Asia/Shanghai" > /etc/timezone

# 声明服务运行在9005端口
VOLUME ["/app"]
EXPOSE 9005
EXPOSE 5005

RUN chmod +x /app/start.sh \
    && chmod +x /app/gdb.jar
# 执行命令
ENTRYPOINT ["sh", "/app/start.sh"]
