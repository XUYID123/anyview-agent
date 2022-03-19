package com.anyview.scheme.service;

import com.alibaba.fastjson.JSONObject;
import org.springframework.web.multipart.MultipartFile;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;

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
    JSONObject saveFile(MultipartFile multipartFile) throws IOException;


    /**
     * 读取一个文件的内容
     * @param time 文件存储时间
     * @param fileName 文件名称
     * @return ：
     * @throws FileNotFoundException
     */
    InputStream readFile(String time, String fileName) throws FileNotFoundException;

    /**
     * 删除一个文件
     * @param time 文件存储时间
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

}
