package com.anyview.scheme.util;

import com.anyview.constants.FileEnum;
import com.anyview.dao.FileInformationDao;
import com.anyview.dto.UserInfo;
import com.anyview.entity.FileInformation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.OutputStream;
import java.util.Date;

/**
 * 文件上传处理文件的工具类
 * @author hxj
 * @date 2023-11-15
 */
public class FileUtil {

    /**
     * 获取文件名称，过长名称截取后200个字符
     */
    public static String getName(MultipartFile multipartFile) {
        String filename = multipartFile.getOriginalFilename();
        if (filename != null && filename.length() > 200) {
            filename = filename.substring(filename.length() - 200);
        }
        return filename;
    }

    /**
     * 文件名称是否为空，检测文件大小
     */
    public static void checkFile(MultipartFile multipartFile) {
        String filename = multipartFile.getOriginalFilename();
        System.out.println(multipartFile.getSize());
        if (filename == null) {
            throw new RuntimeException("上传失败");
        } else if (isPicture(filename)) {
            if (!SchemeFileUtil.checkFileSize(multipartFile.getSize(), 1.5, SchemeFileUtil.SIZE_M)) {
                throw new RuntimeException("图片大小不要超过1.5M");
            }
        } else if (isVoice(filename)) {
            if (!SchemeFileUtil.checkFileSize(multipartFile.getSize(), 3.0, SchemeFileUtil.SIZE_M)) {
                throw new RuntimeException("音频不要超过3M");
            }
        } else if (isVideo(filename)) {
            if (!SchemeFileUtil.checkFileSize(multipartFile.getSize(), 30.0, SchemeFileUtil.SIZE_M)) {
                throw new RuntimeException("视频不要超过30M");
            }
        }
    }

    /**
     * 判断是否是图片
     */
    public static boolean isPicture(String filename) {
        String pictureType = "(.*\\.?(?i)(bmp|jpg|png|tif|gif|pcx|tga|exif" +
                "|fpx|svg|psd|cdr|pcd|dxf|ufo|eps|ai|raw|WMF))$";
        return filename.matches(pictureType);
    }

    public static boolean isVoice(String filename) {
        String voiceType = "(.*\\.?(?i)(cda|mav|mp3|wma|ra|midi|ogg|ape|flac|acc))$";
        return filename.matches(voiceType);
    }

    public static boolean isVideo(String filename) {
        String videoType = "(.*\\.?(?i)(mpg|mpeg|avi|rm|rmvb|mov|wmv|mkv|asf|mp4))$";
        return filename.matches(videoType);
    }

    public static boolean isWordOrPdf(String filename) {
        String fileType = "(.*\\.?(?i)(doc|docx|pdf))$";
        return filename.matches(fileType);
    }

    public static Integer getFileType(String filename) {
        if (isPicture(filename)) {
            return FileEnum.contentKind.PICTURE.getValue();
        }
        if (isVideo(filename)) {
            return FileEnum.contentKind.VIDEO.getValue();
        }
        if (isVoice(filename)) {
            return FileEnum.contentKind.VOICE.getValue();
        }
        return null;
    }
}
