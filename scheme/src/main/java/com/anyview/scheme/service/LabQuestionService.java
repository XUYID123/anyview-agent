package com.anyview.scheme.service;

import com.anyview.dto.FileDto;
import com.anyview.entity.LabPracticeContent;
import com.anyview.entity.LabQuestion;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.model.dto.LabPracticeContentDto;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.model.dto.PracticeQuestionDto;
import com.anyview.service.BaseService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.github.pagehelper.PageInfo;
import org.dom4j.DocumentException;
import org.springframework.web.multipart.MultipartFile;

import java.io.OutputStream;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 实验题service
 * @author fzw
 * @date 2022-05-10 14:58
 */
public interface LabQuestionService  extends BaseService<Long, LabQuestion> {

    /**
     * 获取bankId下的题目excel表格
     * @param outputStream controller层的响应流
     * @param bankId 题库id
     */
    void getLabQuestionExcelFromBankId(OutputStream outputStream, Long bankId);

    /**
     * 解析excel文件获取题目信息
     * @param excel excel文件
     * @return 解析完成的题目对象
     */
    LabQuestionDto getLabQuestionFromExcel(MultipartFile excel, Integer language);

    /**
     * 更新或者添加实验题
     * @param labQuestionDto ：实验题
     */
    void saveQuestion(LabQuestionDto labQuestionDto) throws JsonProcessingException;

    /**
     * 保存多个实验题，在题库解析中会使用
     * @param questionBank 题库
     * @param schoolIds 公开学校
     * @param questions 要添加的实验题
     * @return 更新数目
     */
     Integer saveQuestions(QuestionBank questionBank, List<Long> schoolIds, List<LabQuestionDto> questions) throws JsonProcessingException;

    /**
     * 在实验题中添加practiceQuestion
     * @param labQuestionId :实验题id
     * @param practiceQuestion ： 练习题
     * @return 添加的练习题id
     */
    Long insertOrUpdatePracticeQuestionInLabQuestion(Long labQuestionId, PracticeQuestionDto practiceQuestion) throws JsonProcessingException;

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
    PageInfo<LabQuestion> findPageAnother(Integer pageNumber, Integer pageSize, Map<String, Object> params);


    /**
     * 获取简单的实验题
     * 不包含选项和题干信息
     * @param pageNumber :
     * @param pageSize :
     * @param params :
     * @return :
     */
    PageInfo<LabQuestionDto> findSimpleLabQuestionByPage(Integer pageNumber,
                                                         Integer pageSize, Map<String, Object> params);

    /**
     * 获取实验题下的练习题的下一个名称
     * @param labQuestionName 实验题名称
     * @return 实验题关联的下一个练习题名称
     */
    String getPracticeQuestionNextName(String labQuestionName);

    /**
     * 根据语言类型获取对应的文件内容
     * @param multipartFiles 文件
     * @param language 语言类型
     * @param lastUpdateDates 该文件最近更新时间
     * @return :
     */
    List<FileDto> getFileDtoFromFileAccordingToLanguage(List<MultipartFile> multipartFiles, List<Date> lastUpdateDates, Integer language);

    /**
     * 获取某个作业表关联的所有题目的数目
     * 这里的problemtable的Enabled = 0；
     * @param schemeId 作业表id
     * @return 题目数量
     */
    Long findQuestionCountBySchemeId(Long schemeId);

    /**
     * 获取实验题初始模板
     * @param exerciseId 学生做题数据id
     * @return 初始模板
     */
    List<FileDto> getLabTemplateByExerciseId(Long exerciseId) throws DocumentException;
}
