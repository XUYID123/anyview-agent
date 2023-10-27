package com.anyview.scheme.service.impl;

import com.anyview.dao.CourseDesignAndKnowledgePointDao;
import com.anyview.dao.CourseDesignAndSchoolDao;
import com.anyview.dao.CourseDesignDao;
import com.anyview.dao.CourseDesignWorkDao;
import com.anyview.dto.FileDto;
import com.anyview.entity.CourseDesign;
import com.anyview.entity.CourseDesignWork;
import com.anyview.entity.KnowledgePoint;
import com.anyview.scheme.model.dto.CourseDesignDto;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.service.CourseDesignService;
import com.anyview.scheme.service.KnowledgePointService;
import com.anyview.scheme.service.excel.coursedesign.CourseDesignExcelAnalyseUtil;
import com.anyview.scheme.service.excel.coursedesign.processor.CDCFileAndXmlProcessor;
import com.anyview.scheme.service.excel.coursedesign.processor.CDFileAndXmlProcessorUtil;
import com.anyview.scheme.service.excel.labquestion.processor.LabFileAndXmlProcessorUtil;
import com.anyview.scheme.service.excel.processorAbstract.FileAndXmlProcessor;
import com.anyview.scheme.util.ZipFileUtil;
import com.anyview.service.impl.BaseServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.DocumentException;
import org.dozer.DozerBeanMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.io.IOException;
import java.util.Collections;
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

    @Resource
    private CourseDesignAndKnowledgePointDao courseDesignAndKnowledgePointDao;

    @Resource
    private CourseDesignAndSchoolDao courseDesignAndSchoolDao;

    @Resource
    private CourseDesignWorkDao courseDesignWorkDao;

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

    @Override
    public CourseDesignDto findCourseDesignDto(Long id) {
        // 1.根据id查询出对应的课程设计题对象
        CourseDesign courseDesign = super.find(id);
        // 2.根据课程设计题对象通过mapper映射得到对应的Dto
        DozerBeanMapper mapper = new DozerBeanMapper();
        CourseDesignDto courseDesignDto = mapper.map(courseDesign, CourseDesignDto.class);
        // 3.根据id查询该课程设计题的知识点集合并set进Dto
        List<KnowledgePoint> knowledgePoints = courseDesignAndKnowledgePointDao.findKnowledgePointByCourseDesignId(courseDesign.getId());
        courseDesignDto.setKnowledgePointList(knowledgePoints);
        // 4.同上获取公开学校id
        List<Long> schoolIds = courseDesignAndSchoolDao.getIdByCourseDesignId(id);
        courseDesignDto.setSchoolIds(schoolIds);
        // 5.同上获取公开学校名称
        List<String> schoolNames = courseDesignAndSchoolDao.getNameByCourseDesignId(id);
        courseDesignDto.setSpecificSchools(schoolNames);
        // TODO 以上三个查询都没问题，都查出来正确的数据，报的空指针异常
        // 6.解析xml字符串获取文件内容
        try {
            FileAndXmlProcessor<CourseDesignDto> processor = CDFileAndXmlProcessorUtil.checkLanguageAndGetXmlMaker(courseDesign.getLanguage());
            // TODO bug在此处
            List<FileDto> fileDtos = processor.getFiles(courseDesign.getQuestionContent());
            Collections.sort(fileDtos);
            courseDesignDto.setFiles(fileDtos);
        } catch (DocumentException e) {
            log.error("ERROR", e);
            throw new RuntimeException("系统解析文件异常");
        }
        //添加courseDesignWork
        setCourseDesignWorks(courseDesignDto);
        // 7.返回Dto
        return courseDesignDto;
    }

    private void setCourseDesignWorks(CourseDesignDto courseDesignDto) {
        //通过courseDesignId获取所有工作
        List<CourseDesignWork> courseDesignWorks = courseDesignWorkDao.findByCourseDesignId(courseDesignDto.getId());
        for(CourseDesignWork courseDesignWork : courseDesignWorks) {
            if ("beforeClass".equals(courseDesignWork.getName())) {
                courseDesignDto.setBeforeClass(courseDesignWork.getContent());
            }
            if ("onClass".equals(courseDesignWork.getName())) {
                courseDesignDto.setOnClass(courseDesignWork.getContent());
            }
            if ("afterClass".equals(courseDesignWork.getName())) {
                courseDesignDto.setAfterClass(courseDesignWork.getContent());
            }
        }
    }


}
