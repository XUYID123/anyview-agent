package com.anyview.exam.service.Impl;

import com.anyview.dao.ExerciseDao;
import com.anyview.dao.QuestionDao;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.UserInfo;
import com.anyview.dto.WorktableQuestion;
import com.anyview.entity.Exercise;
import com.anyview.entity.Question;
import com.anyview.exam.service.QuestionService;
import com.anyview.exam.util.XMLUtil;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.XmlUtil;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import io.minio.Time;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/12
 */
@Service
public class QuestionServiceImpl extends BaseServiceImpl<Long, Question> implements QuestionService {

    @Resource
    private QuestionDao questionDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = questionDao;
    }

    @Override
    public List<WorktableQuestion> findByWorkingTableVid(Long vId) {
        return questionDao.findByWorkingTableVid(vId);
    }

//    @Override
//    public PageInfo<Question> findByPage(AnyviewPageable pageable) {
//        if (pageable.isPageable()) {
//            PageHelper.startPage(pageable.getPageNumber(), pageable.getPageSize());
//        }
//        return new PageInfo<>(questionDao.findByParams(pageable.getParams()));
//    }

    @Override
    public List<Question> findBySchemeId(Long schemeId) {
        return questionDao.findBySchemeId(schemeId);
    }


    @Resource
    private ExerciseDao exerciseDao;

    @Override
    public Long update(Question question)  {
        //设置更新的情况
        UserInfo userInfo = CurrentUserInfo.get();
        question.setUpdatedBy(userInfo.getName());
        question.setUpdatedDate(new Date());
        //查找原先的问题作为对比
        Question oldQuestion = questionDao.find(question.getId());
        //当原本的问题改变的话  需要更新exercise的问题内容表单
        if (oldQuestion.getContent()!=null ||
                oldQuestion.getStdAnswer()!=null ||
                !oldQuestion.getContent().equals(question.getContent())  ||
                !oldQuestion.getStuAnswer().equals(question.getStuAnswer())){
            //出现不同之后 直接让所有数据清空  考虑到会有同学正在做题导致数据不变
            //然后到了保存时间的时候 将原先的题目数据保存回去  我们需要先将所有同学全部踢出
            List<Exercise> list = exerciseDao.findSimpleListBySCVP(null, null, null, question.getId());

            for (Exercise exercise : list) {
              Exercise newExercise = new Exercise();
              newExercise.setPid(exercise.getPid());
              newExercise.setCid(exercise.getCid());
              newExercise.setEid(exercise.getEid());
              newExercise.setVid(exercise.getPid());
              newExercise.setSid(exercise.getSid());
              newExercise.setCreateTime(exercise.getCreateTime());
                try {
                    /*这个是代码格式转化*/
                    newExercise.setContent(new XMLUtil().stringToXML_String(question.getStuAnswer()));
                    //new XMLUtil().parseDocument(); 这个是代码转化回来的代码
                } catch (TransformerConfigurationException e) {
                    newExercise.setContent("");
                }




            }


        }
        questionDao.update(question);
        return 1L;

    };
}
