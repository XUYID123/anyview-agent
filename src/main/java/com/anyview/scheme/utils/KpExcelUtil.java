package com.anyview.scheme.utils;


import com.anyview.entity.Chapter;
import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.Section;
import com.anyview.entity.SystemCourse;
import com.anyview.scheme.service.KnowledgePointService;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class KpExcelUtil {

	public static final Integer HEAD_ROW = 1;

	public static final Integer DATA_START_ROW = HEAD_ROW + 1;

	public static String COMPLETED = "completed";

	public static String FAILURE = "failure";

	/**
	 *
	 * @param systemCourse		需要有保存到数据库之后的id
	 * @param file
	 * @return
	 */
	public static List<Chapter> getChapterList(SystemCourse systemCourse,
											   MultipartFile file) {
		List<Chapter> chapterList = new ArrayList<>();
		XSSFWorkbook workbook = null;
		try {
			workbook = new XSSFWorkbook(file.getInputStream());
			workbook.setMissingCellPolicy(Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
		} catch (IOException e) {
			e.printStackTrace();
		}
		XSSFSheet sheet = workbook.getSheet("chapter");
		XSSFRow row = null;
		for (int i = DATA_START_ROW ; (row = sheet.getRow(i)) != null ; i++) {
			Chapter tmp = new Chapter();
			// 0-number,1-name,2-course,3-summa..,4-another...,5-required,6-degree,7-remark
			for (int j = 0 ; j <= 7 ; j++) {
				// 右边的参数表示返回的单元格为null时,做的处理
				XSSFCell cell = row.getCell(j);
				cell.setCellType(CellType.STRING);

				if ("".equals(cell.getStringCellValue())) {
					// 中断条件为每行首格单元格为空
					if (j == 0)
						break;
					// 不是首格单元格则停止继续执行
					else
						continue;
				}
               //将一行的数据存入tmp
				switch (j) {
					case 0:
						tmp.setNumber(cell.getStringCellValue());
						break;
					case 1:
						tmp.setName(cell.getStringCellValue());
						break;
					case 2:
						tmp.setCourseId(systemCourse.getId());
						break;
					case 3:
						tmp.setSummarize(cell.getStringCellValue());
						break;
					case 4:
						tmp.setAnotherName(cell.getStringCellValue());
						break;
					case 5:
						tmp.setRequiredOfMastery(Integer.parseInt(cell.getStringCellValue()));
						break;
					case 6:
						tmp.setDegreeOfDifficulty(Integer.parseInt(cell.getStringCellValue()));
						break;
					case 7:
						tmp.setRemark(cell.getStringCellValue());
						break;
				}
			}
			if (tmp.getNumber() != null && !"".equals(tmp.getNumber()))
				chapterList.add(tmp);
		}
		return chapterList;
	}

	/**
	 *
	 * @param chapterList	每个Chapter需要有保存到数据库之后的id
	 * @param file
	 * @return
	 */
	public static List<Section> getSectionList(	List<Chapter> chapterList,
												MultipartFile file) {
		List<Section> sectionList = new ArrayList<Section>();
		XSSFWorkbook workbook = null;
		try {
			workbook = new XSSFWorkbook(file.getInputStream());
			workbook.setMissingCellPolicy(Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
		} catch (IOException e) {
			e.printStackTrace();
		}
		XSSFSheet sheet = workbook.getSheet("section");
		XSSFRow row = null;
		for (int i = DATA_START_ROW ; (row = sheet.getRow(i)) != null ; i++) {
			Section tmp = new Section();
			for (int j = 0 ; j <= 8 ; j++) {
				// 右边的参数表示返回的单元格为null时,做的处理
				XSSFCell cell = row.getCell(j);
				cell.setCellType(CellType.STRING);

				if ("".equals(cell.getStringCellValue())) {
					// 中断条件为每行首格单元格为空
					if (j == 0)
						break;
					// 不是首格单元格则停止继续执行
					else
						continue;
				}

				// 0-number,1-name,3-chapter,4-summa..,5-another...,6-required,7-degree,8-remark
				switch (j) {
					case 0:
						tmp.setNumber(cell.getStringCellValue());
						break;
					case 1:
						tmp.setName(cell.getStringCellValue());
						break;
					case 3:
						for (Chapter chapter : chapterList) {
							if (chapter.getNumber().equals(cell.getStringCellValue())) {
								tmp.setChapterId(chapter.getId());
							}
						}
						break;
					case 4:
						tmp.setSummarize(cell.getStringCellValue());
						break;
					case 5:
						tmp.setAnotherName(cell.getStringCellValue());
						break;
					case 6:
						tmp.setRequiredOfMastery(Integer.parseInt(cell.getStringCellValue()));
						break;
					case 7:
						tmp.setDegreeOfDifficulty(Integer.parseInt(cell.getStringCellValue()));
						break;
					case 8:
						tmp.setRemark(cell.getStringCellValue());
						break;
					case 9:

						break;
				}
			}
			if (tmp.getNumber() != null && !"".equals(tmp.getNumber()))
				sectionList.add(tmp);
		}
		return sectionList;
	}

	/**
	 *
	 * @param sectionList	每个Section需要有保存到数据库之后的id
	 * @param file
	 * @return
	 */
	public static List<KnowledgePoint> getKnowledgePointList(	List<Section> sectionList,
																MultipartFile file) {
		List<KnowledgePoint> knowledgePointList = new ArrayList<KnowledgePoint>();
		XSSFWorkbook workbook = null;
		try {
			workbook = new XSSFWorkbook(file.getInputStream());
			workbook.setMissingCellPolicy(Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
		} catch (IOException e) {
			e.printStackTrace();
		}
		XSSFSheet sheet = workbook.getSheet("knowledge_point");
		XSSFRow row = null;
		for (int i = DATA_START_ROW ; (row = sheet.getRow(i)) != null ; i++) {
			KnowledgePoint tmp = new KnowledgePoint();
			for (int j = 0 ; j <= 10 ; j++) {
				// 右边的参数表示返回的单元格为null时,做的处理
				XSSFCell cell = row.getCell(j);
				cell.setCellType(CellType.STRING);

				if ("".equals(cell.getStringCellValue())) {
					// 中断条件为每行首格单元格为空
					if (j == 0)
						break;
					// 不是首格单元格则停止继续执行
					else
						continue;
				}

				// 0-number,1-name,4-section,5-defini..,6-another...,7-required,8-degree,10-remark
				switch (j) {
					case 0:
						tmp.setNumber(cell.getStringCellValue());
						break;
					case 1:
						tmp.setName(cell.getStringCellValue());
						break;
					case 4:
						for (Section section : sectionList) {
							if (section.getNumber().equals(cell.getStringCellValue())) {
								tmp.setSectionId(section.getId());
							}
						}
						break;
					case 5:
						tmp.setDefinition(cell.getStringCellValue());
						break;
					case 6:
						tmp.setAnotherName(cell.getStringCellValue());
						break;
					case 7:
						tmp.setRequiredOfMastery(Integer.parseInt(cell.getStringCellValue()));
						break;
					case 8:
						tmp.setDegreeOfDifficulty(Integer.parseInt(cell.getStringCellValue()));
						break;
					case 10:
						tmp.setRemark(cell.getStringCellValue());
						break;
				}
			}
			if (tmp.getNumber() != null && !"".equals(tmp.getNumber()))
				knowledgePointList.add(tmp);
		}
		return knowledgePointList;
	}


}
