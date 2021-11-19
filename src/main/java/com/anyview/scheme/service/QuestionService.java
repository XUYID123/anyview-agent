package com.anyview.scheme.service;

import com.anyview.dto.FileDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Question;
import com.anyview.entity.QuestionBank;
import com.anyview.service.BaseService;
import com.github.pagehelper.PageInfo;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.OutputStream;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * @author pyc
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
	 * @return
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
	void saveQuestion(List<Long> schoolIds, UserInfo userInfo, List<FileDto> fileDtos,Question question);

	/**
	 * 保存多个题目
	 * 注意：题目中公开程度是在传入前赋值好的
	 * @param questionBank 题目对应题库
	 * @param schoolIds 部分公开的大学id
	 * @param userInfo 用户信息
	 * @param questions 题目列表
	 * @return
	 */
	Long saveQuestions(QuestionBank questionBank, List<Long> schoolIds, UserInfo userInfo, List<Question> questions);


	/**
	 * 获取正确的公开级别
	 * @param publicLevel 公开级别
	 * @param schoolIds 学校id列表
	 * @return 正确的公开级别的值
	 */
	Integer getRealPublicLevel(Integer publicLevel,List<Long> schoolIds);

		/**
         * 判断题目名称是否存在了
         * @param questionName 题目名
         * @param questionId 题目id
         * @return
         */
	Boolean ifQuestionNameContain(String questionName, Long questionId);

	String findContentById(Long pk);

	/**
	 * 找这个作业表关联的所有的题目(schemecontenttable的Enabled=1,还有problemtable的Enabled=1)
	 * @param schemeId
	 * @return
	 */
	List<Question> findBySchemeId(Long schemeId);

	/**
	 * 找这个题库关联的所有的题目(Enabled=1)
	 * @param bankId
	 * @return
	 */
	List<Question> findByBankId(Long bankId);

	List<Question> findAllFieldsByVID(Long schemeId);
	PageInfo<Question> findPageAnother(Integer pageNumber,
									   Integer pageSize,
									   Map<String, Object> params);


	PageInfo<Question> findByVIDAndPname(Integer pageNumber,Integer pageSize,Map<String, Object> params);
}
