package com.anyview.utils.ftp;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.net.ftp.FTPClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.apache.commons.net.ftp.FTPReply;
import javax.annotation.Resource;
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

    @Resource
    private FtpPool ftpPool;

    @Value("${ftp.basePath}")
    private String ftpBasePath;

    /**
     * 上传文件
     * 上传目录规则为配置文件中basePath + path目录
     * 注意path统一写 /yourPath
     * @param fileName 要存储的文件名称为
     * @param inputStream 输入流
     * @return 成功或失败
     */
    public boolean uploadFile(String fileName,String path, InputStream inputStream) {
        FTPClient ftpClient = ftpPool.getFtpClient();
        try {
            //检验登录是否成功
            int replyCode = ftpClient.getReplyCode();
            if (!FTPReply.isPositiveCompletion(replyCode)) {
                log.warn("FTP服务器校验失败, 上传replyCode:{}" + replyCode+"   "+ fileName);
                return false;
            }
            //创建文件夹
            ftpClient.makeDirectory(ftpBasePath+path);
            ftpClient.changeWorkingDirectory(ftpBasePath+path);
            ftpClient.storeFile(fileName,inputStream);
            log.info("上传文件：" + ftpClient.getReplyString());
        } catch (IOException e) {
            log.warn("上传出错:" + fileName,e);
            return false;
        } finally {
            try {
                inputStream.close();
            } catch (IOException e) {
                log.warn("warn",e);
            }
            ftpPool.returnFtpClient(ftpClient);
        }
        return true;
    }

    /**
     * 读取文件
     */
    public void downLoad(String fileName, String path, OutputStream outputStream) {
        FTPClient ftpClient = ftpPool.getFtpClient();
        try {
            //改变目录
            ftpClient.changeWorkingDirectory(ftpBasePath+path);
            //读取文件
            ftpClient.retrieveFile(fileName,outputStream);
            log.info("读取文件：" + ftpClient.getReplyString());
        } catch (IOException e) {
            log.error("读取文件出错！！！:" + fileName,e);
        } finally {
            try {
                outputStream.close();
            } catch (IOException e) {
                log.warn("warn",e);
            }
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
            log.warn("删除文件失败！！！:"+fileName,e);
        } finally {
            ftpPool.returnFtpClient(ftpClient);
        }
    }
}
