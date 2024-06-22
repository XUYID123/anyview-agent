package com.anyview.scheme.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.FileEnum;
import com.anyview.dao.FileCourseDesignExerciseDao;
import com.anyview.dao.FileInformationDao;
import com.anyview.dao.StudentDao;
import com.anyview.dto.UserInfo;
import com.anyview.entity.FileCourseDesignExercise;
import com.anyview.entity.FileInformation;
import com.anyview.entity.Student;
import com.anyview.scheme.service.CourseDesignFileService;
import com.anyview.scheme.util.FileUtil;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.scheme.util.SchemeFileUtil;
import com.anyview.utils.minio.MinioUtil;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Objects;

@Service
public class CourseDesignFileServiceImpl implements CourseDesignFileService {

    @Value("${file.readUrl}")
    private String readUrl;

    @Resource
    private MinioUtil minioUtil;

    @Resource
    private StudentDao studentDao;

    @Resource
    private FileInformationDao fileInformationDao;

    @Resource
    private FileCourseDesignExerciseDao fileCourseDesignExerciseDao;

    @Override
    public JSONObject saveFile(MultipartFile multipartFile, Long exerciseId) {
        //检测文件
        FileUtil.checkFile(multipartFile);
        //获取文件名称
        String filename = FileUtil.getName(multipartFile);
        //获取文件后缀名
        String extension = FilenameUtils.getExtension(filename);
        String realityName = SchemeFileUtil.getFileName("." + extension);
        //获取当前时间
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM");
        String timeDir = format.format(new Date());
        //保存文件
        boolean isSuccess = true;
        if (!FileUtil.isWordOrPdf(filename)) {
            JSONObject object = new JSONObject();
            object.put("isSuccess", false);
            return object;
        }
        // 学生课设文件重命名
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        Long id = userInfo.getId();
        Student student = studentDao.find(id);
        String username = student.getUsername();
        String studentName = student.getName();
        format = new SimpleDateFormat("yyyyMMddHHmm");
        String time = format.format(new Date());
        // 如果是docx，下载回来的不是正确的文件
        if (extension.equalsIgnoreCase("docx")) extension = "doc";
        // 根据格式重命名文件
        realityName = username + studentName + time + "." + extension;
        // 设置保存目录
//        timeDir += "/" + "courseDesign";
        insertOrUpdateFileInformation(realityName, filename, exerciseId, student, timeDir);
        isSuccess = minioUtil.uploadFile(realityName, timeDir, multipartFile);
        //根据不同类型返回不同result
        JSONObject object = new JSONObject();
        object.put("url", readUrl + timeDir + "/" + realityName);
        object.put("type", FileUtil.getFileType(filename));
        // TODO:判断文件格式要修改一下，现在会返回"isSuccess": false
        object.put("isSuccess", isSuccess && Objects.nonNull(FileUtil.getFileType(filename)));
        return object;
    }

    @Override
    public void deleteFile(Long exerciseId) {

        FileCourseDesignExercise fileCourseDesignExercise = fileCourseDesignExerciseDao.findByExerciseId(exerciseId);
        Long fileId = fileCourseDesignExercise.getFileInfoId();
        FileInformation fileInformation = fileInformationDao.find(fileId);
        fileInformationDao.delete(fileId);
        fileCourseDesignExerciseDao.deleteByExerciseId(exerciseId);
        String fileName = fileInformation.getRealityName();
        String time = fileCourseDesignExercise.getDir();
        minioUtil.deleteFile(fileName, time);
    }


    /**
     * 存储文件信息到数据库
     */
    // TODO: 覆盖文件这里还是有点问题，这样不能关联到练习，现在这种名字用户名的判断，可能导致题目冲突，互相覆盖
    private void insertOrUpdateFileInformation(String realityName, String filename, Long exerciseId, Student student, String timeDir) {
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        FileInformation fileInformation = new FileInformation();
        fileInformation.setCreatedUserData(userInfo);
        fileInformation.setRealityName(realityName);
        fileInformation.setName(filename);
        fileInformation.setReadFrequency(0);
        fileInformation.setRecentReadTime(new Date());
        // 去除日期和后缀模糊查询，保证只有一个文件
        FileInformation byRealityNameLike = fileInformationDao.findByRealityNameLike(realityName.substring(0, realityName.length() - 16));
        if (byRealityNameLike != null) {
            // 获取原数据的id定位到这条数据进行更新
            fileInformation.setId(byRealityNameLike.getId());
            fileInformationDao.update(fileInformation);
            // 更新练习文件关系表，如果是刚好跨月份上传文件，文件的目录需要更新
            fileCourseDesignExerciseDao.updateFileTimeDir(byRealityNameLike.getId(), timeDir);
        } else {
            fileInformationDao.insert(fileInformation);
            Long fileId = fileInformationDao.findByRealityNameLike(realityName).getId();
            // 首次上传文件需要关联练习和文件
            fileCourseDesignExerciseDao.insertWithCourseDesignExerciseId(fileId, exerciseId, student.getId(), timeDir);
        }
    }

    private Integer getFileType(String filename) {
        return null;
    }
}
