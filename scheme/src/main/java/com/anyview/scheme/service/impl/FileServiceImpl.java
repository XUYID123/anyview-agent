package com.anyview.scheme.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.anyview.dao.FileInformationDao;
import com.anyview.dto.UserInfo;
import com.anyview.entity.FileInformation;
import com.anyview.scheme.service.FileService;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.scheme.util.SchemeFileUtil;
import com.anyview.utils.ftp.FtpUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import javax.annotation.Resource;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;


/**
 * @author fzw
 * 文件服务
 * @date 2021-11-12 15:14
 */

@Slf4j
@Service
@Transactional
public class FileServiceImpl implements FileService {

    @Resource
    private FileInformationDao fileInformationDao;

    @Value("${file.readUrl}")
    private String readUrl;

    @Resource
    private FtpUtil ftpUtil;

    @Override
    public JSONObject saveFile(MultipartFile multipartFile) {

        //检测文件
        checkFile(multipartFile);
        //获取文件名称
        String filename = getName(multipartFile);
        //获取文件后缀名
        String extension = FilenameUtils.getExtension(filename);
        String realityName = SchemeFileUtil.getFileName("." + extension);
        //获取当前时间
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM");
        String time = format.format(new Date());
        //保存文件
        if (isPicture(realityName) || isVideo(realityName) || isVoice(realityName)) {
            InputStream inputStream = null;
            try {
                inputStream = multipartFile.getInputStream();
                ftpUtil.uploadFile(realityName,"/" +time,inputStream);
                insertFileInformation(realityName, filename);
            } catch (IOException e) {
                log.warn("warn",e);
            } finally {
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (IOException e) {
                        log.warn("文件流关闭失败",e);
                    }
                }
            }
        }

        //根据不同类型返回不同result
        if (isPicture(realityName)) {
            JSONObject object = new JSONObject();
            object.put("url",readUrl + time + "/" + realityName);
            object.put("alt", "");
            object.put("href", "");
            List<JSONObject> list = new LinkedList<>();
            list.add(object);
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("errno", 0);
            jsonObject.put("data",list);
            return jsonObject;

        }else if (isVideo(realityName) || isVoice(realityName)) {
            JSONObject object = new JSONObject();
            object.put("url", readUrl + time + "/" + realityName);
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("errno",0);
            jsonObject.put("data",object);
            return jsonObject;
        } else {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("errno",1);
            jsonObject.put("object","");
            return jsonObject;
        }
    }


    @Override
    public String saveFile(InputStream inputStream,String filename) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM");
        String time = format.format(new Date());
        //获取文件后缀名
        String extension = FilenameUtils.getExtension(filename);
        String realityName;
        if ("".equals(extension)) {
            throw new RuntimeException("图片上传失败");
        } else {
            realityName = SchemeFileUtil.getFileName("." + extension);
        }
        insertFileInformation(realityName, filename);
        ftpUtil.uploadFile(realityName,"/" +time,inputStream);
        return readUrl + time + "/" + realityName;
    }

    /**
     *  获取文件名称，过长名称截取后200个字符
     */
    private String getName(MultipartFile multipartFile) {
        String  filename = multipartFile.getOriginalFilename();
        if (filename != null && filename.length() > 200 ){
            filename = filename.substring(filename.length()-200);
        }
        return filename;
    }

    /**
     *   文件名称是否为空，检测文件大小
     */
    private void checkFile(MultipartFile multipartFile) {
        String  filename = multipartFile.getOriginalFilename();
        System.out.println(multipartFile.getSize());
        if (filename == null){
            throw new RuntimeException("上传失败");
        } else if (isPicture(filename)) {
            if (!SchemeFileUtil.checkFileSize(multipartFile.getSize(),1.5, SchemeFileUtil.SIZE_M)) {
                throw new RuntimeException("图片大小不要超过1.5M");
            }
        } else if (isVoice(filename)) {
            if (!SchemeFileUtil.checkFileSize(multipartFile.getSize(),3.0, SchemeFileUtil.SIZE_M)) {
                throw new RuntimeException("音频不要超过3M");
            }
        } else if (isVideo(filename)) {
            if (!SchemeFileUtil.checkFileSize(multipartFile.getSize(), 30.0, SchemeFileUtil.SIZE_M)) {
                throw new RuntimeException("视频不要超过30M");
            }
        }
    }

    /** 存储文件信息到数据库*/
    public void insertFileInformation(String realityName, String filename) {
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        FileInformation fileInformation = new FileInformation();
        fileInformation.setCreatedUserData(userInfo);
        fileInformation.setRealityName(realityName);
        fileInformation.setName(filename);
        fileInformation.setReadFrequency(0);
        fileInformation.setRecentReadTime(new Date());
        fileInformationDao.insert(fileInformation);
    }

    @Override
    public void readFile(String time, String fileName, OutputStream outputStream)  {
        //获取文件信息
        FileInformation fileInformation = fileInformationDao.findByRealityName(fileName);
        fileInformation.setReadFrequency(fileInformation.getReadFrequency() + 1);
        fileInformation.setRecentReadTime(new Date());
        fileInformationDao.update(fileInformation);
        ftpUtil.downLoad(fileName, "/" + time ,outputStream);
    }

    @Override
    public String deleteFile(String time, String fileName) {
        ftpUtil.delete(fileName, "/" + time);
        return "删除成功";
    }

    @Override
    public String getNameByUrl(String url) {
        String realityName = url.substring(url.lastIndexOf("/")+1);
        return fileInformationDao.findNameByRealityName(realityName);
    }

    /** 判断是否是图片 */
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
