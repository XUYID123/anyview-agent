package com.anyview.exam.service.Impl;

import com.anyview.constants.SchemeEnum;
import com.anyview.dao.FileInformationDao;
import com.anyview.dto.UploadArchiveDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.FileInformation;
import com.anyview.exam.service.FileService;
import com.anyview.exam.util.ExamApplicationHelper;
import com.anyview.exam.util.ExamFileUtil;
import com.anyview.utils.MinioUtil;
import com.anyview.utils.ftp.FtpUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * @author Makonike
 * @date 2022-05-23 19:59
 **/
@Slf4j
@Service
@Transactional(rollbackFor = {Error.class, Exception.class})
public class FileServiceImpl implements FileService {

    @Resource
    private FileInformationDao fileInformationDao;

    @Autowired
    private MinioUtil minioUtil;

    @Override
    public UploadArchiveDto saveFile(MultipartFile multipartFile, String dir, Integer type) throws Exception {
        UploadArchiveDto ua = new UploadArchiveDto();
        //检测文件
        String res = checkFile(multipartFile);
        if (res != null) {
            throw new Exception(res);
        }
        //获取文件名称
        String filename = getName(multipartFile);
        //获取文件后缀名
        String extension = FilenameUtils.getExtension(filename);
        String realityName = ExamFileUtil.getFileName("." + extension);
        ua.setFileRealName(realityName);
        //获取当前时间
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM");
        // TODO: 多文件类型限制
        // 限定上传类型, 这里用flag避免二次走正则
        if (type != null) {
            if (SchemeEnum.LimitFileTypeEnum.picture.getValue().equals(type) && !isPicture(realityName)) {
                throw new Exception("只允许能上传图片");
            } else if (SchemeEnum.LimitFileTypeEnum.voice.getValue().equals(type) && !isVoice(realityName)) {
                throw new Exception("只允许上传音频");
            } else if (SchemeEnum.LimitFileTypeEnum.video.getValue().equals(type) && !isVideo(realityName)) {
                throw new Exception("只允许上传视频");
            } else if (SchemeEnum.LimitFileTypeEnum.archive.getValue().equals(type) && !isArchive(realityName)) {
                throw new Exception("只允许上传压缩包，格式【.zip|.rar|.tar|.7z|.gz|.apz】");
            }
        }
        if (dir == null) {
            dir = format.format(new Date());
        }
        //保存文件
        if (isPicture(realityName) || isVideo(realityName) || isVoice(realityName) || isArchive(realityName)) {
//            try {
//                ftpUtil.uploadFile(realityName,"/" + dir,multipartFile.getInputStream());
//            } catch (IOException e) {
//                log.warn("文件上传异常", e);
//            }
            minioUtil.uploadFile(realityName, dir, multipartFile);
        } else {
            throw new Exception("文件格式错误");
        }
        //存储文件信息到数据库
        ua.setFileInfoId(insertFileInformation(realityName, filename));
        return ua;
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
            if (!ExamFileUtil.checkFileSize(multipartFile.getSize(), 1.5, ExamFileUtil.SIZE_M)) {
                return "图片大小不要超过1.5M";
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

    /**
     * 存储文件信息到数据库
     */
    private Long insertFileInformation(String realityName, String filename) {
        UserInfo userInfo = ExamApplicationHelper.getCurrentUserInfo();
        FileInformation fileInformation = new FileInformation();
        fileInformation.setCreatedUserData(userInfo);
        fileInformation.setRealityName(realityName);
        fileInformation.setName(filename);
        fileInformation.setReadFrequency(0);
        fileInformation.setRecentReadTime(new Date());
        fileInformationDao.insert(fileInformation);
        return fileInformation.getId();
    }

    @Override
    public void readFile(String time, String fileName, OutputStream outputStream) {
        if (fileName == null) {
            return;
        }
        //获取文件信息
        FileInformation fileInformation = fileInformationDao.findByRealityName(fileName);
        fileInformation.setReadFrequency(fileInformation.getReadFrequency() + 1);
        fileInformation.setRecentReadTime(new Date());
        fileInformationDao.update(fileInformation);
//        ftpUtil.downLoad(fileName, "/" + time ,outputStream);
        minioUtil.getFile(fileName, time, outputStream);
    }

    @Override
    public boolean deleteFile(String time, String fileName) {
//        ftpUtil.delete(fileName, "/" + time);
        minioUtil.deleteFile(fileName, time);
        fileInformationDao.deleteByRealityName(fileName);
        return true;
    }

    @Override
    public String getNameByUrl(String url) {
        String realityName = url.substring(url.lastIndexOf("/") + 1);
        return fileInformationDao.findNameByRealityName(realityName);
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
