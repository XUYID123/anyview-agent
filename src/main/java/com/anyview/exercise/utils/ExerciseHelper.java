package com.anyview.exercise.utils;

import com.anyview.dto.SchemeDetailDto;
import com.anyview.entity.Exercise;
import com.anyview.entity.SchemeContentTable;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;

import java.util.*;
import java.util.concurrent.ScheduledThreadPoolExecutor;

/**
 * exercise工具类
 * @Author xql
 */
@Slf4j
public abstract class ExerciseHelper {

    /** 计划任务线程池 , 可执行计划任务 , 也可执行普通任务 */
    public static final ScheduledThreadPoolExecutor SCHEDULED_THREAD_POOL = new ScheduledThreadPoolExecutor(16);

    /**
     * 将作业表内容根据不同章节分组
     * @param sctList 作业表内容集合
     * @return 分组完的集合
     */
    public static Map<Integer, List<SchemeContentTable>> sctListGroupByChapter(List<SchemeContentTable> sctList) {
        Map<Integer, List<SchemeContentTable>> map = new HashMap<>();
        for (SchemeContentTable sct : sctList) {
            Integer chapter = sct.getQuestion().getChapter();
            if (!map.containsKey(chapter)) {
                map.put(chapter, new LinkedList<>());
            }
            map.get(chapter).add(sct);
        }
        return map;
    }

    /**
     * 对空值的转化
     * @param o 需要判断的对象
     * @param defaultValue 被判断的对象为空时，返回的默认值
     * @param <T> 泛形
     * @return
     */
    public static <T> T parseIfNull(T o, T defaultValue) {
        return o == null ? defaultValue : o;
    }

    /**
     * 获取当前学期
     * @return
     */
    public static String getCurrentTerm(){
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        String term;
        if (month == 0) {
            year--;
            // month = 7;
            term = year + "秋";
        } else if (month >= 7) {
            // month = 7;
            term = year + "秋";
        } else {
            // month = 1;
            term = year + "春";
        }
        return term;
    }

    /**
     * 设置SchemeDetailDto
     * @param dto
     * @param map
     */
    public static void setSchemeDetailDto(SchemeDetailDto dto, Map<String,Object> map) {
        int passNum = (int) map.get("passNum");

        dto.setPassNum(passNum);
        dto.setCompRightAvg(((float) map.get("compRightAvg")));
        dto.setCompErrorAvg(((float) map.get("compErrorAvg")));
        dto.setRunRightAvg(((float) map.get("runRightAvg")));
        dto.setRunErrorAvg(((float) map.get("runErrorAvg")));
        // 秒
        dto.setAccumTimeAvg(((Long) map.get("accumTimeAvg")));

        dto.setAllCompRightAvg(((float) map.get("allCompRightAvg")));
        dto.setAllCompErrorAvg(((float) map.get("allCompErrorAvg")));
        dto.setAllRunRightAvg(((float) map.get("allRunRightAvg")));
        dto.setAllRunErrorAvg(((float) map.get("allRunErrorAvg")));
        dto.setAllAccumTimeAvg(((Long) map.get("allAccumTimeAvg")));
    }

    /**
     * 解析exercise的相关xml
     * @param exercise
     * @throws DocumentException
     */
    public static void parseXml(Exercise exercise) {
        XmlUtil xmlUtil = new XmlUtil();

        try {
            // 解析答案
            if (exercise.getContent() == null) {
                exercise.setContent(xmlUtil.convertToXmlText("econtent",""));
            }
            exercise.setContent("\n" + DocumentHelper.parseText(exercise.getContent()).selectSingleNode("//econtent").getText());
            // 解析教师评语
            if (exercise.getComment() == null) {
                exercise.setComment(xmlUtil.convertToXmlText("ecomment",""));
            }
            exercise.setComment("\n" + DocumentHelper.parseText(exercise.getComment()).selectSingleNode("//ecomment").getText());
        } catch (DocumentException e) {
            log.error(e.getMessage());
        }
        // 解析错误测试数据集合
        String errorOrder = exercise.getErrorOrder();
        if (errorOrder != null) {
            errorOrder = errorOrder.replaceAll("<br>", "\n");
            errorOrder = errorOrder.substring(1, errorOrder.length() - 1);
            exercise.setErrorOrder("\n" + errorOrder);
        }
    }


}
