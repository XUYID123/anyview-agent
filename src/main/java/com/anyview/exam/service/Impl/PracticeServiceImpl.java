package com.anyview.exam.service.Impl;

import com.anyview.dao.PracticeContentDao;
import com.anyview.dao.PracticeDao;
import com.anyview.dto.AnyviewPageable;
import com.anyview.entity.Practice;
import com.anyview.exam.service.PracticeService;
import com.anyview.service.impl.BaseServiceImpl;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author zxd
 * @date 2021-11-13 16:35
 **/
@Service
public class PracticeServiceImpl extends BaseServiceImpl<Long, Practice> implements PracticeService {

    @Autowired
    private PracticeDao practiceDao;

    @Autowired
    private PracticeContentDao practiceContentDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = practiceDao;
    }

    /**
     * 分页查找练习列表
     * @param pageable 分页的东西,包装成一个对象
     * @return 分页的练习列表
     */
    @Override
    public PageInfo<Practice> findByPage(AnyviewPageable pageable) {
        return super.findByPage(pageable);
    }

    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public Long addPractice(Practice practice) {
        practice.setQuestionNumber(practice.getPracticeContents().size());
        Long insert = practiceDao.insert(practice);
        practice.getPracticeContents().forEach(e -> e.setPracticeId(practice.getId()));
        if(insert > 0){
            // 插入班级联系
            practiceDao.insertPracticeClass(practice.getId(), practice.getClassIds());
            // 插入题目联系
            practiceContentDao.insert(practice.getPracticeContents());
            return insert;
        }
        return null;
    }

    /**
     * 删除练习
     * @param practiceId 练习id
     */
    @Override
    public Long deletePractice(Long practiceId) {
        return practiceDao.delete(practiceId);
    }

    /**
     * 更新练习，包括修改班级关系、课程编排关系和题目关系
     * @param practice 练习实体
     */
    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public Long updatePractice(Practice practice) {

        if(practice.getStatus() == 0){
            throw new RuntimeException("进行中的练习无法被更改！");
        }
        Integer questionNumber = getQuestionNumber(practice.getId());
        // 重置题目数
        practice.setQuestionNumber(questionNumber);

        // 删除原有班级关系
        practiceDao.deleteAllPracticeClass(practice.getId());
        // 重新插入班级关系
        practiceDao.insertPracticeClass(practice.getId(), practice.getClassIds());

        // 删除所有题目联系
        practiceContentDao.deleteAllByPracticeId(practice.getId());
        // 插入新的题目联系
        practiceContentDao.insert(practice.getPracticeContents());
        return update(practice);
    }

    /**
     * 有人交卷时自增提交人数
     * @param practiceId 练习id
     */
    @Override
    public void incrSubmitNumber(Long practiceId) {
        practiceDao.increSubmitNumber(practiceId);
    }

    /**
     * 获取某练习的题目数
     * @param practiceId 练习id
     * @return 某练习的题目数
     */
    @Override
    public Integer getQuestionNumber(Long practiceId) {
        return practiceDao.selectQuestionNumber(practiceId);
    }

    @Override
    public boolean checkNameIsSimilar(Practice practice) {
        Map<String, Object> param = new HashMap<>(3);
        param.put("name", practice.getName());
        param.put("createPersonId", practice.getIdOfCreatedBy());
        param.put("createPersonRoleId", practice.getRoleIdOfCreatedBy());

        List<Practice> byParams = practiceDao.findByParams(param);
        return byParams.size() > 0;
    }

    @Override
    protected void checkBeforeDelete(Long id) {
        Map<String, Object> param = new HashMap<>(1);
        param.put("id", id);
        List<Practice> practices = practiceDao.findByParams(param);
        if (CollectionUtils.isEmpty(practices)) {
            throw new RuntimeException("暂无该练习");
        }
        Practice practice = practices.get(0);
        if(practice.getStatus() == 0){
            throw new RuntimeException("无法删除已进行的练习！");
        }
    }
}
