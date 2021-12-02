package com.anyview.scheme.service;

import com.anyview.dao.PracticeQuestionBankDao;
import com.anyview.dto.ResultDto;
import com.anyview.entity.PracticeQuestion;
import com.anyview.entity.PracticeQuestionBank;
import com.anyview.scheme.model.ListPracticeQuestionBankDto;
import com.anyview.scheme.model.PracticeQuestionBankDto;
import com.anyview.service.BaseService;
import com.github.pagehelper.PageInfo;

import java.util.List;

/**
 * 联系题库的service
 * @author fzw
 * @date 2021-11-14 20:50
 */
public interface PracticeQuestionBankService extends BaseService<Long, PracticeQuestionBank> {


    /**
     * 删除多个练习题库，
     * 并删除与之关联的练习题等
     *
     * @param ids 练习题库的id
     * @return 删除信息
     */
    String deletes(List<Long> ids);

    /**
     * @param practiceQuestionBank :添加的练习题库信息
     * @param schoolIds            :公开的学校
     * @return 更新或添加信息
     */
    ResultDto updateOrInsert(PracticeQuestionBank practiceQuestionBank, List<Long> schoolIds);

    /**
     * 根据题库id来获取题库
     *
     * @param id 题库id
     * @return :
     */
    PracticeQuestionBankDto get(Long id);

    /**
     * 获取题库列表，包含公开学校
     * @param pageSize ：
     * @param pageNumber :
     * @param listPracticeQuestionBankDto :
     * @return :
     */
    PageInfo<PracticeQuestionBankDto> listQuestionBank(Integer pageSize,
                                                       Integer pageNumber,
                                                       ListPracticeQuestionBankDto listPracticeQuestionBankDto);
}