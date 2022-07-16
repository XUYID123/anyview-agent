package com.anyview.scheme.provider;

import com.anyview.scheme.service.*;
import org.springframework.beans.BeansException;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * 提供全局Service
 * @author pyc
 * @date 2020/11/16 11:35
 */
@Component
public class BeanProvider implements ApplicationContextAware {

	public static TeacherService teacherService;

	public static ManagerService managerService;

	public static StudentService studentService;

	public static SchoolService schoolService;

	public static CollegeService collegeService;

	public static MajorService majorService;

	public static ClassService classService;

	public static QuestionService questionService;

	public static QuestionBankService questionBankService;

	public static ExerciseService exerciseService;

	public static CourseArrangeService courseArrangeService;

	public static CourseArrangeAndSchemeService courseArrangeAndSchemeService;

	public static AnalyseResultService analyseResultService;

	public static RestTemplate restTemplate;

	public static StringRedisTemplate stringRedisTemplate;

	@Override
	public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
		teacherService = applicationContext.getBean(TeacherService.class);
		managerService = applicationContext.getBean(ManagerService.class);
		studentService = applicationContext.getBean(StudentService.class);
		schoolService = applicationContext.getBean(SchoolService.class);
		collegeService = applicationContext.getBean(CollegeService.class);
		majorService = applicationContext.getBean(MajorService.class);
		classService = applicationContext.getBean(ClassService.class);
		questionBankService = applicationContext.getBean(QuestionBankService.class);
		questionService = applicationContext.getBean(QuestionService.class);
		exerciseService = applicationContext.getBean(ExerciseService.class);
		courseArrangeService = applicationContext.getBean(CourseArrangeService.class);
		courseArrangeAndSchemeService = applicationContext.getBean(CourseArrangeAndSchemeService.class);
		analyseResultService = applicationContext.getBean(AnalyseResultService.class);
		restTemplate = applicationContext.getBean(RestTemplate.class);
		stringRedisTemplate = applicationContext.getBean(StringRedisTemplate.class);
	}
}
