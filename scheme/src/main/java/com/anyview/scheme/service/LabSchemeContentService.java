package com.anyview.scheme.service;

import com.anyview.dto.UserInfo;
import com.anyview.entity.LabQuestion;
import com.anyview.entity.LabSchemeContent;
import com.anyview.entity.PracticeQuestion;
import com.anyview.entity.SchemeContentTable;
import com.anyview.scheme.model.dto.PracticeQuestionDto;
import com.anyview.service.BaseService;
import com.github.pagehelper.PageInfo;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 实验作业表内容的service
 * @author fzw
 * @date 2022-05-16 15:46
 */
public interface LabSchemeContentService extends BaseService<Long, LabSchemeContent> {

    /**
     * 批量修改schemeContent
     * @param schemeContents 作业表内容
     * @param userInfo       操作用户
     * @return 修改个数
     */
    Integer updateSchemeContent(List<LabSchemeContent> schemeContents, UserInfo userInfo);

    /**
     * 添加编程题到作业表
     * 编程题分数不需要用户设置，默认100
     * @param schemeId: 作业表id
     * @param questionIds: 题目id
     * @return 添加题目数量
     */
    Integer addLabQuestionToScheme(Long schemeId, List<Long> questionIds, List<Float> scores);

    /**
     * 删除scheme中多个题目
     * @param schemeId schemeId
     * @param questionIdList 题目ids
     */
    void deleteAll(Long schemeId, List<Long> questionIdList);

    /**
     * 获取实验题作业表题目列表
     * @param pageNumber :
     * @param pageSize :
     * @param params :
     * @return 作业表已选题目列表
     */
    PageInfo<LabQuestion> findLabSchemeContent(Integer pageNumber, Integer pageSize, Map<String, Object> params);

    /**
     * 获取某个实验题的所有练习题列表，包含练习题的截至时间
     * @param schemeContentId :
     * @return ：
     */
    List<PracticeQuestionDto> findPracticeQuestionsByLabSchemeContentId(Long schemeContentId);

    /**
     * 更新作业表中练习题的截至时间
     * @param schemeContentId 作业表内容id
     * @param practiceQuestionIds 练习题id
     * @param finishTimes 截至时间
     * @return :
     */
    String updatePracticeQuestionFinishTime(Long schemeContentId, List<Long> practiceQuestionIds, List<Date> finishTimes);

}
