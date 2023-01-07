# 该镜像需要依赖的基础镜像
FROM harbor.anyview.fun:442/library/openjdk8:latest AS be_gateway
# 指定维护者名称
MAINTAINER LvChengFeng 1694585033@qq.com

COPY ./gateway.jar /app/gateway.jar
COPY ./start.sh /app/start.sh
# 声明服务运行在9000端口
VOLUME ["/app"]
EXPOSE 5000
EXPOSE 9000

RUN chmod +x /app/start.sh \
    && chmod +x /app/gateway.jar \
RUN echo 222.200.96.74 anyview.gdut.edu.cn >> /etc/hosts
# 执行命令
ENTRYPOINT ["sh", "/app/start.sh"]
