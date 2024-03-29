package com.anyview.exam;


import com.anyview.constants.PracticeEnum;
import com.anyview.dao.ExerciseDao;
import com.anyview.dao.PracticeExerciseDao;
import com.anyview.dao.PracticeExerciseScoreDao;
import com.anyview.dao.QuestionDao;
import com.anyview.dto.ResultDto;
import com.anyview.entity.*;
import com.anyview.exam.dao.ExcelMapper;
import com.anyview.exam.dto.ExcelData;
import com.anyview.exam.dto.ExcelResult;
import com.anyview.exam.dto.StuExamVisualFromExamDto;
import com.anyview.exam.service.ExcelService;
import com.anyview.exam.service.PracticeExerciseService;
import com.anyview.exam.service.QuestionService;
import com.anyview.exam.util.ExcelUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.annotations.Mapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.annotation.Resource;
import java.util.*;

@Slf4j
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ExamApplicationTests {

	@Resource
	private ExcelMapper excelMapper;


	@Resource
	private ExcelService excelService;

	@Test
	void contextLoads() {
		Integer courseId= 20;
		String date = "2024:01:01";
		List<Integer> list = excelService.getVidListByCourseId(courseId, date,Math.toIntExact(14));
		List<ExcelData> excelByScore = excelService.getExcelByScore(list, 14);
		System.out.println(excelByScore);
		System.out.println(list);
	}

/*
	@Test
	void contextLoads() {
		Question question = new Question();
		question.setId(2000L);
		question.setStuAnswer("wqe{");

	@Resource
	private ExcelMapper excelMapper;

	@Test
	void contextLoads() {
		 ///  7 7 7
		// 一个走  那就是  一个的 +x
		//                 三个 -x
		//                两个  +x

		//第二个走 那就是  一个的 +x



		Question oldQuestion = questionDao.find(question.getId());

		//当原本的问题改变的话  需要更新exercise的问题内容表单
		//首先判断是否启用  不起用就没事
		// 启用直接变化
		//如果是从 启用变成不起用  那么在前端显示的时候 就不会有这个题目  就不需要变动
		if (question.getEnabled()!=null &&
				question.getEnabled()==true  ){

			if (oldQuestion.getStdAnswer()!=null &&
					!oldQuestion.getStuAnswer().replaceAll(" ","").equals(question.getStuAnswer().replaceAll(" ",""))){
				//看看题目是否一样 不一样的话 修改exercise的econtent
				List<Exercise> exerciseList = exerciseDao.getAll(Math.toIntExact(question.getId()));
				for (Exercise exercise : exerciseList) {
					String oldContent = exercise.getContent();
					String newContent = question.getStuAnswer();
					try {
						String content = oldContent.substring(newContent.indexOf("{") + 1);
						String pre = newContent.substring(0,newContent.indexOf("{") + 1);
						exercise.setContent(pre + content);

						//这里其实只是  用到了  原来的名字
						//修改了 exercise的时候  还必须要在编译运行 也就是 coderHandler 那里判断 判断这倒题目是否正在
						// 被使用 一旦发现正在被使用  应该删除 coderHandler
					} catch (Exception e) {
						return;
					}
					exerciseDao.updateToNew(exercise);
				}
			}
		}
		questionDao.update(question);

	}
*/





	@Resource
	private PracticeExerciseService practiceExerciseService;

	@Resource
	private PracticeExerciseScoreDao practiceExerciseScoreDao;

	@Test
	void test(){
 		long studentId =6911;
		long practiceId = 264;
		PracticeExerciseScore exerciseScore = new PracticeExerciseScore(studentId,practiceId,true);
		practiceExerciseScoreDao.insert(exerciseScore);


	}


}
