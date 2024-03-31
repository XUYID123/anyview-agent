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

	}



}
