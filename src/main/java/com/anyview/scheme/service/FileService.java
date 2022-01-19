package com.anyview.scheme.service;

import com.alibaba.fastjson.JSONObject;
import com.anyview.dto.ResultDto;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.ServletContext;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * @author nbzw
 * @date 2021-11-12 15:11
 */
public interface FileService {


    /**
     * 存储一个文件
     * @param multipartFile：
     * @return :可以访问的url路径
     */
    JSONObject saveFile(MultipartFile multipartFile) throws IOException;


    InputStream readFile(String fileName) throws FileNotFoundException;


}
