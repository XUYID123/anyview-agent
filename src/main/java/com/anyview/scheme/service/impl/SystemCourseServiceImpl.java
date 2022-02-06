package com.anyview.scheme.service.impl;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelReader;
import com.anyview.constants.ResultCodeEnum;
import com.anyview.dao.*;
import com.anyview.dto.ResultDto;
import com.anyview.entity.*;
import com.anyview.scheme.service.ChapterService;
import com.anyview.scheme.service.KnowledgePointService;
import com.anyview.scheme.service.SectionService;
import com.anyview.scheme.service.SystemCourseService;
import com.anyview.scheme.service.excel.knowledgepoint.ChapterSheetAnalysis;
import com.anyview.scheme.service.excel.knowledgepoint.KnowledgePointRelationSheetAnalysis;
import com.anyview.scheme.service.excel.knowledgepoint.KnowledgePointSheetAnalysis;
import com.anyview.scheme.service.excel.knowledgepoint.SectionSheetAnalysis;
import com.anyview.scheme.util.SchemeFileUtil;
import com.anyview.service.impl.BaseServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 知识点集合相关的service
 * @author fzw
 * @date 2021-9-25 11:54
 */
@Transactional(rollbackFor = Exception.class)
@Slf4j
@Service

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
	private KnowledgePointDao knowledgePointDao;
	@Autowired
	private CourseAndSystemCourseDao courseAndSystemCourseDao;
	@Autowired
	private KnowledgePointRelationDao knowledgePointRelationDao;
	@Autowired
	private KnowledgePointService knowledgePointService;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = systemCourseDao;
	}

	@Override
	public ResultDto updateOrInsert(SystemCourse systemCourse,
                                    MultipartFile file) {
		// 添加 , 还是修改
		boolean isEdit = systemCourse.getId() != null && !systemCourse.getId().equals(0L);
		// 是否上传了文件
		boolean isFileUploaded = file != null && !file.isEmpty();
		//判断是否是xlsx文件
		if (isFileUploaded) {
            isXlsxFile(file.getOriginalFilename());
		}
		//更新和修改允许不上传文件。
		if (isEdit) {
			//更新系统课程
			update(systemCourse);
		} else {
			//增加系统课程
			insert(systemCourse);
		}
		//如果含有文件则进行更新或添加
		if (isFileUploaded) {
			ExcelReader excelReader = null;
			try {
                excelReader = EasyExcel.read(file.getInputStream()).build();
                //处理章数据,进行添加和更新操作
				ChapterSheetAnalysis analysisForChapter = new ChapterSheetAnalysis(chapterDao, systemCourse.getId());
                analysisForChapter.read(excelReader);
                //处理节数据，进行添加和更新操作
				SectionSheetAnalysis analysisForSection = new SectionSheetAnalysis(chapterDao,
                        sectionDao,
                        analysisForChapter.getData(),
                        systemCourse.getId());
				analysisForSection.read(excelReader);
                //处理知识点数据，进行添加和更新操作
				KnowledgePointSheetAnalysis analysisForKnowledgePoint = new KnowledgePointSheetAnalysis(chapterDao,
                        sectionDao,
                        knowledgePointDao,
                        analysisForSection.getData(),
                        systemCourse.getId());
				analysisForKnowledgePoint.read(excelReader);
				//处理知识点关系数据，并存储到数据库
                KnowledgePointRelationSheetAnalysis analysisForRelation = new KnowledgePointRelationSheetAnalysis(
                        analysisForKnowledgePoint.getData(),systemCourse.getId(),knowledgePointDao, knowledgePointRelationDao);
                analysisForRelation.read(excelReader);
				Set<KnowledgePoint> wantedDeleteKnowledgePoints = getWantedDeleteKnowledgePoint(analysisForChapter, analysisForSection, analysisForKnowledgePoint);
				//把将要删除的知识点返回前端
				if (!wantedDeleteKnowledgePoints.isEmpty()) {
				    //配置信息
                    StringBuilder msg = new StringBuilder("将会删除:");
                    for (KnowledgePoint knowledgePoint : wantedDeleteKnowledgePoints){
                        msg.append(knowledgePoint.getName()).append(",");
                    }
                    msg.delete(msg.lastIndexOf(","), msg.length());
					return new ResultDto<>(ResultCodeEnum.SUCCESS.getCode(), msg.toString(), wantedDeleteKnowledgePoints);
				}

				String message = String.format("新增%d个章，更新了%d个章的信息；" +
						"新增%d个节，更新了%d个节的信息；新增%d个知识点，更新了%d个知识点的信息",
						analysisForChapter.getSaveNum(),analysisForChapter.getUpdateNum(),
						analysisForSection.getSaveNum(),analysisForSection.getUpdateNum(),
						analysisForKnowledgePoint.getSaveNum(),analysisForKnowledgePoint.getUpdateNum());

				return ResultDto.buildSuccessData(message);
			} catch (IOException e) {
                log.error("WARN", e);
			} finally {
				if (excelReader != null) {
					excelReader.finish();
				}
			}
		}
        //没有上传文件返回完成即可
		 return ResultDto.buildSuccessData("更新知识点集名成功");

	}

    /**
     * 获取准备删除的知识点
     */
	private Set<KnowledgePoint> getWantedDeleteKnowledgePoint(ChapterSheetAnalysis analysisForChapter,
                                                                    SectionSheetAnalysis analysisForSection,
                                                                    KnowledgePointSheetAnalysis analysisForKnowledgePoint){
        Set<KnowledgePoint> wantedDeleteKnowledgePoint = new LinkedHashSet<>();
        //把所有excel中没有，而数据库中有的数据删除
        List<Chapter> chapters = analysisForChapter.listLastHad();
        List<Section> sections = analysisForSection.listLastHad();
        List<KnowledgePoint> knowledgePoints = analysisForKnowledgePoint.listLastHad();
        if (!chapters.isEmpty()) {
            //获取所有章的number
            List<String> chaptersNumbers = chapters.stream().map(Chapter::getNumber).collect(Collectors.toList());
            //寻找该章节下所有知识点
            wantedDeleteKnowledgePoint.addAll(knowledgePointDao.findByChapterNumbers(chaptersNumbers));
        }
        if (!sections.isEmpty()) {
            List<String> sectionsNumbers = sections.stream().map(Section::getNumber).collect(Collectors.toList());
            //获取该节下所有知识点
            wantedDeleteKnowledgePoint.addAll(knowledgePointDao.findBySectionNumbers(sectionsNumbers));
        }
        if (!knowledgePoints.isEmpty()) {
            //把接收的所有知识点也添加
            wantedDeleteKnowledgePoint.addAll(knowledgePoints);
        }
        return wantedDeleteKnowledgePoint;
    }

    /**
     * 判断是否是xlsx文件
     */
	private void isXlsxFile(String filename){
	    String[] fileType = {"xlsx", "xls"};
	    if (!SchemeFileUtil.isFileType(filename, fileType)) {
	        throw new RuntimeException("不是一个excel文件");
        }
    }

	@Override
    public String delete(Long[] systemCourseIds){
        for (Long id : systemCourseIds) {
            if(courseAndSystemCourseDao.numOfCitedForCourse(id) > 0) {
                //校验知识点集下的知识点是否被课程引用
                throw new RuntimeException("该集合下知识点集合已经被课程关联使用，请删除完再操作");
            }
            systemCourseDao.delete(id);
        }
        return "删除成功";
    }

    @Override
    public SystemCourse find(Long systemCourseId) {
	    SystemCourse systemCourse = systemCourseDao.find(systemCourseId);
	    if (systemCourse == null){
	        throw new RuntimeException("请填选择有效的知识点");
        }
        //获取集合下的所有章节
        List<Chapter> chapterList = chapterService.findBySystemCourseId(systemCourseId);
        systemCourse.setChapterList(chapterList);
        return systemCourse;
    }


}