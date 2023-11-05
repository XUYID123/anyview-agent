package com.anyview.scheme.service;

import com.anyview.entity.CourseDesignQuestion;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.model.dto.CourseDesignQuestionDto;
import com.anyview.service.BaseService;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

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
}
