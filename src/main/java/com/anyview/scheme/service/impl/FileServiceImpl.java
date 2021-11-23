package com.anyview.scheme.service.impl;

import com.anyview.scheme.service.FileService;
import com.anyview.scheme.util.SchemeFileUtil;
import org.apache.commons.io.FilenameUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.ServletContext;
import java.io.*;
import java.nio.file.Path;
import java.util.Objects;

/**
 * @author fzw
 * @date 2021-11-12 15:14
 */

@Component
public class FileServiceImpl implements FileService {

    private String relativelyPath = "/practiceFile";

    @Override
    public String saveFile(MultipartFile multipartFile) throws IOException {
        String filename = multipartFile.getOriginalFilename();
        String extension = FilenameUtils.getExtension(filename);
        filename = SchemeFileUtil.getFileName("." + extension);
        String userPath = System.getProperty("user.dir");
        //判断路径是否存在
        File f = new File(userPath + relativelyPath);
        if (!f.exists()) {
            f.mkdirs();
        }
        //保存文件
        File file = new File(userPath + relativelyPath + "/" + filename);
        multipartFile.transferTo(file);
        return filename;
    }


    @Override
    public InputStream readFile(String fileName) throws FileNotFoundException {
        String userPath = System.getProperty("user.dir");
        return new FileInputStream(userPath + relativelyPath + "/" + fileName);
    }

}
