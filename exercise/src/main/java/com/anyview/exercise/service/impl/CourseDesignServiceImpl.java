package com.anyview.exercise.service.impl;

import com.anyview.constants.ExamplanEnum;
import com.anyview.dao.ClassAndStudentDao;
import com.anyview.dao.ClassDao;
import com.anyview.dao.CourseDesignExerciseDao;
import com.anyview.dao.CourseDesignQuestionDao;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.SchemeClassDto;
import com.anyview.entity.ClassEntity;
import com.anyview.entity.CourseDesignExercise;
import com.anyview.entity.CourseDesignQuestion;
import com.anyview.exercise.exception.DataSimpleException;
import com.anyview.exercise.service.CourseDesignService;
import com.anyview.exercise.util.PageUtil;
import com.anyview.exercise.util.SortComparator;
import com.anyview.service.impl.BaseServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.IterableUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author ou`zi`ming
 * @date 2023年11月22日17时
 * discription
 */
@Slf4j
@Service
@Transactional(rollbackFor = {Exception.class, Error.class})
public class CourseDesignServiceImpl extends BaseServiceImpl<Long, CourseDesignExercise> implements CourseDesignService {

    @Resource
    private  CourseDesignExerciseDao courseDesignExerciseDao;

    @Resource
    private ClassDao classDao;

    @Resource
    private ClassAndStudentDao classAndStudentDao;

    @Resource
    private CourseDesignQuestionDao courseDesignQuestionDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = courseDesignExerciseDao;
    }



    @Override
    public AnyviewPageInfo<SchemeClassDto> getClassDataList(Long teacherId, Long courseId, Long schemeId, String term, Integer proportion, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        List<ClassEntity> classes = classDao.findListByHomeworkArrange(term, teacherId, courseId, schemeId);
        if (IterableUtils.isEmpty(classes)) {
            throw new DataSimpleException("作业表未关联班级");
        }
        classes = classes.stream().filter(c -> search == null || "".equals(search) || c.getName().contains(search)).collect(Collectors.toList());
        classes.forEach(c -> c.setStudentCount((long) classAndStudentDao.howManyStudents(c.getId())));
        List<CourseDesignQuestion> questions = courseDesignQuestionDao.findBySchemeId(schemeId);
        if (IterableUtils.isEmpty(questions)) {
            throw new DataSimpleException("没有题目");
        }
        Map<Integer,List<CourseDesignQuestion>> chapterQuesMap = questions.stream()
                .collect(Collectors.groupingBy(CourseDesignQuestion::getChapter));
        List<Integer> chapterList = chapterQuesMap.keySet().stream()
                .sorted().collect(Collectors.toList());
        // 计算各个班级
        List<SchemeClassDto> schemeClassDs = new LinkedList<>();
        Map<String, Object> simpleFindParams = new HashMap<>(5);
        simpleFindParams.put("teacherId", teacherId);
        simpleFindParams.put("term", term);
        simpleFindParams.put("courseId", courseId);
        simpleFindParams.put("schemeId", schemeId);
        for(ClassEntity aClass : classes){
            simpleFindParams.put("classId",aClass.getId());
            List<CourseDesignExercise> exercises = courseDesignExerciseDao.simpleFindList(simpleFindParams);
            if(IterableUtils.isEmpty(exercises)){
                continue;
            }
            //CourseDesignExercise里面的question是Integer类型
            Map<Integer, List<CourseDesignExercise>> proExeMap = exercises.stream().collect(Collectors.groupingBy(CourseDesignExercise::getQuestionId));
            int target = (int)Math.ceil(1.0 * proportion * aClass.getStudentCount() / 100);
            int passNum = 0;
            int allNum = 0;
            List<String> chapters = new LinkedList<>();
            //各章节
            for(Integer chapter : chapterList){
                int chapterPassCount = 0;
                //各题目
                List<CourseDesignQuestion> questionList = chapterQuesMap.get(chapter);
                allNum += questionList.size();
                for(CourseDesignQuestion question : questionList){
                    List<CourseDesignExercise> list = proExeMap.get(question.getId());
                    if (list == null || list.size() <= 0){
                        continue;
                    }
                    // 大于目标则加1
                    chapterPassCount += (int) list.stream().
                            filter(e -> ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue().equals(e.getExerciseStatus())).
                            count() >= target ? 1 : 0;
                }
                chapters.add(String.valueOf(chapter) + '-' + chapterPassCount + '/' + questionList.size());
                passNum += chapterPassCount;
            }
            SchemeClassDto dto = new SchemeClassDto(aClass.getId(), schemeId, aClass.getName(),Math.toIntExact(aClass.getStudentCount()),String.valueOf(passNum) + '/' + questions.size(),chapters,passNum,allNum);
            schemeClassDs.add(dto);
        }
        schemeClassDs.sort(new SortComparator(SchemeClassDto.class,sortPropertyName,sortRule,"className"));
        return PageUtil.toPage(schemeClassDs, pageNumber, pageSize);
    }



}
