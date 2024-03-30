package com.anyview.exam;

import com.anyview.exam.dao.ExcelMapper;
import com.anyview.exam.dto.*;
import com.anyview.exam.service.ExcelService;

import com.anyview.exam.service.Impl.ExamPlanExcelServiceImpl;
import groovy.util.logging.Slf4j;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import javax.annotation.Resource;

import java.util.*;
import java.util.stream.Collectors;


@Slf4j
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ExamApplicationTests {

	@Resource
	private ExcelMapper excelMapper;


	@Resource
	private ExamPlanExcelServiceImpl examPlanExcelService;

	@Test
	void contextLoads() {
		String time = "2019-10-03";
		Integer tid=14;
		Integer courseId=20;

		excelMapper.test();

	}

	private void extracted(String time, Integer tid, Integer courseId) {
		List<ExcelCidAndVidObject> cidAndCname = excelMapper.getCidAndCname(tid, time, courseId);

		for (ExcelCidAndVidObject vidObject : cidAndCname) {
			vidObject.setVidList(excelMapper.getVidObject(vidObject.getCid(), time, courseId, tid));
			List<Integer> collect = vidObject.getVidList().stream().map(VidObject::getVid).collect(Collectors.toList());
			if (collect!=null && collect.size()!=0 ) {
				List<ExcelStudent> studentList = excelMapper.getStudentList(vidObject.getCid(), collect);
				int left = 0, right = 0;

				List<ExcelStudent> studentListRes = new ArrayList<>();
				for (int i = 0; i < studentList.size() && right < studentList.size(); i++) {
					if (test(studentList.get(left), studentList.get(right))) {
						right++;
					} else {
						studentListRes.add(studentList.get(left));
						left = right;
					}
				}
				vidObject.setStudentList(studentListRes);
			}
		}
	}

	public static boolean test(ExcelStudent student1,ExcelStudent student2){
		if (student1.getStudentId().equals(student2.getStudentId())){
			if (student1.getVidList()==null) student1.setVidList(new ArrayList<>());
			if (student1.getDoNumList()==null) student1.setDoNumList(new ArrayList<>());
			student1.getDoNumList().add(student2.getDoNum());
			student1.getVidList().add(student2.getVid());
			return true;
		}
		return false;
	};


	public static String excelMakeByDoAlready(List<ExcelData> excelDataList,List<ExcelVidTotalNum> list) {
		Workbook workbook = new XSSFWorkbook();

		int num=0;
		do {

			ExcelData excelData = excelDataList.get(num++);
			Sheet sheet = workbook.createSheet(excelData.getClassName());
			Row row = sheet.createRow(0);
			row.createCell(0).setCellValue("班级");
			row.createCell(1).setCellValue("学号");
			row.createCell(2).setCellValue("姓名");
			for (int i = 0; i < list.size(); i++) {
				row.createCell(i+3).setCellValue(list.get(i).getSchemeName());
			}
			// 以上是第一行
			//接下来是n行
			int classId =0;





		}while (num<excelDataList.size());



		return null;
	}

}
