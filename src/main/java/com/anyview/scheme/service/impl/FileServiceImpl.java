package com.anyview.scheme.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.anyview.dto.ResultDto;
import com.anyview.scheme.service.FileService;
import com.anyview.scheme.util.SchemeFileUtil;
import io.netty.handler.codec.json.JsonObjectDecoder;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.io.FilenameUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.print.DocFlavor;
import javax.servlet.ServletContext;
import java.io.*;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author fzw
 * 文件服务
 * @date 2021-11-12 15:14
 */

@Component
public class FileServiceImpl implements FileService {

    private String relativelyPath = "/practiceFile";

    @Override
    public JSONObject saveFile(MultipartFile multipartFile) throws IOException {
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
        if (isPicture(filename) || isVideo(filename) || isVoice(filename)) {
            File file = new File(userPath + relativelyPath + "/" + filename);
            multipartFile.transferTo(file);
        }
        //根据不同类型返回不同result
        if (isPicture(filename)) {
            JSONObject object = new JSONObject();
            object.put("url","http://61.174.243.15:9000/scheme-service/practiceFile/read/" + filename);
            object.put("alt", "");
            object.put("href", "");
            List<JSONObject> list = new LinkedList<>();
            list.add(object);
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("errno", 0);
            jsonObject.put("data",list);
            return jsonObject;
        }else if (isVideo(filename) || isVoice(filename)) {
            JSONObject object = new JSONObject();
            object.put("url", "http://61.174.243.15:9000/scheme-service/practiceFile/read/" + filename);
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
    public InputStream readFile(String fileName) throws FileNotFoundException {
        String userPath = System.getProperty("user.dir");
        return new FileInputStream(userPath + relativelyPath + "/" + fileName);
    }

    @Override
    public String deleteFile(String fileName) {
        String userPath = System.getProperty("user.dir");
        File file = new File(userPath + relativelyPath +"/"+ fileName);
        if (!file.exists()){
            throw new RuntimeException("文件不存在");
        } else {
            file.deleteOnExit();
        }
        return "删除成功";
    }

    /** 判断是否是图片 */
    private boolean isPicture(String filename) {
        String pictureType = "(.*\\.?(bmp|jpg|png|tif|gif|pcx|tga|exif" +
                "|fpx|svg|psd|cdr|pcd|dxf|ufo|eps|ai|raw|WMF))$";
        return filename.matches(pictureType);
    }

    private boolean isVoice(String filename) {
        String voiceType = "(.*\\.?(cda|mav|mp3|wma|ra|midi|ogg|ape|flac|acc))$";
        return filename.matches(voiceType);
    }

    private boolean isVideo(String filename) {
        String videoType = "(.*\\.?(mpg|mpeg|avi|rm|rmvb|mov|wmv|mkv|asf|mp4))$";
        return filename.matches(videoType);
    }

}
