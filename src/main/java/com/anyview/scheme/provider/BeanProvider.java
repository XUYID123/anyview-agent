package com.anyview.scheme.provider;

import com.anyview.dao.LabQuestionAndPracticeQuestionDao;
import com.anyview.dao.PracticeQuestionDao;
import com.anyview.entity.PracticeQuestion;
import com.anyview.scheme.service.*;
import org.springframework.beans.BeansException;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.io.File;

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

	public static LabQuestionAndPracticeQuestionDao labQuestionAndPracticeQuestionDao;

	public static PracticeQuestionService practiceQuestionService;
	@Override
	public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
	    fileService = applicationContext.getBean(FileService.class);
		questionBankService = applicationContext.getBean(QuestionBankService.class);
		analyseResultService = applicationContext.getBean(AnalyseResultService.class);
		stringRedisTemplate = applicationContext.getBean(StringRedisTemplate.class);
		practiceQuestionService = applicationContext.getBean(PracticeQuestionService.class);
		practiceQuestionDao = applicationContext.getBean(PracticeQuestionDao.class);
		labQuestionService = applicationContext.getBean(LabQuestionService.class);
		labQuestionAndPracticeQuestionDao = applicationContext.getBean(LabQuestionAndPracticeQuestionDao.class);
	}
}
