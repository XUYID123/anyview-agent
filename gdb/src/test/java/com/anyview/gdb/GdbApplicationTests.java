package com.anyview.gdb;

import com.alibaba.druid.sql.visitor.functions.Char;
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
		String str = "aababab";
		int limit = 2;
		if(str==null||limit==0) return ;

		int[] num = new int[26];
		for (int i = 0; i < str.length(); i++) {
			int a  = str.charAt(i)-'a';
			num[a]++;
		}

		StringBuffer sb = new StringBuffer();
		int temp = 25;
		int pre = 24;

		while (temp!=-1){


			//	Integer integer = map.get(temp); //获取第二十五个
			int integer = num[temp]; //获取第二十五个
			char c = (char) (temp + 'a');

			if (integer > limit) { //当大于limit的情况
				for (int i = 0; i < limit; i++) {
					sb.append(c);
				}
				num[temp] = integer - limit;
				//map.replace( temp , integer - limit  );
				while(num[pre]==0||pre == temp) pre--;;
				if ( pre < 0) break;
				c = (char) (pre + 'a');
				sb.append(c);

				num[pre] -= 1;


			}else {

				for (Integer i = 0; i < integer; i++) {
					sb.append(c);
				}
				num[temp] = 0;

				temp--;

			}

		}

		System.out.println(sb.toString());


	}

	@Test
	void testDI(){
		System.out.println(accessControlService==null);
	}

}
