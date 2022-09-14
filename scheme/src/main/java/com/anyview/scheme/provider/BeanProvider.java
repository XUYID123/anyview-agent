package com.anyview.scheme.provider;

import com.anyview.dao.*;
import com.anyview.scheme.service.*;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * 提供全局Service
 * @author pyc
 * @date 2020/11/16 11:35
 */
@Component
public class BeanProvider implements ApplicationContextAware {

	public static QuestionBankService questionBankService;

	public static AnalyseResultService analyseResultService;

	public static FileService fileService;

	public static StringRedisTemplate stringRedisTemplate;

	public static PracticeQuestionDao practiceQuestionDao;

	public static LabQuestionService labQuestionService;

	public static PracticeQuestionService practiceQuestionService;

	public static ChapterDao chapterDao;

	public static SectionDao sectionDao;

	public static KnowledgePointDao knowledgePointDao;

	public static KnowledgePointRelationDao knowledgePointRelationDao;
	@Override
	public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
	    fileService = applicationContext.getBean(FileService.class);
		questionBankService = applicationContext.getBean(QuestionBankService.class);
		analyseResultService = applicationContext.getBean(AnalyseResultService.class);
		stringRedisTemplate = applicationContext.getBean(StringRedisTemplate.class);
		practiceQuestionService = applicationContext.getBean(PracticeQuestionService.class);
		practiceQuestionDao = applicationContext.getBean(PracticeQuestionDao.class);
		labQuestionService = applicationContext.getBean(LabQuestionService.class);
		chapterDao = applicationContext.getBean(ChapterDao.class);
		sectionDao = applicationContext.getBean(SectionDao.class);
		knowledgePointDao = applicationContext.getBean(KnowledgePointDao.class);
		knowledgePointRelationDao = applicationContext.getBean(KnowledgePointRelationDao.class);
	}
}
