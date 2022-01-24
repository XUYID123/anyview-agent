package com.anyview.scheme.controller;

import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.scheme.service.FileService;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.*;

/**
 * 存储文件，获取文件相关的controller
 * @author fzw
 * @date 2021-11-12 15:08
 */

@RestController
@RequestMapping("/practiceFile")
public class FileController {

    @Autowired
    private FileService fileService;


    @PutMapping(CommonOperation.OPERATE)
    public JSONObject saveFile(MultipartFile file) throws IOException {
        return fileService.saveFile(file);
    }

    @RequestMapping("/read/{fileName}")
    public void readFile(@PathVariable String fileName,
                         HttpServletRequest httpServletRequest,
                         HttpServletResponse httpServletResponse) throws IOException {
        //配置响应头
        String extension = FilenameUtils.getExtension(fileName);
        String mimeType = httpServletRequest.getSession().getServletContext().getMimeType("." + extension);
        httpServletResponse.setHeader("content-type", mimeType);
        //输出
        InputStream inputStream = fileService.readFile(fileName);
        ServletOutputStream servletOutputStream = httpServletResponse.getOutputStream();
        int len;
        byte[] buff = new byte[1024 * 8];
        while ((len = inputStream.read(buff)) != -1){
            servletOutputStream.write(buff, 0, len);
        }
        inputStream.close();
    }

    @DeleteMapping(CommonOperation.OPERATE+"/{fileName}")
    public ResultDto<String> deleteFile(@PathVariable("fileName")String fileName){
        return ResultDto.buildSuccessData(fileService.deleteFile(fileName));
    }
}