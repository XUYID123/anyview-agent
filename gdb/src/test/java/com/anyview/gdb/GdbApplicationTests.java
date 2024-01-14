package com.anyview.gdb;

import com.alibaba.fastjson.JSON;
import com.anyview.dao.CourseArrangeDao;
import com.anyview.entity.ExerciseVersion;
import com.anyview.gdb.service.AccessControlService;
import org.apache.ibatis.annotations.Param;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.annotation.Resource;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GdbApplicationTests {


	@Resource
	private CourseArrangeDao courseArrangeDao;

	@Autowired
	private AccessControlService accessControlService;

	@Test
	void contextLoads() {
		String str = "DC06PE40";
		int num = Integer.parseInt(str.substring(6,9));
		System.out.println(num);


	}

	@Test
	void testDI(){
		System.out.println(accessControlService==null);
	}

}
