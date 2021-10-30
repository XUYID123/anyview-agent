package com.anyview.scheme.service.impl;

import com.anyview.constants.EnumConstants;
import com.anyview.dao.*;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.FileDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.Question;
import com.anyview.entity.QuestionAndKnowledgePoint;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.service.KnowledgePointService;
import com.anyview.scheme.service.QuestionAndKnowledgePointService;
import com.anyview.scheme.service.QuestionBankService;
import com.anyview.scheme.service.QuestionService;
import com.anyview.scheme.service.excel.question.GenerateQuestionsExcel;
import com.anyview.scheme.service.excel.questionBank.ExcelAnalyseUtil;
import com.anyview.scheme.service.excel.questionBank.FileAndXmlProcessorUtil;
import com.anyview.scheme.util.ZipFileUtil;
import com.anyview.scheme.service.excel.questionBank.fileandxmlprocessor.FileAndXmlProcessor;
import com.anyview.service.impl.BaseServiceImpl;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.DocumentException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import javax.annotation.PostConstruct;
import java.io.IOException;
import java.io.OutputStream;
import java.util.*;

/**
 * @author pyc
 * @date 2020/11/7 14:51
 */
@Slf4j
@Service
@Transactional
public class QuestionServiceImpl extends BaseServiceImpl<Long, Question> implements QuestionService {

	@Autowired
	private QuestionDao questionDao;

	@Autowired
	private SchoolDao schoolDao;

	@Autowired
	private QuestionAndSchoolDao questionAndSchoolDao;

	@Autowired
	private QuestionAndKnowledgePointDao questionAndKnowledgePointDao;

	@Autowired
	private KnowledgePointDao knowledgePointDao;

	@Autowired
	private KnowledgePointService knowledgePointService;

	@Autowired
	private QuestionAndKnowledgePointService questionAndKnowledgePointService;

	@Autowired
	private SchemeContentTableDao schemeContentTableDao;

	@Autowired
	private ExerciseDao exerciseDao;

	@Autowired
	private QuestionBankService questionBankService;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = questionDao;
	}

	@Override
	public Question find(Long id) {
		Question question = super.find(id);

		//根据id获取知识点中间表，根据中间表获取知识点列表
		List<QuestionAndKnowledgePoint> questionAndKnowledgePoints = questionAndKnowledgePointService.findList("pid", question.getId());
		List<KnowledgePoint> knowledgePoints = new LinkedList<>();
		for (QuestionAndKnowledgePoint questionAndKnowledgePoint : questionAndKnowledgePoints) {
			KnowledgePoint knowledgePoint = knowledgePointService.find(questionAndKnowledgePoint.getKid());
			knowledgePoint.setWeight(questionAndKnowledgePoint.getWeight());
			knowledgePoints.add(knowledgePoint);
		}
		question.setKnowledgePointList(knowledgePoints);
		List<String> stringList = new LinkedList<>();
		String schoolIdsString = question.getSchoolIdsString();
		if (schoolIdsString != null) {
			stringList = Arrays.asList(schoolIdsString.split(","));
		}
		question.setSchoolIds(stringList);

		//解析xml字符串获取文件内容
		try {
			List<FileDto> files = FileAndXmlProcessorUtil.checkLanguageAndGetXmlMaker(question.getLanguage()).getFiles(questionDao.findContentById(id));
			Collections.sort(files);
			question.setFiles(files);
		} catch (DocumentException e) {
            log.error("ERROR", e);
			throw new RuntimeException("系统解析文件异常");
		}

		return question;
	}

	@Override
	public void getQuestionExcelFromBankId(OutputStream outputStream, Long bankId) {
		GenerateQuestionsExcel.generate(outputStream, questionDao.findSimpleQuestionByBankId(bankId));
	}

	@Override
	public FileDto getFileDtoFromFileAccordingToLanguage(MultipartFile multipartFile,Date lastUpdateDate, Integer language) {
		try {
			if (multipartFile.getSize() == 0) {
				throw new RuntimeException("该文件大小为0，添加失败");
			}

			return FileAndXmlProcessorUtil.checkLanguageAndGetXmlMaker(language)
					.getFileValue(multipartFile.getOriginalFilename(), lastUpdateDate, multipartFile.getInputStream());
		} catch (IOException e) {
			log.error("ERROR", e);
			throw new RuntimeException("系统异常");
		}
	}

	@Override
	public Question getQuestionFromExcel(MultipartFile multipartFile){

		//判断文件是否为excel文件
		String xlsExcel = "xls";
		String xlsxExcel = "xlsx";
		if (!ZipFileUtil.isType(Objects.requireNonNull(multipartFile.getOriginalFilename()),xlsExcel) &&
				!ZipFileUtil.isType(Objects.requireNonNull(multipartFile.getOriginalFilename()),xlsxExcel)) {
			throw new RuntimeException("传入的文件不是excel文件,获取题目信息失败");
		}
		try {
			//解析获取文件
			Question question = ExcelAnalyseUtil.invoke(multipartFile.getInputStream());

			//查找该题目对应知识点的具体内容
			List<KnowledgePoint> knowledgePointList = question.getKnowledgePointList();
			List<KnowledgePoint> knowledgePointListWithConcreteContent = new LinkedList<>();
			knowledgePointList.forEach(knowledgePoint -> {
				String number = knowledgePoint.getNumber();
				//根据excel表格中知识点的编号获取知识点
				//从数据库中找是否有该知识点 若没有则报错 有则获取到并添加到新列表
				KnowledgePoint knowledgeFindByNumber = knowledgePointService.find("number",number);
				if (knowledgeFindByNumber == null) {
					throw new RuntimeException("找不到编号为["+ number +"]的知识点");
				}
				//赋值原先的权重
				knowledgeFindByNumber.setWeight(knowledgePoint.getWeight());
				knowledgePointListWithConcreteContent.add(knowledgeFindByNumber);
			});
			//重新赋值
			question.setKnowledgePointList(knowledgePointListWithConcreteContent);
			return question;
		} catch (IOException e) {
            log.error("ERROR", e);
			throw new RuntimeException("获取excel中题目信息出现系统异常");
		}
	}

	@Override
	public void saveQuestion(List<Long> schoolIds, UserInfo userInfo, List<FileDto> fileDtos, Question question) {
		Long questionId = question.getId();
		//无论更新还是添加都需要赋值的信息
		Date date = new Date();
		question.setUpdatedDate(date);
		question.setUpdatePersonId(userInfo.getId());
		question.setUpdatePersonRoleId(userInfo.getRoleId());
		question.setEnabled(true);
		question.setPublicLevel(getRealPublicLevel(question.getPublicLevel(),schoolIds));
		//获取文件dto 生成xml字符串
		FileAndXmlProcessor xmlMaker = FileAndXmlProcessorUtil.checkLanguageAndGetXmlMaker(question.getLanguage());
		xmlMaker.checkAndGetValidFileDtos(fileDtos,question.getName());
		xmlMaker.makeXml(question,fileDtos);

		//判断题目在题库中是否有重名现象
		Map<String,Object> prams = new HashMap<>(2);
		prams.put("bankId",question.getBankId());
		prams.put("name",question.getName());
		Question findQuestion = super.find(prams);
		//找到了对应题库其对应的id与传入id不相同，则说明有冲突（更新冲突和添加冲突）
		if (findQuestion != null && !findQuestion.getId().equals(questionId)) {
			throw new RuntimeException("该题库已存在名为["+question.getName()+"]的题目");
		}

		//更新题目时 题目id不为null 要删除与原有的学校关系后判断若为部分公开则再添加关系
		if (question.getId() != null) {
			questionDao.update(question);
			delAndInsRelBetweenSchoolAndQuestion(question,schoolIds);
		} else {
		//添加题目时 题目id为null 若为部分公开则再添加关系
			//只有添加时才需赋值的信息
			question.setCreatedDate(date);
			question.setCreatePersonId(userInfo.getId());
			question.setCreatePersonRoleId(userInfo.getRoleId());
			questionDao.insert(question);

			//若部分公开 则添加题目和大学的中间表关系
			if (Objects.requireNonNull(question.getPublicLevel()).equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
				questionAndSchoolDao.insertRelBetweenQuestionAndSchool(question.getId(),schoolIds);
			}
			//若本校公开 则添加题目和大学的中间表关系
			QuestionBank questionBank = questionBankService.find(question.getBankId());
			if (Objects.requireNonNull(question.getPublicLevel()).equals(EnumConstants.publiclevelEnum.ownSchoolOpen.getValue())) {
				questionAndSchoolDao.insertRelBetweenQuestionAndSchool(question.getId(),Collections.singletonList(questionBank.getSchoolId()));
			}
		}

		//先删除该题目所对应的所有知识点关系后添加知识点
		modifyRelBetweenQuestionAndKnowledgePoint(question);
	}

	@Override
	public Long saveQuestions(QuestionBank questionBank, List<Long> schoolIds, UserInfo userInfo, List<Question> questions) {
		//根据题库id获取数据库中题目列表
		Map<String,Object> params = new HashMap<>(1);
		params.put("bankId",questionBank.getId());
		List<Question> questionsInDb = questionDao.findByParams(params);

		//获取新插入数量
		//根据获取到的题目列表 双重循环判断更新条数
		long updateNum = questions.stream().filter(question -> {
			//无论更新还是添加都需要赋值的信息
			Date date = new Date();
			question.setUpdatedDate(date);
			question.setUpdatePersonId(userInfo.getId());
			question.setUpdatePersonRoleId(userInfo.getRoleId());
			question.setEnabled(true);

			//批量操作时，存在同名视为更新，反之视为添加
			//找到同名的题目则不过滤计入更新数量 最终到更新题目到数据库中去
			for (Question questionInDb : questionsInDb) {
				if (questionInDb.getName().equals(question.getName())) {

					//获取需要更新的题目的id 并进行赋值
					Map<String,Object> findUpdateQuestionParams = new HashMap<>(2);
					findUpdateQuestionParams.put("bankId",questionBank.getId());
					findUpdateQuestionParams.put("name",question.getName());
					Long findUpdateQuestionId = questionDao.findByParams(findUpdateQuestionParams).get(0).getId();
					question.setId(findUpdateQuestionId);
					questionDao.update(question);

					//添加题目和大学的中间表关系
					delAndInsRelBetweenSchoolAndQuestion(question,schoolIds);
					return true;
				}
			}
			//只有添加时才需赋值的信息
			question.setCreatedDate(date);
			question.setCreatePersonId(userInfo.getId());
			question.setCreatePersonRoleId(userInfo.getRoleId());

			//找不到同名的题目则过滤 并添加入数据库的列表中去
			questionDao.insert(question);
			//若部分公开 则添加题目和大学的中间表关系
			if (Objects.requireNonNull(question.getPublicLevel()).equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
				questionAndSchoolDao.insertRelBetweenQuestionAndSchool(question.getId(),schoolIds);
			}
			//若本校公开 则添加题目和大学的中间表关系
			if (Objects.requireNonNull(question.getPublicLevel()).equals(EnumConstants.publiclevelEnum.ownSchoolOpen.getValue())) {
				questionAndSchoolDao.insertRelBetweenQuestionAndSchool(question.getId(),Collections.singletonList(questionBank.getSchoolId()));
			}
			//添加题目则过滤掉不计入更新数量
			return false;
		}).count();


		//添加知识点关系
		for (Question question : questions) {
			modifyRelBetweenQuestionAndKnowledgePoint(question);
		}

		return updateNum;
	}

	@Override
	public Long deleteAll(List<Long> ids) {
		//判断测试表和作业表中是否有使用中的题目
		for (Long id : ids) {
			if (exerciseDao.countExercisesByQuestionIdOrBankId(id,null) != 0 ||
					schemeContentTableDao.countSchemeByQuestionIdOrBankId(id,null) != 0) {
				Question question = questionDao.find(id);
				throw new RuntimeException("题目["+ question.getName() +"]正在被使用正在被使用中，不能删除！");
			}
		}
		return super.deleteAll(ids);
	}

	@Override
	public AnyviewPageInfo<Question> findByPage(Integer pageNumber, Integer pageSize, Map<String, Object> params) {
		Page page = PageHelper.startPage(pageNumber,pageSize);
		List<Question> questions = questionDao.findByPage(params);
		return new AnyviewPageInfo<>(questions);
	}

	@Override
	public Boolean ifQuestionNameContain(String questionName, Long questionId) {
		Question findQuestion = super.find("name", questionName);
		//找不到说明没有对应题库
		if (findQuestion == null) {
			return false;
		}
		//找到了对应题库其对应的id与传入id不相同，则说明有冲突（更新冲突和添加冲突）
		return !findQuestion.getId().equals(questionId);
	}


	@Override
	public String findContentById(Long pk) {
		return questionDao.findContentById(pk);
	}

	@Override
	public List<Question> findBySchemeId(Long schemeId) {
		return questionDao.findBySchemeId(schemeId);
	}

	@Override
	public List<Question> findByBankId(Long bankId) {
		return questionDao.findByBankId(bankId);
	}

	@Override
	public List<Question> findAllFieldsByVID(Long schemeId) {
		return questionDao.findBySchemeId(schemeId);
	}

	@Override
	public PageInfo<Question> findPageAnother(Integer pageNumber, Integer pageSize, Map<String, Object> params) {
		AnyviewPageable pageable=new AnyviewPageable(pageNumber,pageSize,params);
		if (pageable.isPageable()) {
			/**
			 * 什么时候会导致不安全的分页？
			 * 官方文档: https://github.com/pagehelper/Mybatis-PageHelper/blob/master/wikis/en/HowToUse.md#4-%E4%BB%80%E4%B9%88%E6%97%B6%E5%80%99%E4%BC%9A%E5%AF%BC%E8%87%B4%E4%B8%8D%E5%AE%89%E5%85%A8%E7%9A%84%E5%88%86%E9%A1%B5
			 */
			PageHelper.startPage(pageable.getPageNumber(), pageable.getPageSize());
		}
		List<Question> questionList=questionDao.findByPageAnother(pageable.getParams());
		if(params.get("questionBankName")!=null && !Objects.equals(params.get("questionBankName"),"") && params.get("schemeId")!=null){
			List<Question> questionsInScheme=questionDao.findBySchemeId((Long)params.get("schemeId"));
			questionList.forEach(question -> {questionsInScheme.forEach(questionInScheme ->{
				if (Objects.equals(question.getId(),questionInScheme.getId())){
					question.setSelected(true);
				}
			});});
		}
		return new PageInfo<>(questionList);
	}

	@Override
	public PageInfo<Question> findByVIDAndPname(Integer pageNumber,Integer pageSize,Map<String, Object> params) {
		//创建对象时已经检查了是否分页安全
		AnyviewPageable anyviewPageable=new AnyviewPageable(pageNumber,pageSize,params);

		PageHelper.startPage(pageNumber,pageSize);

		return new AnyviewPageInfo<>(questionDao.findByVIDAndPname(params));
	}


	/**
	 * 处理传入的题库的公开程度于其传入的学校id冲突的情况(批量操作的时候是不需要该操作的，因为为题库添加时已经检测了一次，题目会继承其内容)
	 * 传入id数组长度为0时，默认设置为完全不公开
	 * 长度不为0时，若全选则认为是完全公开，否则就为部分公开
	 * @param publicLevel 题目公开程度
	 * @param schoolIds 部分公开的大学id列表
	 */
	@Override
	public Integer getRealPublicLevel(Integer publicLevel,List<Long> schoolIds) {
		if (EnumConstants.publiclevelEnum.schoolOpen.getValue() == publicLevel) {
			//获取所有大学的数量
			Integer allSchools = schoolDao.countAllSchools();
			//如果传入大学id列表长度为所有学校的数量 就改成全部公开
			if (allSchools.equals(schoolIds.size())) {
				//全部公开不需要存对应关系 所以清空内容
				return EnumConstants.publiclevelEnum.openAll.getValue();
			} else if (schoolIds.size() == 0) {
				//传入的学校id列表长度为0则返回完全保密对应值
				return EnumConstants.publiclevelEnum.secrecy.getValue();
			} else {
				//否则设为部分公开
				return EnumConstants.publiclevelEnum.schoolOpen.getValue();
			}
		} else {
			//其他情况一律清空schoolIds
			return publicLevel;
		}
	}

	/**
	 * 修改题目与学校的关系 （先删除再增加）
	 * @param question 题目对象
	 * @param schoolIds 部分公开学校id
	 */
	private void delAndInsRelBetweenSchoolAndQuestion(Question question,List<Long> schoolIds) {
		Long questionId = question.getId();
		questionAndSchoolDao.delRelBetweenQuestionAndSchoolByQid(questionId);
		//若为部分公开则需添加关系内容
		if (Objects.requireNonNull(question.getPublicLevel()).equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
			questionAndSchoolDao.insertRelBetweenQuestionAndSchool(questionId,schoolIds);
		}
		//若本校公开 则添加题目和大学的中间表关系
		QuestionBank questionBank = questionBankService.find(question.getBankId());
		if (Objects.requireNonNull(question.getPublicLevel()).equals(EnumConstants.publiclevelEnum.ownSchoolOpen.getValue())) {
			questionAndSchoolDao.insertRelBetweenQuestionAndSchool(question.getId(),Collections.singletonList(questionBank.getSchoolId()));
		}
	}

	/**
	 * 增改题目的时候先删除知识点后再添加知识点
	 * @param question 获取的题目
	 */
	private void modifyRelBetweenQuestionAndKnowledgePoint(Question question) {
		questionAndKnowledgePointDao.deleteByPid(question.getId());

		QuestionAndKnowledgePoint questionAndKnowledgePoint = new QuestionAndKnowledgePoint();

		//判断知识点是否合理
        knowledgePointIsExist(question);
		//遍历知识点集合
		List<KnowledgePoint> knowledgePointList = question.getKnowledgePointList();
		for (KnowledgePoint knowledgePoint : knowledgePointList) {
			//根据知识点number获取知识点的id
            Map<String, String> map = Collections.singletonMap("number", knowledgePoint.getNumber());
			KnowledgePoint findKnowledge = knowledgePointDao.findByParams(map).get(0);
			//设置中间表内容
			questionAndKnowledgePoint.setKid(findKnowledge.getId());
			questionAndKnowledgePoint.setWeight(knowledgePoint.getWeight());
			questionAndKnowledgePoint.setPid(question.getId());
			//添加知识点关系
			questionAndKnowledgePointDao.insert(questionAndKnowledgePoint);
		}
	}

    /**
     * 用于判断知识点是否都是存在于数据库中，且名称对应
     */
	private void knowledgePointIsExist (Question question) {
	    boolean flag = true;
	    StringBuilder massage = new StringBuilder();
        //判断知识点集合是否存在
        List<KnowledgePoint> knowledgePoints = question.getKnowledgePointList();
        //判断是否存在的知识点集合
        for (KnowledgePoint knowledgePoint : knowledgePoints) {
            List<KnowledgePoint> points = knowledgePointDao.findByParams(Collections.singletonMap("number", knowledgePoint.getNumber()));
            if (points.size() <= 0) {
                //知识点不存在则添加信息
                massage.append("找不到题目[").
                        append(question.getName()).
                        append("]number为[").
                        append(knowledgePoint.getNumber()).
                        append("]的知识点\n");
                flag = false;
            }
        }
        if (!flag) {
            throw new RuntimeException(massage.toString());
        }
    }
}
