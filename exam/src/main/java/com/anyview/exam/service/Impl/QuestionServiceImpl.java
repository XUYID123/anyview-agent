package com.anyview.exam.service.Impl;

import com.anyview.dao.ExerciseDao;
import com.anyview.dao.QuestionDao;
import com.anyview.dto.*;
import com.anyview.entity.Exercise;
import com.anyview.entity.Question;
import com.anyview.exam.constants.ChangeQuestionConstants;
import com.anyview.exam.dto.ChangeQuestionForStudent;
import com.anyview.exam.service.QuestionService;
import com.anyview.exam.util.XMLUtil;
import com.anyview.exam.websocket.WebsocketServer;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.XmlUtil;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import io.minio.Time;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;
import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;

import static org.aspectj.weaver.tools.cache.SimpleCacheFactory.path;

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
    @Transactional
    public ResultDto updateQuestion(Question question)  {
        //设置更新的情况
        UserInfo userInfo = CurrentUserInfo.get();
        question.setUpdatedBy(userInfo.getName());
        question.setUpdatedDate(new Date());
        //查找原先的问题作为对比
        Question oldQuestion = questionDao.find(question.getId());

        //当原本的问题改变的话  需要更新exercise的问题内容表单
        //首先判断是否启用  不起用就没事
        // 启用直接变化
        //如果是从 启用变成不起用  那么在前端显示的时候 就不会有这个题目  就不需要变动
        if (question.getEnabled()!=null &&
            question.getEnabled()==true  ){

            if (oldQuestion.getStdAnswer()!=null &&
                    !oldQuestion.getStuAnswer().replaceAll(" ","").equals(question.getStuAnswer().replaceAll(" ",""))){
                //看看题目是否一样 不一样的话 修改exercise的econtent
                List<Exercise> exerciseList = exerciseDao.getAll(Math.toIntExact(question.getId()));
                for (Exercise exercise : exerciseList) {
                    String oldContent = exercise.getContent();
                    String newContent = question.getStuAnswer();
                    String content = null;
                    String pre = null;
                    try {
                        content = oldContent.substring(newContent.indexOf("{") + 1);
                        pre = newContent.substring(0,newContent.indexOf("{") + 1);
                        exercise.setContent(pre + content);
                    } catch (Exception e) {
                        return ResultDto.buildImportantErrorMessage("输入的代码模版错误 请检查是否符合");
                    }
                    exerciseDao.updateToNew(exercise);
                }
            }
        }
        questionDao.update(question);

        /** 题目文件路径 */
        String FILES_PATH = "/var/my_anyview1/linux_any/";
        File exeFile = new File(FILES_PATH);
        for (File file : exeFile.listFiles()) {
            for (String fileName : file.list()) {
                if(fileName.equals(question.getName())){
                    // 循环寻找所有人的目标coderHandler 然后删除
                    // 问题是  如何让前端学生能够收到对应消息  进行exercise前端的修改呢？
                    // 这里应该是  要用到webSocket的知识了  告诉前端 要刷线用户的对应页面
                    // 异步重新获取题目和内容
                    // 广播出去 让他进行刷新
                    new File(FILES_PATH + file.getName() +"/" + fileName ).delete();
                    WebsocketServer.sendObjectMessage(new ChangeQuestionForStudent(ChangeQuestionConstants.changeQuestionCode,"题目被更改 请刷新题目"),3L,Long.parseLong(file.getName().substring(2)));
                }
            }
        }
        return ResultDto.buildSuccessMessage("题目更新成功");
    };



}
