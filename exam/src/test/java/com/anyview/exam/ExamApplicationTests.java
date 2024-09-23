package com.anyview.exam;

import com.anyview.dto.ExamIP;
import com.anyview.exam.dao.ExamIPMapper;
import com.anyview.exam.dao.ExcelMapper;
import com.anyview.exam.dto.*;
import com.anyview.exam.service.ExamIPService;
import com.anyview.exam.service.ExcelService;

import com.anyview.exam.service.Impl.ExamPlanExcelServiceImpl;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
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

	@Resource
	private ExamIPMapper examIPMapper;

	@Resource
	private ExamIPService examIPService;

	@Test
	void contextLoads() {
		List<ExamIP> examIPS = examIPService.selectAll();
		for (int i = 99; i > 0; i--) {
			int finalI = i;
			Optional<ExamIP> first = examIPS.stream().filter(examIP -> examIP.getExamId().equals(finalI) &&
					examIP.getSid().equals(Integer.valueOf(finalI))).findFirst();
			System.out.println(first);
			System.out.println(first.isPresent());
			System.out.println(first.isPresent()?first.get():null);
		}

	}



}
