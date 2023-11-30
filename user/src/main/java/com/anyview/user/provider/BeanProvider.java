package com.anyview.user.provider;

import com.anyview.dao.CourseDesignExerciseDao;
import com.anyview.entity.PracticeQuestionExercise;
import com.anyview.user.service.*;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Component;

import javax.servlet.ServletContext;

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

	public static PracticeQuestionService practiceQuestionService;

	public static ExerciseService exerciseService;

	public static PracticeExerciseService practiceExerciseService;

	public static LabExerciseService labExerciseService;

	public static CourseDesignExerciseService courseDesignExerciseService;

	public static CourseArrangeService courseArrangeService;

	public static CourseArrangeAndSchemeService courseArrangeAndSchemeService;

	public static SchemeService schemeService;

	public static JavaMailSenderImpl javaMailSender;

	public static ServletContext servletContext;

	public static StringRedisTemplate stringRedisTemplate;

	public static RedisTemplate<String,Object> redisTemplate;

	public static ClassAndStudentService classAndStudentService;

	public static ScoreTableService scoreTableService;

	public static CourseDesignScoreService courseDesignScoreService;

	@Override
	public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
		teacherService = applicationContext.getBean(TeacherService.class);
		managerService = applicationContext.getBean(ManagerService.class);
		studentService = applicationContext.getBean(StudentService.class);
		schoolService = applicationContext.getBean(SchoolService.class);
		collegeService = applicationContext.getBean(CollegeService.class);
		majorService = applicationContext.getBean(MajorService.class);
		classService = applicationContext.getBean(ClassService.class);
		questionService = applicationContext.getBean(QuestionService.class);
		exerciseService = applicationContext.getBean(ExerciseService.class);
		practiceExerciseService = applicationContext.getBean(PracticeExerciseService.class);
		labExerciseService = applicationContext.getBean(LabExerciseService.class);
		courseDesignExerciseService = applicationContext.getBean(CourseDesignExerciseService.class);
		courseArrangeService = applicationContext.getBean(CourseArrangeService.class);
		courseArrangeAndSchemeService = applicationContext.getBean(CourseArrangeAndSchemeService.class);
		schemeService = applicationContext.getBean(SchemeService.class);
		servletContext = applicationContext.getBean(ServletContext.class);
		javaMailSender = applicationContext.getBean(JavaMailSenderImpl.class);
		stringRedisTemplate = applicationContext.getBean(StringRedisTemplate.class);
		redisTemplate = applicationContext.getBean("redisTemplate",RedisTemplate.class);
		practiceQuestionService = applicationContext.getBean(PracticeQuestionService.class);
		classAndStudentService = applicationContext.getBean(ClassAndStudentService.class);
		scoreTableService = applicationContext.getBean(ScoreTableService.class);
		courseDesignScoreService  = applicationContext.getBean(CourseDesignScoreService.class);
	}
}
