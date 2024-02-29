FROM anyview.gdut.edu.cn/mirror-git/lib/centos_jdk1.8_gdb:latest AS be_gdb
# 指定维护者名称
MAINTAINER LvChengFeng 1694585033@qq.com
# 创建工作目录，修改alpine源为中科大的源，安装必要工具
RUN mkdir -p /app \
    && mv -f /etc/localtime /etc/localtime_bak \
    && cp /usr/share/zoneinfo/Asia/Shanghai /etc/localtime \
    && echo "Asia/Shanghai" > /etc/timezone

COPY ./gdb.jar /app/gdb.jar
#COPY ./CentOS-Linux-Debuginfo.repo /etc/yum.repos.d
COPY ./start.sh /app/start.sh

#在docker中安装seccomp
#COPY init_seccomp.cpp /
#RUN sudo yum install -y libseccomp-devel
#RUN gcc -shared -fPIC -o init_seccomp.so init_seccomp.cpp


#RUN yum debuginfo-install glibc-2.28-164.el8.x86_64 -y \
#    && yum debuginfo-install libgcc-8.5.0-4.el8_5.x86_64 libstdc++-8.5.0-4.el8_5.x86_64 -y

# 声明服务运行在9005端口
VOLUME ["/app"]
EXPOSE 9005
EXPOSE 5005

RUN chmod +x /app/start.sh \
    && chmod +x /app/gdb.jar
# 执行命令
ENTRYPOINT ["sh", "/app/start.sh"]
