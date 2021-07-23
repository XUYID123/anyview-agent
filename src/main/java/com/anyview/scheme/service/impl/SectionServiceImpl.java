package com.anyview.scheme.service.impl;

import com.anyview.dao.KnowledgePointDao;
import com.anyview.dao.SectionDao;
import com.anyview.entity.Section;
import com.anyview.scheme.service.SectionService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.List;

@Transactional
@Service
public class SectionServiceImpl extends BaseServiceImpl<Long, Section> implements SectionService {
	@Autowired
	private SectionDao sectionDao;

	@Autowired
	private KnowledgePointDao knowledgePointDao;

	@Autowired
	@PostConstruct
	public void setBaseDao() {
		this.baseDao=sectionDao;
	}

//	@Override
//	public void saveList(List<Section> sectionList) {
//		sectionDao.saveList(sectionList);
//	}
//
	@Override
	public List<Section> findByChapterId(Long ChapterId) {
		List<Section> list = sectionDao.findByChapterId(ChapterId);
		for(Section section : list){
			section.setKnowledgePointList(knowledgePointDao.findBySectionId(section.getId()));
		}
		return list;
	}

	@Override
	public List<Section> findKpById(Long id){
		return sectionDao.findKpById(id);
	}

	@Override
	public List<Section> findBySystemCourseId(Long courseId) {
		return sectionDao.findBySystemCourseId(courseId);
	}
}
