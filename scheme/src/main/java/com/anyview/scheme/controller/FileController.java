package com.anyview.scheme.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.scheme.service.FileService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;

/**
 * 存储文件，获取文件相关的controller
 *
 * @author fzw
 * @date 2021-11-12 15:08
 */

@Slf4j
@RestController
@RequestMapping("/practiceFile")
public class FileController {

    @Resource
    private FileService fileService;


    @RequestMapping(value = CommonOperation.OPERATE, method = {RequestMethod.POST, RequestMethod.PUT})
    public ResultDto<?> saveFile(@RequestParam("file") MultipartFile file) {
        return ResultDto.buildSuccessData(fileService.saveFile(file));
    }

    @RequestMapping("/read/{time}/{fileName}")
    public void readFile(@PathVariable("fileName") String fileName,
                         @PathVariable("time") String time,
                         HttpServletRequest httpServletRequest,
                         HttpServletResponse httpServletResponse) {
        //配置响应头
        String extension = FilenameUtils.getExtension(fileName);
        String mimeType = httpServletRequest.getSession().getServletContext().getMimeType("." + extension);
        httpServletResponse.setHeader("content-type", mimeType);
        try (ServletOutputStream servletOutputStream = httpServletResponse.getOutputStream()) {
            fileService.readFile(time, fileName, servletOutputStream);
        } catch (IOException ex) {
            log.warn("warn", ex);
        }
    }

    /**
     * 读取除图片、音频外的文件，还未使用
     */
    @RequestMapping("/read/{time}/{dirName}/{fileName}")
    public void readFileV2(@PathVariable("fileName") String fileName,
                           @PathVariable("time") String time,
                           @PathVariable("dirName") String dirName,
                           HttpServletRequest httpServletRequest,
                           HttpServletResponse httpServletResponse) {
        //配置响应头
        String extension = FilenameUtils.getExtension(fileName);
        String mimeType = httpServletRequest.getSession().getServletContext().getMimeType("." + extension);
        httpServletResponse.setHeader("content-type", mimeType);
        time += "/" + dirName;
        try (ServletOutputStream servletOutputStream = httpServletResponse.getOutputStream()) {
            fileService.readFile(time, fileName, servletOutputStream);
        } catch (IOException ex) {
            log.warn("warn", ex);
        }
    }

    @DeleteMapping(CommonOperation.OPERATE + "/{time}/{fileName}")
    public ResultDto<String> deleteFile(@PathVariable("time") String time, @PathVariable("fileName") String fileName) {
        return ResultDto.buildSuccessData(fileService.deleteFile(time, fileName));
    }

    @RequestMapping("/readOnline/{time}/{fileName}")
    public ResultDto<StringBuilder> readFileOnline(@PathVariable("fileName") String fileName,
                                            @PathVariable("time") String time) {
        InputStream fileInputStream = fileService.getFileInputStream(time, fileName);
        StringBuilder htmlBuilder = fileService.convertWordToHtml(fileInputStream);
        return ResultDto.buildSuccessData(htmlBuilder);
    }
}