FROM openjdk:8-jdk-alpine AS be_gdb_test
# 指定维护者名称
MAINTAINER LvChengFeng 1694585033@qq.com
# 创建工作目录，修改alpine源为中科大的源，安装必要工具
RUN mkdir -p /var/my_anyview1 \
  && sed -i 's/dl-cdn.alpinelinux.org/mirrors.ustc.edu.cn/g' /etc/apk/repositories \
  && apk update \
  && apk upgrade \
  && apk add ca-certificates && update-ca-certificates \
  && apk add --update tzdata \
  && apk add gcc gdb g++ make libffi-dev openssl-dev libtool openssh-server rsync zip \
  && rm -rf /var/cache/apk/* \
  && rm -rf /var/lib/apt/lists/*

# 将targer目录下的jar包复制到docker容器/home/springboot目录下面目录下面
ADD ./gdb.jar /var/my_anyview1/gdb.jar
# 声明服务运行在9005端口
VOLUME ["/var/my_anyview1"]
EXPOSE 9005
EXPOSE 5005
# 执行命令
CMD ["java","-Xdebug","-Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5005","-jar","/var/my_anyview1/gdb.jar","--spring.profiles.active=develop"]