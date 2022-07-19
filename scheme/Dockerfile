# 该镜像需要依赖的基础镜像
FROM harbor.anyview.fun:442/library/openjdk8:latest AS be_scheme
# 指定维护者名称
MAINTAINER LvChengFeng 1694585033@qq.com

RUN apk add tzdata \
    && cp /usr/share/zoneinfo/Asia/Shanghai /etc/localtime \
    && echo "Asia/Shanghai" > /etc/timezone \
    && apk del tzdata

ADD ./scheme.jar /app/scheme.jar
COPY ./start.sh /app/start.sh
# 声明服务运行在9002端口
VOLUME ["/app"]
EXPOSE 5004
EXPOSE 9004

RUN chmod +x /app/start.sh \
    && chmod +x /app/scheme.jar
# 执行命令
ENTRYPOINT ["sh", "/app/start.sh"]
