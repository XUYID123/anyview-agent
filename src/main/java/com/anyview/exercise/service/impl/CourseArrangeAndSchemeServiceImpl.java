package com.anyview.exercise.service.impl;

import com.anyview.dao.CourseArrangeAndSchemeDao;
import com.anyview.dao.CourseArrangeDao;
import com.anyview.dao.SchemeDao;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.entity.Scheme;
import com.anyview.exercise.service.CourseArrangeAndSchemeService;
import com.anyview.exercise.util.ExerciseHelper;
import com.anyview.exercise.util.PageUtil;
import com.anyview.exercise.util.SortComparator;
import com.anyview.exercise.util.SortUtil;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.AnyviewSystemUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CourseArrangeAndSchemeServiceImpl extends BaseServiceImpl<Long, CourseArrangeAndScheme> implements CourseArrangeAndSchemeService {

    @Autowired
    private CourseArrangeAndSchemeDao courseArrangeAndSchemeDao;

    @Autowired
    private CourseArrangeDao courseArrangeDao;

    @Autowired
    private SchemeDao schemeDao;

    @Override
    @PostConstruct
    public void setBaseDao(){
        this.baseDao = courseArrangeAndSchemeDao;
    }


    @Override
    public Map<String, Object> findByTidAndTerm(Integer pageNumber
            ,Integer pageSize
            , Map<String,Object> map
            , String term
            , String schemeName
            , String updatedBy
            , String sortPropertyName
            , String sortRule
    ){
        String currentTerm = ExerciseHelper.getCurrentTerm();
        List<String> terms;
        // 选择当前和历史全部
        if (ALL_TERM.equals(term)) {
            terms = courseArrangeDao.termList((Long) map.get("teacherId"), null, null)
                                    .stream()
                                    // 筛选不大于当前学期的
                                    .filter(t -> currentTerm.compareTo(t) >= 0)
                                    .collect(Collectors.toList());
            term = "全部学期";
        } else {
            terms = new LinkedList<>();
            // 默认当前学期
            if (term == null || "".equals(term)) {
                term = currentTerm;
                terms.add(term);
            } else {
                String queryTerm = "%" + term + "%";
                terms.add(queryTerm);
            }
        }
        // 遍历
        List<CourseArrangeAndScheme> list = new LinkedList<>();
        for (String t : terms) {
            map.put("term",t);
            List<CourseArrangeAndScheme> courseArrangeAndSchemes = courseArrangeAndSchemeDao.findByTidAndTerm(map);
            for(CourseArrangeAndScheme c : courseArrangeAndSchemes){
                c.setScheme(schemeDao.find(c.getSchemeId()));
            }
            list.addAll(courseArrangeAndSchemes);
        }
        //获取后去重（当一个作业表拥有多个课程编排）
        HashSet<Scheme> schemeList = (HashSet<Scheme>) list.stream()
                .map(CourseArrangeAndScheme::getScheme)
                .filter(e -> e.getStatus() == 1)
                .collect(Collectors.toSet());

        //根据作业表名称，更新者条件筛选表列
        List<Scheme> collect = new ArrayList<>();
        if(schemeName != null && !"".equals(schemeName)){
            collect  = schemeList.stream()
                  .filter(s -> s.getName().contains(schemeName)
                  )
                  .collect(Collectors.toList());
        }
        if(updatedBy != null && !"".equals(updatedBy)){
            collect =  schemeList.stream()
                  .filter(s -> s.getUpdatedBy().contains(updatedBy))
                  .collect(Collectors.toList());
        }
        List<Scheme> schemes = collect.size() > 0 ? collect : new ArrayList<>(schemeList);
        if (schemes.size() > 0) {
            schemes.sort(new SortComparator(Scheme.class, sortPropertyName, sortRule, "updatedDate"));
        }
        AnyviewPageInfo<Scheme> pageInfo = PageUtil.toPage(schemes, pageNumber, pageSize);
        HashMap<String, Object> resMap = new HashMap<>();
        resMap.put("list",pageInfo);
        resMap.put("term",term);
        return resMap;
    }

    @Override
    public Map<String, Object> findSchemeBySchoolIdAndTermAndCourseId(Map<String,Object> param) {
        String currentTerm = AnyviewSystemUtil.getThisTerm();
        String term = (String) param.get("term");
        param.remove("term");

        // 全部学期
        if (ALL_TERM.equals(term)) {
            param.put("term",null);
        } else {
            // 当前学期
            if (Objects.isNull(term)) {
                term = currentTerm;
            }
            param.put("term",term);
        }

        List<Scheme> schemes = schemeDao.findSchemeByUnIdAndCourseIdAndTerm(param);
        // 分页
        AnyviewPageInfo<Scheme> list = PageUtil.toPage(schemes, (Integer) param.get("pageNumber"), (Integer) param.get("pageSize"));

        Map<String, Object> resMap = new HashMap<>();
        resMap.put("list",list);
        resMap.put("term",term);
        return resMap;
    }

    @Override
    public List<CourseArrangeAndScheme> findByTidAndVid(Long teacherId,Long schemeId){
         HashMap<String,Object> map = new HashMap<>();
         map.put("TID",teacherId);
         map.put("VID",schemeId);
         return courseArrangeAndSchemeDao.findByTidAndVid(map);
    }

    @Override
    public List<CourseArrangeAndScheme> findByTid(Long teacherId,String term) {
        return courseArrangeAndSchemeDao.findByTid(teacherId,term);
    }

    @Override
    public List<Long> findAllClassIdsBySchemeIdAndSchoolId(Long vid, Long schoolId) {
        return courseArrangeAndSchemeDao.findAllClassIdsBySchemeIdAndSchoolId(vid,schoolId);
    }

    @Override
    public List<CourseArrangeAndScheme> findByCId(Long cId) {
        Map<String,Object> map = new HashMap<>();
        map.put("classId", cId);
        return courseArrangeAndSchemeDao.findByParams(map);
    }

    @Override
    public List<CourseArrangeAndScheme> findHomeworkArrange(Long teaId, String term, Long courseId, Long schemeId) {
        return courseArrangeAndSchemeDao.findHomeworkArrange(teaId, term, courseId, schemeId);
    }

    @Override
    public List<CourseArrangeAndScheme> findHomeworkArrangeByStu(Long stuId) {
        return courseArrangeAndSchemeDao.findListByStuId(stuId);
    }
}
