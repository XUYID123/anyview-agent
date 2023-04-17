package com.anyview.websocket.service.Impl;

import com.anyview.dao.StudentDao;
import com.anyview.entity.Student;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.AnyviewSystemUtil;
import com.anyview.websocket.service.StudentService;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/6
 */
@Service
public class StudentServiceImpl extends BaseServiceImpl<Long, Student> implements StudentService {

    @Resource
    private StudentDao studentDao;


    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = studentDao;
    }

    /**
     * 通过学生id查询该生当前学期所在班级的班级id
     * @param sId 学生id
     * @return
     */
    @Override
    public List<Long> findCurrentClassBySid(Long sId) {
        return studentDao.findCurrentClassBySid(sId, AnyviewSystemUtil.getThisTerm());
    }

}
