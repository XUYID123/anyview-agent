package com.anyview.scheme.controller;

import com.anyview.dto.ResultDto;
import com.anyview.scheme.service.FileService;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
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


    @PostMapping("/save")
    public ResultDto<String> saveFile(MultipartFile file) throws IOException {
        String fileName = fileService.saveFile(file);
        return ResultDto.buildSuccessData("http://61.174.243.15:9000/scheme-service/practiceFile/read/" + fileName);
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
}
