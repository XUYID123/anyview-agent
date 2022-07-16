package com.anyview.exercise.service;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * @Author hwy
 * @Date 2021/4/4
 */

public interface DownloadService {

    /**
     * 下载学生作业答案
     * @param classIds 班级id
     * @param courseId 课程id
     * @param pidList 题目id
     * @param vId 作业表id
     * @param path 临时下载目录
     * @param response
     * @return
     */
    void downloadAnswer(Long[] classIds,
                        Long courseId,
                        List<Long> pidList,
                        Long vId,
                        String path,
                        HttpServletResponse response);

}
