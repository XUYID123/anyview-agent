package com.anyview.scheme.service.impl;

import com.anyview.dao.ChapterDao;
import com.anyview.dao.SectionDao;
import com.anyview.dao.SystemCourseDao;
import com.anyview.entity.Chapter;
import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.Section;
import com.anyview.entity.SystemCourse;
import com.anyview.scheme.service.ChapterService;
import com.anyview.scheme.service.KnowledgePointService;
import com.anyview.scheme.service.SectionService;
import com.anyview.scheme.service.SystemCourseService;
import com.anyview.scheme.utils.KpExcelUtil;
import com.anyview.service.impl.BaseServiceImpl;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
	public HashMap addOrEdit(SystemCourse systemCourse,
							MultipartFile file) {
		List<KnowledgePoint> list = new ArrayList<>();
		HashMap<String,Object> resultMap=new HashMap<>();
		resultMap.put(KpExcelUtil.FAILURE,null);
		resultMap.put(KpExcelUtil.COMPLETED,null);
		// 添加 , 还是修改
		boolean isEdit = systemCourse.getId() != null && !systemCourse.getId().equals(0L);
		// 是否上传了文件
		boolean isFileUploaded = file != null && !file.isEmpty();
		if (isFileUploaded && !file.getOriginalFilename().endsWith(".xlsx")) {
			resultMap.put(KpExcelUtil.FAILURE,"不是一个xlsx文件");
			return resultMap;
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
			String[] SHEETS = new String[]{"chapter", "section", "knowledge_point"};
			XSSFWorkbook workbook = null;
			try {
				InputStream inputStream = file.getInputStream();
				workbook = new XSSFWorkbook(inputStream);
			} catch (Exception e) {
				resultMap.put(KpExcelUtil.FAILURE,"文件无法被解析成xlsx表格") ;
				return resultMap;
			}
			for (String sheetName : SHEETS) {
				XSSFSheet sheet = workbook.getSheet(sheetName);
				if (sheet == null) {
					resultMap.put(KpExcelUtil.FAILURE,"没有sheet:" + sheetName) ;
					return resultMap;

				}
			}

			String msg = "completed";
			Chapter c = null;
			Section s = null;
			KnowledgePoint k = null;
			int i;
			int     chapterSaveCount = 0,
					chapterUpdateCount = 0,

					sectionSaveCount = 0,
					sectionUpdateCount = 0,

					knowledgePointSaveCount = 0,
					knowledgePointUpdateCount = 0;

			try {
				//解析
				List<Chapter> chapterList = KpExcelUtil.getChapterList(systemCourse, file);
				//检查编号重复（表格）通过调用嵌套循环方法
				msg = examineRepeatNumberInList(chapterList, Chapter.class);
				if (!KpExcelUtil.COMPLETED.equals(msg)) {
					TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
					resultMap.put(KpExcelUtil.FAILURE,msg) ;
					return resultMap;
				}

				// 保存
				for (i = 0; i < chapterList.size(); ++i) {
					c = chapterList.get(i);
					// 检查数据库中是否已经保存了
					Map<String, Object> map = new HashMap<>();
					map.put("number", c.getNumber());
					Chapter dbChapter = chapterService.find(map);
					if (dbChapter != null) {
						if(dbChapter.getCourseId().equals(c.getCourseId())) {
							c.setId(dbChapter.getId());
							chapterService.update(c);
							chapterUpdateCount++;
						}
						else{
							TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
							resultMap.put(KpExcelUtil.FAILURE,"知识点" + dbChapter.getNumber() + "存在重复");
							return 	resultMap;
						}
					} else {
						chapterService.insert(c);
						chapterSaveCount++;
					}
				}
				c = null;

				// 解析
				List<Section> sectionList = KpExcelUtil.getSectionList(chapterList, file);
				// 检查重复
				msg = examineRepeatNumberInList(sectionList, Section.class);
				if (!KpExcelUtil.COMPLETED.equals(msg)) {
					TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
					resultMap.put(KpExcelUtil.FAILURE,msg) ;
					return resultMap;
				}
				// 保存
				for (i = 0; i < sectionList.size(); ++i) {
					s = sectionList.get(i);
					// 检查数据库中是否已经保存了
					Map<String, Object> map = new HashMap<>();
					map.put("number", s.getNumber());
					Section dbSection = sectionService.find(map);
					if (dbSection != null) {
						if(dbSection.getChapterId().equals(s.getChapterId())) {
							s.setId(dbSection.getId());
							sectionService.update(s);
							sectionUpdateCount++;
						} else {
							TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
							resultMap.put(KpExcelUtil.FAILURE,"知识点" + dbSection.getNumber() + "存在重复");
							return 	resultMap;
						}
					} else {
						sectionService.insert(s);
						sectionSaveCount++;
					}
				}
				s = null;

				// 解析
				List<KnowledgePoint> knowledgePointList = KpExcelUtil.getKnowledgePointList(sectionList, file);
				// 检查重复
				msg = examineRepeatNumberInList(knowledgePointList, KnowledgePoint.class);
				if (!KpExcelUtil.COMPLETED.equals(msg)) {
					TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
					resultMap.put(KpExcelUtil.FAILURE,msg) ;
					return resultMap;
				}
				// 保存
				for (i = 0; i < knowledgePointList.size(); ++i) {
					k = knowledgePointList.get(i);
					// 检查数据库中是否已经保存了find
					Map<String, Object> map = new HashMap<>();
					map.put("number", k.getNumber());
					KnowledgePoint dbKnowledgePoint = knowledgePointService.find(map);
					if (dbKnowledgePoint != null) {
						if(dbKnowledgePoint.getSectionId().equals(k.getSectionId())) {
							k.setId(dbKnowledgePoint.getId());
							knowledgePointService.update(k);
							knowledgePointUpdateCount++;
						} else {
							TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
							resultMap.put(KpExcelUtil.FAILURE,"知识点" + dbKnowledgePoint.getNumber() + "存在重复");
							return 	resultMap;
						}
					} else {
						knowledgePointService.insert(k);
						knowledgePointUpdateCount++;
					}
				}
				k = null;
				//当数据库中的知识点多于修改的那部分时
				if(isEdit){
					//检查章是否减少
					List<String> dbChapters = chapterService.findList("courseId",systemCourse.getId())
							.stream()
							.map(Chapter::getNumber)
							.collect(Collectors.toList());
					List<String> exChapters = chapterList.stream().map(Chapter::getNumber).collect(Collectors.toList());
					if(dbChapters.size() > exChapters.size()){
                          dbChapters.removeAll(exChapters);
						  resultMap.put(KpExcelUtil.COMPLETED,chapterDao.findKpByNumber(dbChapters));
                          return resultMap;
					}

					//检查节是否减少
                    List<String> dbSections = sectionDao.findBySystemCourseId(systemCourse.getId())
							.stream()
							.map(Section::getNumber)
							.collect(Collectors.toList());
					List<String> exSections = sectionList.stream().map(Section::getNumber).collect(Collectors.toList());
					if(dbSections.size() > exSections.size()){
						dbSections.removeAll(exSections);
						resultMap.put(KpExcelUtil.COMPLETED,sectionDao.findKpByNumber(dbSections));
						return resultMap;
					}

					//检查知识点是否减少
					List<String> dbKnowledgePoints = knowledgePointService.findList("systemCourseId",systemCourse.getId())
							.stream()
							.map(KnowledgePoint::getNumber)
							.collect(Collectors.toList());
					List<String> exKnowledgePoints = knowledgePointList.stream().map(KnowledgePoint::getNumber).collect(Collectors.toList());
					if(dbKnowledgePoints.size() > exKnowledgePoints.size()){
						dbKnowledgePoints.removeAll(exKnowledgePoints);
						resultMap.put(KpExcelUtil.COMPLETED,knowledgePointService.findList("numbers",dbKnowledgePoints));
						return resultMap;
					}

				}
			} catch (Exception e) {
				e.printStackTrace();
				TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
				if (c != null) {
					resultMap.put(KpExcelUtil.FAILURE,
							"保存编号为" + c.getNumber() + ",名为" + c.getName() + "的章时出现问题,请检查该行数据") ;
					return resultMap;
				}

				if (s != null) {
					 resultMap.put(KpExcelUtil.FAILURE,
							"保存编号为" + s.getNumber() + ",名为" + s.getName() + "的节时出现问题,请检查该行数据");
					return resultMap;
				}

				if (k != null) {
					resultMap.put(KpExcelUtil.FAILURE,
							"保存编号为" + k.getNumber() + ",名为" + k.getName() + "的知识点时出现问题,请检查该行数据");
					return resultMap;
				}
			}
			 resultMap.put(KpExcelUtil.COMPLETED,"新增" + chapterSaveCount+ "个章，更新了" + chapterUpdateCount+ "个章的信息；" +
					"新增" + sectionSaveCount + "个节，更新了" + sectionUpdateCount + "个节的信息；" +
					"新增"+ knowledgePointSaveCount + "个知识点，更新了" + knowledgePointUpdateCount + "个知识点的信息");
			return resultMap;

		}
        //没有上传文件返回完成即可
             resultMap.put(KpExcelUtil.COMPLETED,"更新知识点集名成功");
		     return resultMap;


	}
     @Override
	 public int check(Long id){
		HashMap<String,Object> map = new HashMap<>();
		map.put("id",id);
		return systemCourseDao.check(map);
	}


	//重复校验
	private String examineRepeatNumberInList(List<?> list,
											 Class<?> clazz) {
		int len = list.size();
		if (list.size() > 1) {
			int i;
			int j;
			if (clazz == Chapter.class) {
				Chapter e1 = null;
				Chapter e2 = null;

				for (i = 0; i < len; ++i) {
					e1 = (Chapter) list.get(i);

					for (j = i + 1; j < len; ++j) {
						e2 = (Chapter) list.get(j);
						if (e1.getNumber().equals(e2.getNumber())) {
							return "章编号" + e1.getNumber() + "存在重复,请检查";
						}
					}
				}
			} else if (clazz == Section.class) {
				Section e1 = null;
				Section e2 = null;

				for (i = 0; i < len; ++i) {
					e1 = (Section) list.get(i);
					for (j = i + 1; j < len; ++j) {
						e2 = (Section) list.get(j);
						if (e1.getNumber().equals(e2.getNumber())) {
							return "节编号" + e1.getNumber() + "存在重复,请检查";
						}
					}
				}
			} else if (clazz == KnowledgePoint.class) {
				KnowledgePoint e1 = null;
				KnowledgePoint e2 = null;

				for (i = 0; i < len; ++i) {
					e1 = (KnowledgePoint) list.get(i);
					for (j = i + 1; j < len; ++j) {
						e2 = (KnowledgePoint) list.get(j);
						if (e1.getNumber().equals(e2.getNumber())) {
							return "知识点编号" + e1.getNumber() + "存在重复,请检查";
						}
					}
				}
			}
		}

		return KpExcelUtil.COMPLETED;
	}


}