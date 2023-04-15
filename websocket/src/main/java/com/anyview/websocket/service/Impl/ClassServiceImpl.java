package com.anyview.websocket.service.Impl;

import com.anyview.dao.ClassDao;
import com.anyview.dto.ClassSelectDto;
import com.anyview.entity.ClassEntity;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.websocket.service.ClassService;
import org.springframework.stereotype.Service;
import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/9
 */
@Service
public class ClassServiceImpl extends BaseServiceImpl<Long, ClassEntity> implements ClassService {

    @Resource
    private ClassDao classDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = classDao;
    }


    @Override
    public List<ClassSelectDto> getByPracticeId(Long practiceId) {
        return classDao.findByPracticeId(practiceId);
    }

}
