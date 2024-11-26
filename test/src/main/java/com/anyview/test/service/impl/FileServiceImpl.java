package com.anyview.test.service.impl;

import com.anyview.test.service.FileService;
import com.anyview.test.util.ExamFileUtil;
import com.anyview.test.util.MinioUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.OutputStream;
import java.util.UUID;

/**
 * @author Makonike
 * @date 2022-05-23 19:59
 * edit by suyiiyii @date 2024-11-25
 *
 **/
@Slf4j
@Service
@Transactional(rollbackFor = {Error.class, Exception.class})
public class FileServiceImpl implements FileService {

    @Resource
    private MinioUtil minioUtil;

    @Override
    public String saveFile(MultipartFile multipartFile) {
        //检测文件
        String res = checkFile(multipartFile);
        if (res != null) {
            throw new RuntimeException(res);
        }
        //获取文件名称
        String filename = getName(multipartFile);
        //获取文件后缀名
        String extension = FilenameUtils.getExtension(filename);
        String realityName = ExamFileUtil.getFileName("." + extension);

        String filekey = UUID.randomUUID().toString().replace("-", "") + "." + extension;

        //保存文件
        if (isPicture(realityName) || isVideo(realityName) || isVoice(realityName) || isArchive(realityName)) {
            minioUtil.uploadFile(filekey, "dir", multipartFile);
        } else {
            throw new RuntimeException("文件格式错误");
        }
        //存储文件信息到数据库
        return filekey;
    }


    /**
     * 获取文件名称，过长名称截取后200个字符
     */
    private String getName(MultipartFile multipartFile) {
        String  filename = multipartFile.getOriginalFilename();
        if (filename != null && filename.length() > 200 ){
            filename = filename.substring(filename.length()-200);
        }
        return filename;
    }

    /**
     * 文件名称是否为空，检测文件大小
     *
     * @param multipartFile 文件
     * @return 0-无文件 1-图片过大 2-音频过大 3-视频过大 4-压缩包过大
     */
    private String checkFile(MultipartFile multipartFile) {
        String filename = multipartFile.getOriginalFilename();
        if (filename == null) {
            return "请选择文件上传";
        } else if (isPicture(filename)) {
            if (!ExamFileUtil.checkFileSize(multipartFile.getSize(), 10.0, ExamFileUtil.SIZE_M)) {
                return "图片大小不要超过10M";
            }
        } else if (isVoice(filename)) {
            if (!ExamFileUtil.checkFileSize(multipartFile.getSize(), 3.0, ExamFileUtil.SIZE_M)) {
                return "音频不要超过3M";
            }
        } else if (isVideo(filename)) {
            if (!ExamFileUtil.checkFileSize(multipartFile.getSize(), 30.0, ExamFileUtil.SIZE_M)) {
                return "视频不要超过30M";
            }
        } else if (isArchive(filename)) {
            if (!ExamFileUtil.checkFileSize(multipartFile.getSize(), 50.0, ExamFileUtil.SIZE_M)) {
                return "请上传文件压缩包不要超过30M";
            }
        }
        return null;
    }


    @Override
    public void readFile(String filekey, OutputStream outputStream) {
        if (filekey == null) {
            return;
        }
        minioUtil.getFile(filekey, "dir", outputStream);
    }


    private boolean isArchive(String filename) {
        String videoType = "^.*(?<=(zip|rar|tar|7z|gz|apz))$";
        return filename.matches(videoType);
    }

    /**
     * 判断是否是图片
     */
    private boolean isPicture(String filename) {
        String pictureType = "(.*\\.?(?i)(bmp|jpg|png|tif|gif|pcx|tga|exif" +
                "|fpx|svg|psd|cdr|pcd|dxf|ufo|eps|ai|raw|WMF))$";
        return filename.matches(pictureType);
    }

    private boolean isVoice(String filename) {
        String voiceType = "(.*\\.?(?i)(cda|mav|mp3|wma|ra|midi|ogg|ape|flac|acc))$";
        return filename.matches(voiceType);
    }

    private boolean isVideo(String filename) {
        String videoType = "(.*\\.?(?i)(mpg|mpeg|avi|rm|rmvb|mov|wmv|mkv|asf|mp4))$";
        return filename.matches(videoType);
    }
}
