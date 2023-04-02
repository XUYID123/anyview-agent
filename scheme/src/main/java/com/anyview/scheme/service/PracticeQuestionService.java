package com.anyview.scheme.service;

import com.anyview.dto.ResultDto;
import com.anyview.entity.LabQuestion;
import com.anyview.entity.OptionSelect;
import com.anyview.entity.PracticeQuestion;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.model.dto.PracticeQuestionDto;
import com.anyview.service.BaseService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.github.pagehelper.PageInfo;

import javax.servlet.ServletOutputStream;
import java.util.List;
import java.util.Map;


/**
 * 单个练习题目的service
 * @author fzw
 * @date 2021-11-05 20:22
 */
public interface PracticeQuestionService extends BaseService<Long, PracticeQuestion> {

    /**
     * 获取bankId下的题目excel表格
     * @param outputStream controller层的响应流
     * @param bankId 题库id
     */
    void getPracticeQuestionExcelFromBankId(ServletOutputStream outputStream, Long bankId);

    /**
     * 更新或插入一个练习题
     *
     * @param practiceQuestion 要插入的练习题
     * @return :
     */
    ResultDto<?> updateOrInsert(PracticeQuestionDto practiceQuestion) throws JsonProcessingException;

    /**
     * 教师立即添加一个练习题
     * 立即添加的题目一定是私有的，并且不关联任何题库，需要添加知识点
     *
     * @param practiceQuestionDto 要添加的练习题
     * @return ：
     */
    Long instantlyAdd(PracticeQuestionDto practiceQuestionDto) throws JsonProcessingException;

    /**
     * 删除多个练习题
     *
     * @param practiceQuestionIds :
     * @return :
     */
    String deletes(List<Long> practiceQuestionIds);


    /**
     * 根据练习题id获取详细的练习题信息
     *
     * @param id id
     * @return 详细的练习题信息
     */
    PracticeQuestionDto findPracticeQuestionDto(Long id) throws JsonProcessingException;


    /**
     * 获取简单的练习题
     * 不包含选项和题干信息
     *
     * @param pageNumber :
     * @param pageSize   :
     * @param params     :
     * @return :
     */
    PageInfo<PracticeQuestionDto> findSimplePracticeQuestionByPage(Integer pageNumber, Integer pageSize, Map<String, Object> params);

    /**
     * 根据用户来获取他所创建的练习题
     *
     * @return :用于做列表的练习题
     */
    List<PracticeQuestion> findByUser();


    /**
     * 在练习中修改题目
     *
     * @param practiceQuestionDto 更新练习题
     *                            注：practiceId如果有，说明是在发布练习以后修改，如果无，则是在添加练习时修改
     *                            任何更新都只更新已存在的特有的练习题，因为已经被选出来的题目就是副本
     * @return 新题目id
     */
    Long updateInPractice(PracticeQuestionDto practiceQuestionDto) throws JsonProcessingException;

    /**
     * 检验选择题选项,答案是否符合规定
     * @param practiceQuestionDto :
     * @return :
     */
    String checkPracticeQuestionOptionSelect(PracticeQuestionDto practiceQuestionDto);


}
