package com.anyview.scheme.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.anyview.dao.*;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.AnyviewPageable;
import com.anyview.entity.Chapter;
import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.Section;
import com.anyview.entity.SystemCourse;
import com.anyview.scheme.service.ChapterService;
import com.anyview.scheme.service.KnowledgePointService;
import com.anyview.scheme.service.SectionService;
import com.anyview.scheme.service.SystemCourseService;
import com.anyview.service.impl.BaseServiceImpl;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author pyc
 * @date 2020/11/7 17:45
 */
@Service
@Transactional
public class KnowledgePointServiceImpl extends BaseServiceImpl<Long, KnowledgePoint> implements KnowledgePointService {

	@Autowired
	private KnowledgePointDao knowledgePointDao;

	@Autowired
	private SystemCourseService systemCourseService;

	@Autowired
	private ChapterService chapterService;

	@Autowired
	private SectionService sectionService;


	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = knowledgePointDao;
	}

	@Override
	public KnowledgePoint findByNumber(String number) {
		return knowledgePointDao.findByNumber(number);
	}
	@Override
	public PageInfo<KnowledgePoint> findListLikeName(AnyviewPageable anyviewPageable){
		if (anyviewPageable.isPageable()) {
			PageHelper.startPage(anyviewPageable.getPageNumber(), anyviewPageable.getPageSize());
		}
		PageInfo<KnowledgePoint> page = new AnyviewPageInfo<>(knowledgePointDao.findListLikeName(anyviewPageable.getParams()));
		for(KnowledgePoint knowledgePoint : page.getList()){
			knowledgePoint.setRelationNum(knowledgePointDao.countRelationNum(knowledgePoint));
		}
		return page;
	}

	@Override
	public List<KnowledgePoint> findBySectionId(Long systemCourseId) {
		return knowledgePointDao.findBySectionId(systemCourseId);
	}

	@Override
	public List<Map<String,Object>> getKnowledgePointTree() {
		//获取所有的课程
		List<SystemCourse> courses = systemCourseService.findAll();
		//获取所有的章
		List<Chapter> chapters = chapterService.findAll();
		//获取所有的节
		List<Section> sections = sectionService.findAll();
		//获取所有的知识点
		List<KnowledgePoint> knowledgePoints = this.findAll();

		//由课程-章-节-知识点 逐步填充
		List<Map<String,Object>> courseMaps = new LinkedList<>();
		for (SystemCourse course : courses) {
			Map<String,Object> courseMap = new HashMap<>(2);
			courseMaps.add(courseMap);

			courseMap.put("name",course.getName());

			List<Map<String,Object>> chapterMaps = new LinkedList<>();
			courseMap.put("chapters",chapterMaps);
			//获取对应课程id的章
			for (Chapter chapter : chapters) {
				if (chapter.getCourseId().equals(course.getId())) {
					Map<String,Object> chapterMap = new HashMap<>(2);
					chapterMaps.add(chapterMap);

					chapterMap.put("name",chapter.getName());

					List<Map<String,Object>> sectionMaps = new LinkedList<>();
					chapterMap.put("sections",sectionMaps);
					//获取对应章id的节
					for (Section section : sections) {
						if (section.getChapterId().equals(chapter.getId())) {
							Map<String,Object> sectionMap = new HashMap<>(2);
							sectionMaps.add(sectionMap);

							sectionMap.put("name",section.getName());
							List<Map<String,Object>> knowledgePointsMaps = new LinkedList<>();
							sectionMap.put("knowledgePoints",knowledgePointsMaps);

							//获取对应节id的知识点
							for (KnowledgePoint knowledgePoint : knowledgePoints) {
								if (knowledgePoint.getSectionId().equals(section.getId())) {
									Map<String,Object> knowledgePointMap = new HashMap<>(3);
									knowledgePointsMaps.add(knowledgePointMap);

									knowledgePointMap.put("id",knowledgePoint.getId());
									knowledgePointMap.put("name",knowledgePoint.getName());
									knowledgePointMap.put("number",knowledgePoint.getNumber());
								}
							}

						}
					}
				}
			}
		}
		return courseMaps;
	}
}
