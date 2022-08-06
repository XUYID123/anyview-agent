package com.anyview.exercise.service.impl;

import com.anyview.dao.ClassAndStudentDao;
import com.anyview.dao.ClassDao;
import com.anyview.dao.LabExerciseDao;
import com.anyview.dao.LabQuestionDao;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.SchemeClassDto;
import com.anyview.entity.*;
import com.anyview.exercise.exception.DataSimpleException;
import com.anyview.exercise.service.LabExerciseService;
import com.anyview.exercise.util.PageUtil;
import com.anyview.exercise.util.SortComparator;
import com.anyview.service.impl.BaseServiceImpl;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author Makonike
 * @date 2022-08-06 12:51
 **/
public class LabExerciseServiceImpl extends BaseServiceImpl<Long, LabExercise> implements LabExerciseService {

    @Resource
    private LabExerciseDao labExerciseDao;

    @Resource
    private ClassDao classDao;

    @Resource
    private ClassAndStudentDao classAndStudentDao;

    @Resource
    private LabQuestionDao labQuestionDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = labExerciseDao;
    }

    @Override
    public AnyviewPageInfo<SchemeClassDto> getClassDataList(Long teacherId, Long courseId, Long schemeId, String term, Integer proportion, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        List<ClassEntity> classes = classDao.findListByHomeworkArrange(term, teacherId, courseId, schemeId);
        if (classes == null || classes.size() <= 0) {
            throw new DataSimpleException("作业表未关联班级");
        }
        classes = classes.stream().filter(c -> search == null || "".equals(search) || c.getName().contains(search)).collect(Collectors.toList());
        classes.forEach(c -> c.setStudentCount((long) classAndStudentDao.howManyStudents(c.getId())));
        // 获取实验题列表
        List<LabQuestion> questions = labQuestionDao.findBySchemeId(schemeId);
        if (questions == null || questions.size() <= 0) {
            throw new DataSimpleException("没有题目");
        }
        Map<Integer, List<LabQuestion>> chapterQuesMap = questions.stream().collect(Collectors.groupingBy(LabQuestion::getChapter));
        List<Integer> chapterList = chapterQuesMap.keySet().stream().sorted().collect(Collectors.toList());
        // 计算各个班级
        List<SchemeClassDto> schemeClassDs = new LinkedList<>();
        Map<String, Object> simpleFindParams = new HashMap<>(5);
        simpleFindParams.put("teacherId", teacherId);
        simpleFindParams.put("term", term);
        simpleFindParams.put("courseId", courseId);
        simpleFindParams.put("schemeId", schemeId);
        for (ClassEntity aClass : classes) {
            simpleFindParams.put("classId", aClass.getId());
            List<LabExercise> exercises = labExerciseDao.simpleFindList(simpleFindParams);
            if (exercises == null || exercises.size() <= 0) {
                continue;
            }
            Map<Long, List<LabExercise>> proExeMap = exercises.stream().collect(Collectors.groupingBy(LabExercise::getQuestionId));
            int target = (int) Math.ceil (1.0 * proportion * aClass.getStudentCount() / 100);;
            int passNum = 0;
            List<String> chapters = new LinkedList<>();
            // 各章节
            for (Integer chapter : chapterList) {
                int chapterPassCount = 0;
                // 各题目
                List<LabQuestion> quesList = chapterQuesMap.get(chapter);
                for (LabQuestion question : quesList) {
                    List<LabExercise> list = proExeMap.get(question.getId());
                    if (list == null || list.size() <= 0) {
                        continue;
                    }
                    // 大于目标则加1
                    chapterPassCount += (int) list.stream().filter(e -> e.getExerciseStatus() == 2).count() >= target ? 1 : 0;
                }
                chapters.add(String.valueOf(chapter) + '-' + chapterPassCount + '/' + quesList.size());
                passNum += chapterPassCount;
            }
            SchemeClassDto dto = new SchemeClassDto(aClass.getId(), schemeId, aClass.getName(),
                    Math.toIntExact(aClass.getStudentCount()), String.valueOf(passNum) + '/' + questions.size(),
                    chapters, passNum, chapterList.size());
            schemeClassDs.add(dto);
        }
        schemeClassDs.sort(new SortComparator(SchemeClassDto.class, sortPropertyName, sortRule, "className"));
        return PageUtil.toPage(schemeClassDs, pageNumber, pageSize);
    }
}
