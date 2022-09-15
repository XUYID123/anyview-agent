package com.anyview.utils.ftp;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.pool2.impl.GenericObjectPool;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import org.springframework.core.env.Environment;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * FTP连接池
 * @author fzw
 * @date 2022-04-23 13:18
 */

@Slf4j
@Component
public class FtpPool {

    private final GenericObjectPool<FTPClient> internalPool;

    /**
     * 初始化连接池
     */
    public FtpPool(@Autowired FtpClientFactory ftpClientFactory, @Autowired Environment environment){
        int maxTotal = Integer.parseInt(Objects.requireNonNull(environment.getProperty("ftpPool.maxTotal")));
        int minIdle = Integer.parseInt(Objects.requireNonNull(environment.getProperty("ftpPool.minIdle")));
        int maxIdle = Integer.parseInt(Objects.requireNonNull(environment.getProperty("ftpPool.maxIdle")));
        int maxWaitMillis = Integer.parseInt(Objects.requireNonNull(environment.getProperty("ftpPool.maxWaitMillis")));
        GenericObjectPoolConfig poolConfig = new GenericObjectPoolConfig();
        poolConfig.setMaxTotal(maxTotal);
        poolConfig.setMinIdle(minIdle);
        poolConfig.setMaxIdle(maxIdle);
        poolConfig.setMaxWaitMillis(maxWaitMillis);
        this.internalPool = new GenericObjectPool<FTPClient>(ftpClientFactory,poolConfig);
    }

    /**
     * 从连接池中取连接
     */
    FTPClient getFtpClient() {
        try {
            return internalPool.borrowObject();
        } catch (Exception e) {
            log.warn("warn",e);
            return null;
        }
    }

    /**
     * 将链接归还到连接池
     */
    void returnFtpClient(FTPClient ftpClient) {
        try {
            internalPool.returnObject(ftpClient);
        } catch (Exception e) {
            log.warn("warn",e);
        }
    }
    /**
     * 销毁池子
     */
    void destroy() {
        try {
            internalPool.close();
        } catch (Exception e) {
            log.warn("warn",e);
        }
    }
}