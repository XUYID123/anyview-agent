package com.anyview.utils.ftp;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.net.ftp.FTPClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * 文件服务器相关工具
 * @author fzw
 * @date 2022-04-21 10:50
 */

@Slf4j
@Component
public class FtpUtil {

    @Autowired
    private FtpPool ftpPool;

    @Value("${ftp.basePath}")
    private String ftpBasePath;

    /**
     * 上传文件
     * 上传目录规则为配置文件中basePath + path目录
     * 注意要path统一写 /yourPath 这样，而不是 youPath
     * 配置里 basePath写成 /path 不要写成 path/ 或 /path/
     * @param fileName 要存储的文件名称为
     * @param inputStream 输入流
     */
    public void uploadFile(String fileName,String path, InputStream inputStream) {
        FTPClient ftpClient = ftpPool.getFtpClient();
        try {
            //创建文件夹
            ftpClient.makeDirectory(ftpBasePath+path);
            //存储文件
            ftpClient.changeWorkingDirectory(ftpBasePath+path);
            //改为被动模式
            ftpClient.enterLocalPassiveMode();
            ftpClient.storeFile(fileName,inputStream);
            ftpClient.enterLocalActiveMode();
            log.info("上传文件：" + ftpClient.getReplyString());
        } catch (IOException e) {
            log.warn("fileWarn",e);
        }finally {
            ftpPool.returnFtpClient(ftpClient);
        }
    }

    /**
     * 读取文件
     */
    public void downLoad(String fileName, String path, OutputStream outputStream) {
        FTPClient ftpClient = ftpPool.getFtpClient();
        //改变目录
        try {
            ftpClient.changeWorkingDirectory(ftpBasePath+path);
            //改为被动模式
            ftpClient.enterLocalPassiveMode();
            ftpClient.retrieveFile(fileName,outputStream);
            log.info("读取文件：" + ftpClient.getReplyString());
        } catch (IOException e) {
            log.warn("fileWarn",e);
        }finally {
            ftpPool.returnFtpClient(ftpClient);
        }
    }

    /**
     * 删除文件
     */
    public void delete(String fileName, String path) {
        FTPClient ftpClient = ftpPool.getFtpClient();
        try {
            ftpClient.changeWorkingDirectory(ftpBasePath + path);
            ftpClient.dele(fileName);
            log.info("删除文件：" + ftpClient.getReplyString());
        } catch (IOException e) {
            log.warn("fileWarn",e);
        }finally {
            ftpPool.returnFtpClient(ftpClient);
        }
    }
}
