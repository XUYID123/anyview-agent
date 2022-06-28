package com.anyview.utils.ftp;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.net.ftp.FTP;
import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPReply;
import org.apache.commons.pool2.BasePooledObjectFactory;
import org.apache.commons.pool2.PooledObject;
import org.apache.commons.pool2.impl.DefaultPooledObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.util.Objects;

/**
 * ftp连接工厂，用于创建ftp连接
 * @author fzw
 * @date 2022-04-21 10:50
 */

@Slf4j
@Component
public class FtpClientFactory extends BasePooledObjectFactory<FTPClient> {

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
    public FTPClient create() {
        //创建客户端实例
        FTPClient ftpClient = new FTPClient();
        try {
            ftpClient.connect(ftpAddress, ftpPort);
            int reply = ftpClient.getReplyCode();
            if (!FTPReply.isPositiveCompletion(reply)) {
                ftpClient.disconnect();
                log.warn("FTPServer refused connection");
                return null;
            }
            boolean result = ftpClient.login(ftpUsername, ftpPassword);
            if (!result) {
                log.warn("FTPClient 登录失败 username="+ftpUsername+"; password=" + ftpPassword);
            }
            if (Objects.nonNull(ftpBasePath) && !"".equals(ftpBasePath)) {
                ftpClient.makeDirectory(ftpBasePath);
            }
            ftpClient.changeWorkingDirectory(ftpBasePath);
            ftpClient.setControlEncoding(ftpEncoding);
            ftpClient.setFileType(FTP.BINARY_FILE_TYPE);
            ftpClient.setBufferSize(1024);
            //开启被动模式
            ftpClient.enterLocalPassiveMode();
        } catch (IOException e) {
            log.warn("ftp获取连接时出错",e);
        }
        //答应状态
        log.info("创建连接:"+ ftpClient.getReplyString());
        return ftpClient;
    }


    /**
     * 封装对象放入池中
     */
    @Override
    public PooledObject<FTPClient> wrap(FTPClient ftpClient) {
        return new DefaultPooledObject<>(ftpClient);
    }

    /**
     * 销毁连接，当连接池空闲数量达到上限时，调用销毁连接方法
     */
    @Override
    public void destroyObject(PooledObject<FTPClient> pooledObject)  {
        FTPClient ftpClient = pooledObject.getObject();
        try {
            if (ftpClient != null && ftpClient.isConnected()) {
                ftpClient.logout();
            }
        } catch (IOException e) {
            log.warn("ftpwarn",e);
        } finally {
            try {
                if (ftpClient != null && ftpClient.isConnected()) {
                    ftpClient.disconnect();
                }
            } catch (IOException io) {
                log.warn("无法销毁ftp连接",io);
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
            log.error("验证FtpClient对象错误: ",e);
        }
        return false;
    }

}
