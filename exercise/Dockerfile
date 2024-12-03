FROM git.dsvision.net/anyview/maven:3.9-eclipse-temurin-8 as build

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
    --mount=type=bind,source=./test/pom.xml,target=./test/pom.xml \
    --mount=type=cache,target=/root/.m2 \
    mvn package -pl exercise -am -DskipTests

RUN mkdir -p /layers && \
    cp /app/exercise/target/exercise-1.0-SNAPSHOT.jar /layers/app.jar && \
    cd /layers && \
    java -Djarmode=layertools -jar /layers/app.jar extract

FROM git.dsvision.net/anyview/eclipse-temurin:8-jre as runtime

WORKDIR /app

COPY --from=build /layers/dependencies/ .
COPY --from=build /layers/snapshot-dependencies/ .
COPY --from=build /layers/spring-boot-loader/ .
COPY --from=build /layers/application/ .

# 声明服务运行在9002端口
EXPOSE 5003
EXPOSE 9003

# 执行命令
ENTRYPOINT ["java", "-Xdebug", "-Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5003", "-Duser.timezone=Asia/Shanghai", "org.springframework.boot.loader.JarLauncher"]
