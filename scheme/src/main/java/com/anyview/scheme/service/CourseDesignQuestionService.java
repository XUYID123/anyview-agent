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
     * 保存课程设计题目
     *
     * @param questions    解析获取的题目列表
     * @param questionBank 题目对应的题库
     * @param schoolIds    题目对应部分公开的大学id
     * @return 用于传给前端的字符串内容
     */
    Integer saveQuestions(QuestionBank questionBank, List<Long> schoolIds, List<CourseDesignQuestionDto> questions);
}
