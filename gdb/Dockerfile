FROM harbor.anyview.fun:442/library/openjdk8:latest AS be_gdb
# 指定维护者名称
MAINTAINER LvChengFeng 1694585033@qq.com
# 创建工作目录，修改alpine源为中科大的源，安装必要工具
RUN mkdir -p /app \
  && sed -i 's/dl-cdn.alpinelinux.org/mirrors.ustc.edu.cn/g' /etc/apk/repositories \
  && apk update \
  && apk upgrade \
  && apk add ca-certificates && update-ca-certificates \
  && apk add --update tzdata \
  && apk add gcc gdb g++ make libffi-dev openssl-dev libtool openssh-server rsync zip \
  && rm -rf /var/cache/apk/* \
  && rm -rf /var/lib/apt/lists/*

COPY ./gdb.jar /app/gdb.jar
COPY ./start.sh /app/start.sh
# 声明服务运行在9005端口
VOLUME ["/app"]
EXPOSE 9005
EXPOSE 5005

RUN chmod +x /app/start.sh \
    && chmod +x /app/gdb.jar
# 执行命令
ENTRYPOINT ["sh", "/app/start.sh"]
