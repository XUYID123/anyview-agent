package com.anyview.exercise.service.impl;

import com.anyview.dao.ChapterDao;
import com.anyview.entity.Chapter;
import com.anyview.exercise.service.ChapterService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;

@Service
public class ChapterServiceImpl extends BaseServiceImpl<Long, Chapter> implements ChapterService {

    @Autowired
    private ChapterDao chapterDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = chapterDao;
    }
}
