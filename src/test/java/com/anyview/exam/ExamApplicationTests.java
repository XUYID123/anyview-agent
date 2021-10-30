package com.anyview.exam;

import com.anyview.entity.ExamPlan;
import com.anyview.exam.service.ExamPlanService;
import com.anyview.exam.service.Impl.ExamPlanServiceImpl;
import com.anyview.exam.websocket.WebsocketServer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.Objects;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ExamApplicationTests {

	@Autowired
	ExamPlanService examPlanService;

	@Autowired
	private RedisTemplate<String, Object> redisTemplate;

	@Test
	void contextLoads() {

		ExamPlan byClassIdAndVID = examPlanService.findByClassIdAndVID(391L, 35L);
		System.out.println(byClassIdAndVID);
	}

	@Test
	void testRedis(){
		String temp="redis";
		redisTemplate.opsForHash().put("test","test1","redis");
		System.out.println(Objects.equals(temp,redisTemplate.opsForHash().get("test","test1")));
	}
}
