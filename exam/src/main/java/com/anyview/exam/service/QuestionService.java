package com.anyview.exam.service;

import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.dto.WorktableQuestion;
import com.anyview.entity.Question;
import com.anyview.service.BaseService;
import com.github.pagehelper.PageInfo;

import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/12
 */
public interface QuestionService extends BaseService<Long, Question> {

    List<WorktableQuestion> findByWorkingTableVid(Long vId);

    List<Question> findBySchemeId(Long schemeId);

    ResultDto updateQuestion(Question question);



}
