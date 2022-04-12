package com.anyview.scheme.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.anyview.dao.FileInformationDao;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.FileInformation;
import com.anyview.entity.Scheme;
import com.anyview.scheme.SchemeApplication;
import com.anyview.scheme.service.FileService;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.scheme.util.SchemeFileUtil;
import io.netty.handler.codec.json.JsonObjectDecoder;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.print.DocFlavor;
import javax.servlet.ServletContext;
import java.io.*;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author fzw
 * 文件服务
 * @date 2021-11-12 15:14
 */
@Service
@Transactional
public class FileServiceImpl implements FileService {

    @Autowired
    private FileInformationDao fileInformationDao;

    private String relativelyPath = "/practiceFile";

    @Override
    public JSONObject saveFile(MultipartFile multipartFile) {

        //检测文件
        checkFile(multipartFile);
        //获取文件名称
        String filename = getName(multipartFile);
        //获取文件后缀名
        String extension = FilenameUtils.getExtension(filename);
        String realityName = SchemeFileUtil.getFileName("." + extension);
        String userPath = System.getProperty("user.dir");
        //获取当前时间
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM");
        String time = format.format(new Date());
        //判断路径是否存在
        File f = new File(userPath + relativelyPath +  "/" + time );
        if (!f.exists()) {
            f.mkdirs();
        }
        //保存文件
        if (isPicture(realityName) || isVideo(realityName) || isVoice(realityName)) {
            File file = new File(userPath + relativelyPath +  "/" + time + "/" + realityName);
            try {
                multipartFile.transferTo(file);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        //存储文件信息到数据库
        insertFileInformation(realityName, filename);
        //根据不同类型返回不同result
        if (isPicture(realityName)) {
            JSONObject object = new JSONObject();
            object.put("url","http://61.174.243.15:9000/scheme-service/practiceFile/read/" + time + "/" + realityName);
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
            object.put("url", "http://61.174.243.15:9000/scheme-service/practiceFile/read/" + time + "/" + realityName);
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
        }
        if (isPicture(filename)) {
            if (!SchemeFileUtil.checkFileSize(multipartFile.getSize(),1.5, SchemeFileUtil.SIZE_M)) {
                throw new RuntimeException("图片大小不要超过1.5M");
            }
        }
        if (isVoice(filename)) {
            if (!SchemeFileUtil.checkFileSize(multipartFile.getSize(),3.0, SchemeFileUtil.SIZE_M)) {
                throw new RuntimeException("音频不要超过3M");
            }
        }
        if (isVideo(filename)) {
            if (!SchemeFileUtil.checkFileSize(multipartFile.getSize(), 30.0, SchemeFileUtil.SIZE_M)) {
                throw new RuntimeException("视频不要超过30M");
            }
        }
    }
    /** 存储文件信息到数据库*/
    private void insertFileInformation(String realityName, String filename) {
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
    public InputStream readFile(String time, String fileName) throws FileNotFoundException {
        String userPath = System.getProperty("user.dir");
        //获取文件信息
        FileInformation fileInformation = fileInformationDao.findByRealityName(fileName);
        fileInformation.setReadFrequency(fileInformation.getReadFrequency() + 1);
        fileInformation.setRecentReadTime(new Date());
        fileInformationDao.update(fileInformation);
        return new FileInputStream(userPath + relativelyPath + "/" + time + "/" + fileName);
    }

    @Override
    public String deleteFile(String time, String fileName) {
        String userPath = System.getProperty("user.dir");
        File file = new File(userPath + relativelyPath + "/" + time + "/"+ fileName);
        boolean flag = file.delete();
        if (!flag) {
            return "文件不存在";
        } else {
            //删除数据库中数据
            fileInformationDao.deleteByRealityName(fileName);
            return "删除成功";
        }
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
