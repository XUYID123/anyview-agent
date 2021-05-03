package com.anyview.user;

import com.anyview.user.utils.ApplicationHelper;
import org.junit.jupiter.api.Test;

//@SpringBootTest
class UserApplicationTests {

	@Test
	void contextLoads() throws Exception {
		for (int i = 0; i < 1000; i++) {
			System.out.println(ApplicationHelper.getRandomPassword(6));
		}
	}


}
