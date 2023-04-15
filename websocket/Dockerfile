# 该镜像需要依赖的基础镜像
FROM harbor.anyview.fun:442/library/openjdk8:latest AS be_websocket
# 指定维护者名称
MAINTAINER LvChengFeng 1694585033@qq.com

COPY ./websocket.jar /app/websocket.jar
COPY ./start.sh /app/start.sh
# 声明服务运行在9006端口
VOLUME ["/app"]
EXPOSE 5006
EXPOSE 9006

RUN chmod +x /app/start.sh \
    && chmod +x /app/websocket.jar
# 执行命令
ENTRYPOINT ["sh", "/app/start.sh"]
