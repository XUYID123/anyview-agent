package com.anyview.exercise.controller;

import com.anyview.entity.SchemeContentTable;
import com.anyview.exercise.service.DownloadService;
import com.anyview.exercise.service.SchemeContentTableService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * @Author hwy
 * @Date 2021/4/4
 */

@RestController
@RequestMapping("/downloadAnswer")
public class DownloadController {

    @Autowired
    private SchemeContentTableService schemeContentTableService;
    @Autowired
    private DownloadService downloadService;

    /**
     * 下载学生作业答案
     * @param classIds 班级id
     * @param courseId 课程id
     * @param vId 作业表id
     * @param request
     * @param response
     * @return
     */
    @GetMapping("/download")
    public void download(@RequestParam("classIds") Long[] classIds,
                            @RequestParam("courseId") Long courseId,
                            @RequestParam("vId") Long vId,
                            HttpServletRequest request,
                            HttpServletResponse response){

        //获取作业表所有题目的id
        List<Long> pidList = new ArrayList<>();
        List<SchemeContentTable> sctList = schemeContentTableService.getContentByvId(vId);
        for (SchemeContentTable sct : sctList) {
            pidList.add(sct.getPid());
        }

        //创建临时文件夹存放下载答案
        String path=request.getServletContext().getRealPath("/")+"DownLoad";
        File tmpfile = new File(path);
        tmpfile.mkdir();

        downloadService.downloadAnswer(classIds, courseId, pidList, vId, path, response);
    }
}
