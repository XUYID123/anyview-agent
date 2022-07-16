package com.anyview.gateway;


import com.anyview.dto.UserInfo;

import com.anyview.utils.MapUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;

@SpringBootTest
class GatewayApplicationTests {

	@Test
	void contextLoads() throws JsonProcessingException {
		System.out.println(new String(new ObjectMapper().writeValueAsBytes(new UserInfo())));

	}

}
