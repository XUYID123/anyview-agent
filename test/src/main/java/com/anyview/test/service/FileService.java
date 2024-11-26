package com.anyview.test.service;

import com.anyview.dto.UploadArchiveDto;
import org.springframework.web.multipart.MultipartFile;

import java.io.OutputStream;

/**
 * @author Makonike
 * @date 2022-05-23 19:58
 **/
public interface FileService {

    String saveFile(MultipartFile multipartFile);

    void readFile(String filekey, OutputStream outputStream);

}
