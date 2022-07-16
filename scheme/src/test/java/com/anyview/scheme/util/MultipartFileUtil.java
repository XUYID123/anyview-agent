package com.anyview.scheme.util;

import org.apache.http.entity.ContentType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.ResourceUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;

/**
 * 装配MultipartFile的工具
 * @author nbzw
 * @date 2021-10-13 18:56
 */
public class MultipartFileUtil {

    private static String classPath;

    static{
        try {
            classPath = ResourceUtils.getFile("classpath:").getPath();
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
    }
    /**
     * 从classpath中获取MultipartFile
     */
    public static MultipartFile getMultipartFileInClassPath(String filePath) throws IOException {
        //获取新添知识点测试文
        InputStream inputStream = new FileInputStream(classPath + "/" + filePath);
        //数据结构知识点
        MultipartFile multipartFile = new MockMultipartFile(filePath,
                filePath,
                ContentType.APPLICATION_OCTET_STREAM.toString(),
                inputStream);
        inputStream.close();
        return multipartFile;
    }
}
