package com.anyview.scheme.service.impl;

import com.anyview.dao.ChapterDao;
import com.anyview.dao.SectionDao;
import com.anyview.entity.Chapter;
import com.anyview.scheme.service.ChapterService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.List;

@Transactional
@Service
public class ChapterServiceImpl extends BaseServiceImpl<Long,Chapter> implements ChapterService {
	@Autowired
	private ChapterDao chapterDao;

	@Autowired
	private SectionDao sectionDao;
	
	@Autowired
	@PostConstruct
	public void setBaseDao() {
		this.baseDao=chapterDao;
	}

	@Override
	public List<Chapter> findBySystemCourseId(Long systemCourseId) {
		return chapterDao.findBySystemCourseId(systemCourseId);
	}
    @Override
	public 	List<Chapter> findByName(String name){
		return chapterDao.findByName(name);
	}
  @Override
  public int deleteByName(String name){
		return chapterDao.deleteByName(name);
  }

}
