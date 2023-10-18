package com.anyview.scheme.service.impl;

import com.anyview.dao.CourseDesignDao;
import com.anyview.entity.CourseDesign;
import com.anyview.entity.KnowledgePoint;
import com.anyview.scheme.model.dto.CourseDesignDto;
import com.anyview.scheme.service.CourseDesignService;
import com.anyview.scheme.service.KnowledgePointService;
import com.anyview.scheme.service.excel.coursedesign.CourseDesignExcelAnalyseUtil;
import com.anyview.scheme.util.ZipFileUtil;
import com.anyview.service.impl.BaseServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.io.IOException;
import java.util.List;
import java.util.Objects;

/**
 * 课程设计service
 * @author cjm
 * @date 2023-10-17
 */

@Slf4j
@Transactional
@Service
public class CourseDesignServiceImpl extends BaseServiceImpl<Long, CourseDesign> implements CourseDesignService {

    @Resource
    private KnowledgePointService knowledgePointService;

    @Resource
    private CourseDesignDao courseDesignDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = courseDesignDao;
    }

    @Override
    public CourseDesignDto getCourseDesignFromExcel(MultipartFile excel, Integer language) {
        //判断文件是否为excel文件
        String xlsExcel = "xls";
        String xlsxExcel = "xlsx";
        if (!ZipFileUtil.isType(Objects.requireNonNull(excel.getOriginalFilename()),xlsExcel) &&
                !ZipFileUtil.isType(Objects.requireNonNull(excel.getOriginalFilename()),xlsxExcel)) {
            throw new RuntimeException("传入的文件不是excel文件,获取题目信息失败");
        }
        try {
            //解析获取文件
            CourseDesignDto courseDesignDto = CourseDesignExcelAnalyseUtil.invoke(excel.getInputStream());
            //判断excel文件里的语言与前端传递的语言是否相同
            if (language != null && !language.equals(courseDesignDto.getLanguage())) {
                throw new RuntimeException("不允许导入不同的编程语言的Excel");
            }
            //查找该题目对应知识点的具体内容
            List<KnowledgePoint> knowledgePointList = courseDesignDto.getKnowledgePointList();
            courseDesignDto.setKnowledgePointList(knowledgePointService.setKnowledgePointByNumbers(knowledgePointList));
            return courseDesignDto;
        } catch (IOException e) {
            log.error("ERROR", e);
            throw new RuntimeException("获取excel中题目信息出现系统异常");
        }
    }

}
