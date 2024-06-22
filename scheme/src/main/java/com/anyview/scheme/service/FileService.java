package com.anyview.scheme.service;

import com.alibaba.fastjson.JSONObject;
import org.springframework.web.multipart.MultipartFile;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * @author fzw
 * @date 2021-11-12 15:11
 */
public interface FileService {


    /**
     * 存储一个文件
     * @param multipartFile：
     * @return :可以访问的url路径
     */
    JSONObject saveFile(MultipartFile multipartFile);

    /**
     * 保存文件并放回访问该文件的url
     * @param inputStream 文件输入流
     */
    String saveFile(InputStream inputStream, String filename);

    /**
     * 读取一个文件的内容
     * @param time 文件存储时间
     * @param fileName 文件名称
     * @return ：
     */
    void readFile(String time, String fileName, OutputStream outputStream);

    /**
     * 删除一个文件
     * @param time     文件存储时间
     * @param fileName 文件名称
     * @return 是否删除成功
     */
    String deleteFile(String time, String fileName);

    /**
     * 根据url获取文件名称
     * @param url url
     * @return 文件名称
     */
    String getNameByUrl(String url);

    /**
     * 读取一个文件的输出流
     * @param time 文件存储时间
     * @param fileName 文件名称
     * @return ：
     */
    InputStream getFileInputStream(String time, String fileName);

    /**
     * 将一个文件输出流转为html字符串
     * @param fileInputStream 读取到的文件输出流
     * @return html字符串
     */
    StringBuilder convertWordToHtml(InputStream fileInputStream);
}
