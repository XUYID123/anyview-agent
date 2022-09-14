package com.anyview.scheme.service.impl;

import com.anyview.dao.SectionDao;
import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.Section;
import com.anyview.scheme.service.KnowledgePointService;
import com.anyview.scheme.service.SectionService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.List;

/**
 * @author fzw
 */
@Transactional(rollbackFor = Exception.class)
@Service
public class SectionServiceImpl extends BaseServiceImpl<Long, Section> implements SectionService {

	@Resource
	private SectionDao sectionDao;

	@Resource
	private KnowledgePointService knowledgePointService;

	@Override
	@PostConstruct
	public void setBaseDao() {
		this.baseDao=sectionDao;
	}


	@Override
	public List<Section> findByChapterId(Long chapterId) {
	    //根据chapterId来获取1section，未添加knowledgePoint
		List<Section> list = sectionDao.findByChapterId(chapterId);
		//向每个section中添加knowledgePoint
		for(Section section : list){
            List<KnowledgePoint> knowledgePoints = knowledgePointService.findBySectionId(section.getId());
			section.setKnowledgePointList(knowledgePoints);
		}
		return list;
	}


	@Override
	public List<Section> findBySystemCourseId(Long systemCourseId) {
		return sectionDao.findBySystemCourseId(systemCourseId);
	}
}
