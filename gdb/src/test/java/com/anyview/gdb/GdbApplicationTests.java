package com.anyview.gdb;

import com.anyview.dao.CourseArrangeDao;
import com.anyview.entity.ExerciseVersion;
import com.anyview.gdb.service.AccessControlService;
import org.apache.ibatis.annotations.Param;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.lang.reflect.Field;


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GdbApplicationTests {


	@Autowired
	private CourseArrangeDao courseArrangeDao;

	@Autowired
	private AccessControlService accessControlService;

	@Test
	void contextLoads() {
		ExerciseVersion exerciseVersion = new ExerciseVersion();
		Integer saveMultipleVersionCode = courseArrangeDao.isSaveMultipleVersionCode(6909L, 10665L);
		System.out.println(saveMultipleVersionCode);


	}

	@Test
	void testDI(){
		System.out.println(accessControlService==null);
	}

}
