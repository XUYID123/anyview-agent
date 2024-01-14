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
		Map<String, String> watchpoints = new HashMap<>();
		String preWatchPoints = "{\"1\": \"a\", \"2\": \"L->rcd[ i - 1].key\"}";
		watchpoints = JSON.toJavaObject(JSON.parseObject(preWatchPoints), Map.class);
		System.out.println(watchpoints);
		preWatchPoints = "{\"1\": \"a\", \"2\": \"L->rcd[i-1].key\", \"3\": \"L->rcd[ i - 1].key\"}";
		watchpoints = JSON.toJavaObject(JSON.parseObject(preWatchPoints), Map.class);
		System.out.println(watchpoints);

		preWatchPoints = "{\"1\": \"a\", \"2\": \"L->rcd[i-1].key\", \"3\": \"L->rcd[ i - 1].key\"}";
		watchpoints = JSON.toJavaObject(JSON.parseObject(preWatchPoints.replaceAll(" ","")), Map.class);
		System.out.println(watchpoints);
		for (int i = 0; i < watchpoints.size(); i++) {
			String nowAnswer = watchpoints.get(i + 1 + "");

		}


	}

	@Test
	void testDI(){
		System.out.println(accessControlService==null);
	}

}
