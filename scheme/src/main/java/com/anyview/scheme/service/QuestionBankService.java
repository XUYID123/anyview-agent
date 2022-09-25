package com.anyview.scheme.service;

import com.anyview.dto.UserInfo;
import com.anyview.entity.Question;
import com.anyview.entity.QuestionBank;
import com.anyview.service.BaseService;
import com.github.pagehelper.PageInfo;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.List;
import java.util.Map;

/**
 * @author dada fzw
 * @date 2020/11/18-23:06
 */
public interface QuestionBankService extends BaseService<Long, QuestionBank> {

        /**
         * 插入题目
         * @param zip 题库文件
         * @param questionBank 题库对象
         * @param schoolIds 大学id列表
         * @param userInfo 用户信息
         * @return 增加和更新的数目
         */
    String insertQuestionBank(File zip, QuestionBank questionBank, UserInfo userInfo, List<Long> schoolIds);

    /**
     * 更新题目
     * @param zip 题库文件
     * @param questionBank 题库对象
     * @param schoolIds 大学id列表
     * @param userInfo 用户信息
     * @return 增加和更新的数目
     */
    String updateQuestionBank(File zip, QuestionBank questionBank, UserInfo userInfo, List<Long> schoolIds);


    /**
     * 根据题库名称和id判断题库名称是否重复
     * @param name 题库名称
     * @param id 题库id
     * @return :
     */
    Boolean ifQuestionBankNameContain(String name, Long id);

    /**
     * 获取详细的题库信息，包括SchoolIds
     * 专门给QuestionBankController.getBankByBankId添加的
     * @param id 题库id
     * @return :
     */
    QuestionBank findDetailQuestionBank(Long id);

    /**
     * 题库更改时需要删除的缓存
     * @param id 题库id
     * @return 是否删除成功
     */
    void deleteCache(Long id);

}
