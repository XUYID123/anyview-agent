FROM maven:3.9-eclipse-temurin-8 as build

WORKDIR /app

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
COPY /exercise /app/exercise

RUN --mount=type=bind,source=pom.xml,target=pom.xml \
    --mount=type=bind,source=./basic/pom.xml,target=./basic/pom.xml \
    --mount=type=bind,source=./exam/pom.xml,target=./exam/pom.xml \
    --mount=type=bind,source=./exercise/pom.xml,target=./exercise/pom.xml \
    --mount=type=bind,source=./gateway/pom.xml,target=./gateway/pom.xml \
    --mount=type=bind,source=./gdb/pom.xml,target=./gdb/pom.xml \
    --mount=type=bind,source=./scheme/pom.xml,target=./scheme/pom.xml \
    --mount=type=bind,source=./user/pom.xml,target=./user/pom.xml \
    --mount=type=cache,target=/root/.m2 \
    mvn package -pl exercise -am -DskipTests

FROM eclipse-temurin:8-jre as runtime

COPY --from=build /app/exercise/target/exercise-1.0.jar /app/exercise.jar

COPY ./exercise/start-develop.sh /app/start.sh
# 声明服务运行在9002端口
VOLUME ["/app"]
EXPOSE 5003
EXPOSE 9003

RUN chmod +x /app/start.sh \
    && chmod +x /app/exercise.jar
# 执行命令
ENTRYPOINT ["sh", "/app/start.sh"]
