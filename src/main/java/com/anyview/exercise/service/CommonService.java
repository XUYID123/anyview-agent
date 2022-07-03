package com.anyview.exercise.service;

import com.anyview.entity.Exercise;
import com.anyview.entity.SchemeContentTable;
import org.dom4j.DocumentException;

import java.util.List;
import java.util.Map;

/**
 * 公共接口
 */
public interface CommonService {
    /**
     * 解析exercise的相关xml
     * @param exercise
     * @throws DocumentException
     */
    void parseXml(Exercise exercise);

    /**
     * 将模糊查询的学期转为可带入sql的参数
     * // null => 当前。 ”全部学期“ => null
     * @param term
     * @return
     */
    String getTerm(String term);

    /**
     * 将作业表内容根据不同章节分组
     * @param sctList 作业表内容集合
     * @return 分组完的集合
     */
    Map<Integer, List<SchemeContentTable>> sctListGroupByChapter(List<SchemeContentTable> sctList);

    /**
     * 获取下一学期
     * @param term 当前学期
     * @return
     */
    String nextTerm(String term);

    /**
     * 在区间内获取下一学期
     * @param nowTerm 当前学期
     * @param startTerm 开始学期
     * @param endTerm 结束学期
     * @return
     */
    String nextTerm(String nowTerm, String startTerm, String endTerm);

    boolean isPermissionNotLessThanTeacher(String token);

    boolean isPermissionNotLessThanSchoolManager(String token);
}
