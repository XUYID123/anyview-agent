package com.anyview.utils.minio;

import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * @author hxj
 * @date 2023-09-05
 */
@Slf4j
@Component
public class MinioUtil {

    @Autowired
    private MinioClient minioClient;

    @Value("${minio.bucketName}")
    private String bucketName;

    /**
     * 保存文件
     *
     * @param realityName
     * @param dir
     * @param file
     */
    public boolean uploadFile(String realityName, String dir, MultipartFile file) {
        String objectName = dir + "/" + realityName;
        try {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .stream(file.getInputStream(), file.getSize(), -1)
                            .contentType(file.getContentType())
                            .build());
            log.info("上传文件成功");
        } catch (Exception e) {
            // 处理异常
            log.warn("上传文件失败：{}", e.getMessage());
            return false;
        }
        return true;
    }

    /**
     * 获取文件
     *
     * @param realityName
     * @param dir (time)
     * @param outputStream
     */
    public void getFile(String realityName, String dir, OutputStream outputStream) {
        InputStream inputStream = null;
        String objectName = dir + "/" + realityName;
        try {

            inputStream = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .build());
            IOUtils.copy(inputStream, outputStream);
            log.warn("获取文件成功");
        } catch (Exception e) {
            // 处理异常
            log.warn("获取文件失败：{}", e.getMessage());
        } finally {
            try {
                if (inputStream != null) {
                    inputStream.close();
                }
            } catch (IOException e) {
                log.warn("inputStream关闭异常：{}", e.getMessage());
            }
        }
    }

    /**
     * 删除文件
     *
     * @param realityName
     * @param dir
     */
    public void deleteFile(String realityName, String dir) {
        String objectName = dir + "/" + realityName;
        try {
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .build());
            log.warn("文件删除成功");
        } catch (Exception e) {
            log.warn("文件删除失败：{}", e.getMessage());
        }
    }

    public InputStream getFileInputStream(String realityName, String dir) {
        InputStream inputStream = null;
        String objectName = dir + "/" + realityName;
        try {
            inputStream = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .build());
            return inputStream;
        } catch (Exception e) {
            // 处理异常
            log.warn("获取文件失败：{}", e.getMessage());
            return null;
        }
    }
}
