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

RUN mkdir -p /layers && \
    cp /app/gdb/target/gdb-1.0-SNAPSHOT.jar /layers/app.jar && \
    cd /layers && \
    java -Djarmode=layertools -jar /layers/app.jar extract

FROM eclipse-temurin:8-jre as runtime

# 换源
RUN cat > /etc/apt/sources.list <<EOF
# 默认注释了源码镜像以提高 apt update 速度，如有需要可自行取消注释
deb https://mirrors.tuna.tsinghua.edu.cn/ubuntu/ jammy main restricted universe multiverse
# deb-src https://mirrors.tuna.tsinghua.edu.cn/ubuntu/ jammy main restricted universe multiverse
deb https://mirrors.tuna.tsinghua.edu.cn/ubuntu/ jammy-updates main restricted universe multiverse
# deb-src https://mirrors.tuna.tsinghua.edu.cn/ubuntu/ jammy-updates main restricted universe multiverse
deb https://mirrors.tuna.tsinghua.edu.cn/ubuntu/ jammy-backports main restricted universe multiverse
# deb-src https://mirrors.tuna.tsinghua.edu.cn/ubuntu/ jammy-backports main restricted universe multiverse

# 以下安全更新软件源包含了官方源与镜像站配置，如有需要可自行修改注释切换
deb https://mirrors.tuna.tsinghua.edu.cn/ubuntu/ jammy-security main restricted universe multiverse
# deb-src https://mirrors.tuna.tsinghua.edu.cn/ubuntu/ jammy-security main restricted universe multiverse
EOF

# 安装 gdb 需要的依赖
RUN apt-get update \
    && apt-get install -y \
    libseccomp-dev seccomp gdb gcc g++ \
    && apt-get clean

RUN mkdir -p /app \
    && mv -f /etc/localtime /etc/localtime_bak \
    && cp /usr/share/zoneinfo/Asia/Shanghai /etc/localtime \
    && echo "Asia/Shanghai" > /etc/timezone

RUN --mount=type=bind,source=./gdb/init_seccomp.cpp,target=/init_seccomp.cpp \
    gcc -shared -fPIC -o /init_seccomp.so /init_seccomp.cpp
# COPY ./gdb/init_seccomp.so /init_seccomp.so

COPY --from=build /layers/dependencies/ .
COPY --from=build /layers/snapshot-dependencies/ .
COPY --from=build /layers/spring-boot-loader/ .
COPY --from=build /layers/application/ .

# 声明服务运行在9005端口
VOLUME ["/app"]
EXPOSE 9005
EXPOSE 5005

# 执行命令
ENTRYPOINT ["java", "-Xdebug", "-Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5005", "-Dfile.encoding=UTF-8", "-Duser.timezone=Asia/Shanghai", "org.springframework.boot.loader.JarLauncher"]