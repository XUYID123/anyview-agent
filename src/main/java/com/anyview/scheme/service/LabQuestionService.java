package com.anyview.scheme.service;

import com.anyview.entity.LabQuestion;
import com.anyview.entity.Question;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.service.BaseService;
import com.github.pagehelper.PageInfo;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 实验题service
 * @author fzw
 * @date 2022-05-10 14:58
 */
public interface LabQuestionService  extends BaseService<Long, LabQuestion> {


    /**
     * 获取到的labQuestion里面的课前预习等内容是还没有经过转换的
     * @param zip 传入的压缩包
     * 目前解析文件规则：
     *    - zip
     *        - file (题目需要编程文件)
     *        - questions.docx （存放课前预习，课堂练习，课后复习，实验题目）
     *        - Attr.xlsx  （存放实验基本信息）
     * @param language 编程语言
     * @return 实验题目
     */
    LabQuestion getLabQuestionFromZip(MultipartFile zip, Integer language);

    /**
     * 更新或者添加实验题
     * @param labQuestionDto ：实验题
     */
    void saveQuestion(LabQuestionDto labQuestionDto);

    /**
     * 获取一个详细的实验题
     * @param id :实验题id
     * @return ：实验题
     */
    LabQuestionDto findLabQuestionDto(Long id);


    /**
     * 作业表选题时的实验题列表查询
     * @param pageNumber :
     * @param pageSize :
     * @param params :
     * @return :
     */
    PageInfo<LabQuestion> findPageAnother(Integer pageNumber,Integer pageSize,  Map<String, Object> params);


}
