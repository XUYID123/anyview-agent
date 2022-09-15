package com.anyview.utils.ftp;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.net.ftp.FTP;
import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.pool2.PooledObject;
import org.apache.commons.pool2.impl.DefaultPooledObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.apache.commons.pool2.PooledObjectFactory;

import java.io.IOException;
import java.util.Objects;

/**
 * ftp连接工厂，用于创建ftp连接
 * @author fzw
 * @date 2022-04-21 10:50
 */

@Slf4j
@Component
public class FtpClientFactory implements PooledObjectFactory<FTPClient> {

    /** 地址 */
    @Value("${ftp.address}")
    private String ftpAddress;

    /** 端口号 */
    @Value("${ftp.port}")
    private Integer ftpPort;

    /** 用户名 */
    @Value("${ftp.username}")
    private String ftpUsername;

    /** 密码 */
    @Value("${ftp.password}")
    private String ftpPassword;

    @Value("${ftp.encoding}")
    private String ftpEncoding;

    @Value("${ftp.basePath}")
    private String ftpBasePath;

    /**
     * 创建连接到池中
     * @return 创建ftpClient到连接池
     */
    @Override
    public PooledObject<FTPClient> makeObject() {
        //创建客户端实例
        FTPClient ftpClient = new FTPClient();
        return new DefaultPooledObject<>(ftpClient);
    }

    /**
     * 销毁连接，当连接池空闲数量达到上限时，调用销毁连接方法
     */
    @Override
    public void destroyObject(PooledObject<FTPClient> pooledObject) {
        FTPClient ftpClient = pooledObject.getObject();
        try {
            if (ftpClient.isConnected()) {
                ftpClient.logout();
            }
        } catch (IOException e) {
            log.warn("无法销毁ftp连接",e);
        } finally {
            try {
                ftpClient.disconnect();
                log.info("ftp连接已关闭");
            } catch (IOException e) {
                log.warn("无法销毁ftp连接",e);
            }
        }
    }

    /**
     * 链接状态检查
     */
    @Override
    public boolean validateObject(PooledObject<FTPClient> pooledObject) {
        FTPClient ftpClient = pooledObject.getObject();
        try {
            return ftpClient.sendNoOp();
        } catch (IOException e) {
            log.warn("warn",e);
            return false;
        }
    }
    /**
     * 初始化连接
     */
    @Override
    public void activateObject(PooledObject<FTPClient> pooledObject) throws Exception {
        FTPClient ftpClient = pooledObject.getObject();
        ftpClient.connect(ftpAddress, ftpPort);
        ftpClient.login(ftpUsername, ftpPassword);
        ftpClient.setControlEncoding(ftpEncoding);
        ftpClient.makeDirectory(ftpBasePath);
        ftpClient.changeWorkingDirectory(ftpBasePath);
        //设置上传文件类型为二进制，否则将无法打开文件
        ftpClient.setFileType(FTP.BINARY_FILE_TYPE);
        log.info("初始化连接:"+ ftpClient.getReplyString());
    }

    /**
     * 钝化连接，使链接变为可用状态
     */
    @Override
    public void passivateObject(PooledObject<FTPClient> pooledObject) {
        FTPClient ftpClient = pooledObject.getObject();
        try {
            ftpClient.changeWorkingDirectory("/");
            ftpClient.logout();
            if (ftpClient.isConnected()) {
                ftpClient.disconnect();
            }
        } catch (IOException e) {
            log.warn("无法钝化ftp连接",e);
        }
    }
}
