package com.anyview.scheme.service.impl;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelReader;
import com.anyview.dao.ChapterDao;
import com.anyview.dao.SectionDao;
import com.anyview.dao.SystemCourseDao;
import com.anyview.dto.ResultDto;
import com.anyview.entity.Chapter;
import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.Section;
import com.anyview.entity.SystemCourse;
import com.anyview.scheme.exception.ImportantErrorException;
import com.anyview.scheme.service.ChapterService;
import com.anyview.scheme.service.KnowledgePointService;
import com.anyview.scheme.service.SectionService;
import com.anyview.scheme.service.SystemCourseService;
import com.anyview.scheme.service.excel.knowledgepoint.ChapterSheetAnalysis;
import com.anyview.scheme.service.excel.knowledgepoint.ExcelAnalysisForASheetTemplate;
import com.anyview.scheme.service.excel.knowledgepoint.KnowledgePointSheetAnalysis;
import com.anyview.scheme.service.excel.knowledgepoint.SectionSheetAnalysis;
import com.anyview.service.impl.BaseServiceImpl;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class SystemCourseServiceImpl extends BaseServiceImpl<Long, SystemCourse> implements SystemCourseService {

	@Autowired
	private SystemCourseDao systemCourseDao;

	@Autowired
	private ChapterService chapterService;

	@Autowired
	private ChapterDao chapterDao;

	@Autowired
	private SectionService sectionService;

	@Autowired
	private SectionDao sectionDao;

	@Autowired
	private KnowledgePointService knowledgePointService;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = systemCourseDao;
	}

	@Override
	public ResultDto addOrEdit(SystemCourse systemCourse,
							   MultipartFile file) {
		List<KnowledgePoint> list = new ArrayList<>();
		// 添加 , 还是修改
		boolean isEdit = systemCourse.getId() != null && !systemCourse.getId().equals(0L);
		// 是否上传了文件
		boolean isFileUploaded = file != null && !file.isEmpty();
		if (isFileUploaded && !Objects.requireNonNull(file.getOriginalFilename()).endsWith(".xlsx")) {
			throw new ImportantErrorException("不是一个excel文件");
		}
		//更新和修改允许不上传文件。
		if (isEdit) {
			//更新
			update(systemCourse);
		} else {
			//增加
			insert(systemCourse);
		}
		if (isFileUploaded) {
			ExcelReader excelReader = null;
			try {
				excelReader = EasyExcel.read(file.getInputStream()).build();

				ChapterSheetAnalysis analysisForChapter = new ChapterSheetAnalysis(chapterService,systemCourse.getId());

				analysisForChapter.read(excelReader);
				SectionSheetAnalysis analysisForSection = new SectionSheetAnalysis(sectionService,
						analysisForChapter.getData(),systemCourse.getId());
				analysisForSection.read(excelReader);

				KnowledgePointSheetAnalysis analysisForKnowledgePoint = new KnowledgePointSheetAnalysis(knowledgePointService,
						analysisForSection.getData(),systemCourse.getId());
				analysisForKnowledgePoint.read(excelReader);


				List<Chapter> chapters = analysisForChapter.listLastHad();
				List<Section> sections = analysisForSection.listLastHad();
				List<KnowledgePoint> knowledgePoints = analysisForKnowledgePoint.listLastHad();

				List<KnowledgePoint> wantedDeleteKnowledgePointNumber = new LinkedList<>();
				if (!chapters.isEmpty()) {
					List<String> chaptersNumbers = chapters.stream().map(Chapter::getNumber).collect(Collectors.toList());
					wantedDeleteKnowledgePointNumber.addAll(chapterDao.findKpByNumber(chaptersNumbers));
				}

				if (!sections.isEmpty()) {
					List<String> sectionsNumbers = sections.stream().map(Section::getNumber).collect(Collectors.toList());
					wantedDeleteKnowledgePointNumber.addAll(sectionDao.findKpByNumber(sectionsNumbers));
				}

				if (!knowledgePoints.isEmpty()) {
					wantedDeleteKnowledgePointNumber.addAll(knowledgePoints);
				}

				//去掉重复预想删除的知识点的知识点
				if (!wantedDeleteKnowledgePointNumber.isEmpty()) {
					Map<String,KnowledgePoint> numberToKnowledgePoint = new HashMap<>();
					for (KnowledgePoint knowledgePoint : wantedDeleteKnowledgePointNumber) {
						String number = knowledgePoint.getNumber();
						if (!numberToKnowledgePoint.containsKey(number)) {
							numberToKnowledgePoint.put(number, knowledgePoint);
						}
					}
					return ResultDto.buildSuccessData(numberToKnowledgePoint.values());
				}


				String message = String.format("新增%d个章，更新了%d个章的信息；" +
						"新增%d个节，更新了%d个节的信息；新增%d个知识点，更新了%d个知识点的信息",
						analysisForChapter.getSaveNum(),analysisForChapter.getUpdateNum(),
						analysisForSection.getSaveNum(),analysisForSection.getUpdateNum(),
						analysisForKnowledgePoint.getSaveNum(),analysisForKnowledgePoint.getUpdateNum());

				TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
				return ResultDto.buildSuccessData(message);
			} catch (IOException e) {
				e.printStackTrace();
				throw new ImportantErrorException("excel文件解析异常");
			} finally {
				if (excelReader != null) {
					excelReader.finish();
				}
			}
		}
        //没有上传文件返回完成即可
		 return ResultDto.buildSuccessData("更新知识点集名成功");

	}
     @Override
	 public int check(Long id){
		HashMap<String,Object> map = new HashMap<>();
		map.put("id",id);
		return systemCourseDao.check(map);
	}
	
}