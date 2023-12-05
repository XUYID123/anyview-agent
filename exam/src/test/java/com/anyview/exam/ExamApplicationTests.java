package com.anyview.exam;


import com.anyview.exam.dto.StuExamVisualFromExamDto;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@Slf4j
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ExamApplicationTests {


	@Autowired
	private  StuExamVisualFromExamMapper stuExamVisualFromExamMapper;

	@Test
	void contextLoads() {
		System.out.println(stuExamVisualFromExamMapper);
		/*
		List<Integer> cids = new ArrayList<>();


		Integer id1 = 32;
		Integer id2 = 64;
		cids.add(id1);
		cids.add(id2);
		*/
		Integer[] cids = new Integer[3];
		cids[0] = 32;
		cids[1] = 64;
		Integer courseId = 51;
		/*List<StuExamVisualFromStuDto> stuExamVisualFromStuDtos =
				stuExamVisualFromStuMapper.selectDataFromExamAndStudent(cids);

		System.out.println(stuExamVisualFromStuDtos);*/

		List<StuExamVisualFromExamDto> test = stuExamVisualFromExamMapper.test();
		System.out.println(test);
	}

}
