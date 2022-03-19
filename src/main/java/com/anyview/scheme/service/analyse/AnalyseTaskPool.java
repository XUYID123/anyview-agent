package com.anyview.scheme.service.analyse;

import com.anyview.dto.UserInfo;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.service.QuestionBankService;
import com.anyview.scheme.util.SchemeFileUtil;
import com.anyview.scheme.util.ZipFileUtil;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.*;
import java.util.zip.ZipFile;

/**
 * @author dada
 * @date 2022/3/3-14:17
 */
public class AnalyseTaskPool {
    /**
     * 简单使用救急线程，只保留2分钟给用户在短时间内反复的进行请求
     */
    private static final ExecutorService executorService = new ThreadPoolExecutor(0, 10, 2, TimeUnit.MINUTES,
            new SynchronousQueue<>(), new ThreadFactoryBuilder().setNameFormat("analyse-task-%d").build(), new ThreadPoolExecutor.AbortPolicy());

    public static void submit(MultipartFile file, UserInfo userInfo, List<Long> schoolIdList,
           QuestionBank questionBank, AnalyseTask.AnalyseType analyseType) {
        try {
            //判断文件是否为空
            judgeIfValidZip(file);
            executorService.submit(new AnalyseTask(file, userInfo, schoolIdList, questionBank, analyseType));
        } catch (RejectedExecutionException e) {
            throw new RuntimeException("服务繁忙，请稍后重试");
        }
    }

    /**
     * 用于判断文件是否是一个合理的文件
     */
    private static void judgeIfValidZip(MultipartFile file) {
        String zipType = "zip";

        if(file != null) {
            if (file.getSize() <= 0) {
                throw new RuntimeException("导入题库文件大小为0，导入失败");
            }

            //判断上传文件类型合理性
            if (!ZipFileUtil.isType(Objects.requireNonNull(file.getOriginalFilename()), zipType)) {
                throw new RuntimeException("上传的文件类型需为zip文件");
            }
        }
    }

}
