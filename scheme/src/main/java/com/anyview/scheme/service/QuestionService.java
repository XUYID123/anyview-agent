package com.anyview.scheme.service;

import com.anyview.dto.FileDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Question;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.model.QuestionListDto;
import com.anyview.service.BaseService;
import com.github.pagehelper.PageInfo;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.OutputStream;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * @author pyc fzw
 * @date 2020/11/7 14:51
 */
public interface QuestionService extends BaseService<Long, Question> {


	/**
	 * 获取bankId下的题目excel表格
	 * @param outputStream controller层的响应流
	 * @param bankId 题库id
	 */
	void getQuestionExcelFromBankId(OutputStream outputStream, Long bankId);
	/**
	 * 根据语言类型获取对应的文件内容
	 * @param multipartFile 文件
	 * @param language 语言类型
	 * @param lastUpdateDate 该文件最近更新时间
	 * @return :
	 */
	FileDto getFileDtoFromFileAccordingToLanguage(MultipartFile multipartFile, Date lastUpdateDate, Integer language);

	/**
	 * 解析excel文件获取题目信息
	 * @param multipartFile excel文件
	 * @return 解析完成的题目对象
	 */
	Question getQuestionFromExcel(MultipartFile multipartFile, Integer language);

	/**
	 * 保存单个题目
	 * 注意：题目中公开程度是在传入前赋值好的
	 * @param schoolIds 部分公开的大学id
	 * @param fileDtos 文件内容
	 * @param userInfo 用户信息
	 * @param question 单个题目
	 * @return
	 */
	void saveQuestion(List<Long> schoolIds, UserInfo userInfo, List<FileDto> fileDtos, Question question);

	/**
	 * 保存多个题目
	 * 注意：题目中公开程度是在传入前赋值好的
	 * @param questionBank 题目对应题库
	 * @param schoolIds 部分公开的大学id
	 * @param userInfo 用户信息
	 * @param questions 题目列表
	 * @return :
	 */
	Long saveQuestions(QuestionBank questionBank, List<Long> schoolIds, UserInfo userInfo, List<Question> questions);




	/**
	 * 找这个作业表关联的所有的题目(schemecontenttable的Enabled=1,还有problemtable的Enabled=1)
	 * @param schemeId:
	 * @return :
	 */
	List<Question> findBySchemeId(Long schemeId);


    /**
     * 作业表选题时的查询
     * @param pageNumber :
     * @param pageSize :
     * @param params :
     * @return :
     */
	PageInfo<Question> findPageAnother(Integer pageNumber,
                                       Integer pageSize,
                                       Map<String, Object> params);

	PageInfo<Question> findByVIDAndPname(Integer pageNumber,Integer pageSize,Map<String, Object> params);

    /**
     * 根据知识点id来获取该知识点所含有的题目
     * @param knowledgePointId 知识点id
     * @return ：与该知识点有关的题目
     */
	List<QuestionListDto> listByKnowledgePoint(Long knowledgePointId);


	/**
	 * 判断题目是否为例题
	 * @param pid
	 * @return
	 */
	int getProblemKind(Long pid);

    /**
     * 通过作业信息的eid来获取
     * @param exerciseId eid
     * @return 原始模板
     */
    String getTemplateByExerciseId(Long exerciseId);


}
