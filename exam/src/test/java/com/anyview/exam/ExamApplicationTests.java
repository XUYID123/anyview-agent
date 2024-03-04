package com.anyview.exam;


import com.anyview.dao.ExerciseDao;
import com.anyview.dao.QuestionDao;
import com.anyview.entity.Exercise;
import com.anyview.entity.Question;
import com.anyview.exam.dao.ExcelMapper;
import com.anyview.exam.dto.ExcelData;
import com.anyview.exam.dto.ExcelResult;
import com.anyview.exam.dto.StuExamVisualFromExamDto;
import com.anyview.exam.service.QuestionService;
import com.anyview.exam.util.ExcelUtils;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ExamApplicationTests {

	Integer[] arr = new Integer[2];
	@Resource
	private QuestionService questionService;


	@Resource
	private QuestionDao questionDao;

	@Resource
	private ExerciseDao exerciseDao;

	@Test
	void contextLoads() {
		Question question = new Question();
		question.setId(2000L);
		question.setStuAnswer("wqe{");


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


	@Resource
	private ExcelMapper excelMapper;

	@Test
	void test(){
		List<Integer> list = new ArrayList<>();
		list.add(155);
		list.add(170);
		list.add(169);
		list.add(200);
		List<ExcelData> schemeDataExcel = excelMapper.getSchemeDataExcelByDoAlready(list, 14);

		for (ExcelData excelData :schemeDataExcel) {
			System.out.println(excelData);
		}



		System.out.println(schemeDataExcel.size());
	}


}
