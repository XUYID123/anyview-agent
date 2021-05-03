package com.anyview.user.provider;

import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * @author pyc
 * @date 2020/11/29 22:49
 */
@Component
public class PropertyProvider implements ApplicationContextAware {
	public static String managerDefaultPassword;

	public static String teacherDefaultPassword;

	public static String studentDefaultPassword;

	public static String classpathOfStudentExcel;

	public static String classpathOfSystemSchoolExcel;

	@Override
	public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
		Environment environment = applicationContext.getEnvironment();
		PropertyProvider.managerDefaultPassword = environment.getProperty("default-password.manager");
		PropertyProvider.teacherDefaultPassword = environment.getProperty("default-password.teacher");
		PropertyProvider.studentDefaultPassword = environment.getProperty("default-password.student");
		PropertyProvider.classpathOfStudentExcel = environment.getProperty("template-classpath.student-excel");
		PropertyProvider.classpathOfSystemSchoolExcel = environment.getProperty("template-classpath.system-school-excel");
	}
}
