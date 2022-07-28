package com.anyview.scheme.service.impl;

import com.anyview.dao.ChapterDao;
import com.anyview.entity.Chapter;
import com.anyview.entity.Section;
import com.anyview.scheme.service.ChapterService;
import com.anyview.scheme.service.SectionService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author nbzw
 */
@Transactional(rollbackFor = Exception.class)
@Service
public class ChapterServiceImpl extends BaseServiceImpl<Long,Chapter> implements ChapterService {
	@Resource
	private ChapterDao chapterDao;
	@Resource
	private SectionService sectionService;
	@Override
	@PostConstruct
	public void setBaseDao() {
		this.baseDao=chapterDao;
	}

	@Override
	public List<Chapter> findBySystemCourseId(Long systemCourseId) {
	    //获取chapter，未装配section
		List<Chapter> chapterList = chapterDao.findBySystemCourseId(systemCourseId);
		//给chapter添加section
		for (Chapter chapter : chapterList){
		    List<Section> sections = sectionService.findByChapterId(chapter.getId());
		    chapter.setSectionList(sections);
        }
		return chapterList;
	}


    @Override
	public 	List<Chapter> findByName(String name){
	    Map<String, Object> paramMap = new HashMap<>(1);
	    paramMap.put("name", name);
		return chapterDao.findByParams(paramMap);
	}


}
