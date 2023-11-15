package com.anyview.scheme.service;

import com.alibaba.fastjson.JSONObject;
import com.anyview.dto.FileDto;
import com.anyview.entity.CourseDesignQuestion;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.model.dto.CourseDesignQuestionDto;
import com.anyview.service.BaseService;
import com.github.pagehelper.PageInfo;
import org.springframework.web.multipart.MultipartFile;

import java.io.OutputStream;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 课程设计service
 * @author cjm
 * @date 2023-10-17
 */

public interface CourseDesignQuestionService extends BaseService<Long, CourseDesignQuestion> {

    /**
     * 解析excel文件获取题目信息
     * @param excel excel文件
     * @return 解析完成的题目对象
     */
    CourseDesignQuestionDto getCourseDesignQuestionFromExcel(MultipartFile excel, Integer language);

    /**
     * 获取一个课程设计题的详细信息
     * @param id :课程设计题id
     * @return :课程设计题
     */
    CourseDesignQuestionDto findCourseDesignQuestionDto(Long id);

    /**
     * 保存课设题
     *
     * @param questionBank 题库
     * @param schoolIds 学校ids
     * @param questions 保存的问题
     * @return 操作成功的题目数量
     */
    Integer saveQuestions(QuestionBank questionBank, List<Long> schoolIds, List<CourseDesignQuestionDto> questions);

    /**
     * 更新或添加单个课程设计题
     * @param courseDesignQuestionDto 课程设计题
     * */
    void saveQuestion(CourseDesignQuestionDto courseDesignQuestionDto);

    /**
     * 作业表选题时的实验题列表查询
     * @param pageNumber : 页码
     * @param pageSize : 每页条目数
     * @param params : 查询所需参数集合
     * @return : 元素类型为CourseDesignQuestion的分页对象
     */
    PageInfo<CourseDesignQuestion> findPageAnother(Integer pageNumber, Integer pageSize, Map<String, Object> params);

    /**
     * 根据题库id获取简单的课程设计题
     * 不包含选项和题干信息
     * @param pageNumber :页码
     * @param pageSize :每页条目数
     * @param params :查询参数
     * @return :包含课程设计题的分页对象
     */
    PageInfo<CourseDesignQuestionDto> findSimpleCourseDesignQuestionByPage(Integer pageNumber, Integer pageSize, HashMap<String, Object> params);

    /**
     * 获取bankId下的题目excel表格
     * @param outputStream controller层的响应流
     * @param bankId 题库id
     */
    void getCourseDesignQuestionExcelFromBankId(OutputStream outputStream, Long bankId);

    /**
     * 根据语言类型获取对应的文件内容
     * @param multipartFiles 文件
     * @param language 语言类型
     * @param lastUpdateDates 该文件最近更新时间
     * @return : 文件Dto集合
     */
    List<FileDto> getFileDtoFromFileAccordingToLanguage(List<MultipartFile> multipartFiles, List<Date> lastUpdateDates, Integer language);

    /**
     * 保存学生上传的课设题文档
     *
     * @param multipartFile 上传的文件
     * @param exerciseId 练习id
     * @return 可以访问的url路径
     */
    JSONObject saveFile(MultipartFile multipartFile, Long exerciseId);

    /**
     * 删除一个文件
     * @param exerciseId 练习的id
     * @return 是否删除成功
     */
    String deleteFile(Long exerciseId);
}
