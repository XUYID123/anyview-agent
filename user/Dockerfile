# 该镜像需要依赖的基础镜像
FROM harbor.anyview.fun:442/library/openjdk8:latest AS be_user
# 指定维护者名称
MAINTAINER LvChengFeng 1694585033@qq.com

COPY ./user.jar /app/user.jar
COPY ./start.sh /app/start.sh
# 声明服务运行在9002端口
VOLUME ["/app"]
EXPOSE 5001
EXPOSE 9001

RUN chmod +x /app/start.sh \
    && chmod +x /app/user.jar \
RUN echo 222.200.96.74 anyview.gdut.edu.cn >> /etc/hosts
# 执行命令
ENTRYPOINT ["sh", "/app/start.sh"]
