package com.anyview.test.service;

import com.anyview.dto.UploadArchiveDto;
import org.springframework.web.multipart.MultipartFile;

import java.io.OutputStream;

/**
 * @author Makonike
 * @date 2022-05-23 19:58
 **/
public interface FileService {

    /**
     * 存储文件
     * @param multipartFile 文件
     * @param type          限制上传的类型
     * @return 上传文件信息的id
     * @throws Exception 文件格式或大小异常
     */
    UploadArchiveDto saveFile(MultipartFile multipartFile, String dir, Integer type) throws Exception;

    /**
     * 读取一个文件的内容
     * @param time 文件存储时间
     * @param fileName 文件名称
     */
    void readFile(String time, String fileName, OutputStream outputStream);

    /**
     * 删除一个文件
     * @param time 文件存储时间
     * @param fileName 文件名称
     * @return 是否删除成功
     */
    boolean deleteFile(String time, String fileName);

    /**
     * 根据url获取文件名称
     * @param url url
     * @return 文件名称
     */
    String getNameByUrl(String url);

}
