package com.anyview.exercise.util;

import com.anyview.dto.SchemeClassDto;
import com.anyview.dto.SchemeDetailDto;
import com.anyview.dto.StuExerciseDetail;
import com.anyview.dto.StuScore;
import com.anyview.entity.*;
import com.anyview.exercise.dto.DetectionBatchDto;
import com.anyview.exercise.dto.DetectionResultDto;
import com.anyview.exercise.dto.VisualDto;

import java.text.Collator;
import java.util.*;

/**
 * exercise排序工具类
 *      需要指定字段排序的对象集合
 * @author xql
 * @date 2021.5.3
 */
public abstract class SortUtil {

    private static String SORT_DESC = "DESC";

    /**
     * 中文比较器
     */
    private static Collator collator = Collator.getInstance(Locale.SIMPLIFIED_CHINESE);

    /**
     * 对DetectionResultDto集合进行排序
     * @param list
     * @param sortPropertyName
     * @param sortRule
     * @param defaultSortPropertyName
     */
    public static void sortListDetectionResultDto(List<DetectionResultDto> list, String sortPropertyName, String sortRule, String defaultSortPropertyName){
        if (Objects.isNull(sortPropertyName)) {
            sortPropertyName = defaultSortPropertyName;
        }
        switch (sortPropertyName.toLowerCase()) {
            case "similarity": list.sort(Comparator.comparing(DetectionResultDto::getSimilarity)); break;
            case "count": list.sort(Comparator.comparing(DetectionResultDto::getCount)); break;
            case "avg": list.sort(Comparator.comparing(DetectionResultDto::getAvg)); break;
            case "cluster": list.sort(Comparator.comparing(DetectionResultDto::getCluster)); break;
            case "filenamea": list.sort(((o1, o2) -> collator.compare(o1.getFileNameA(),o2.getFileNameA()))); break;
            case "filenameb": list.sort(((o1, o2) -> collator.compare(o1.getFileNameB(),o2.getFileNameB()))); break;
            default: break;
        }
        if (SORT_DESC.equalsIgnoreCase(sortRule)) {
            Collections.reverse(list);
        }
    }

    /**
     * 对DetectionSingle集合进行排序
     * @param list
     * @param sortPropertyName
     * @param sortRule
     * @param defaultSortPropertyName
     */
    public static void sortSingleList(List<DetectionSingle> list, String sortPropertyName, String sortRule, String defaultSortPropertyName){
        if (Objects.isNull(sortPropertyName)) {
            sortPropertyName = defaultSortPropertyName;
        }
        switch (sortPropertyName.toLowerCase()) {
            case "createtime": list.sort(Comparator.comparing(DetectionSingle::getCreateTime)); break;
            case "filename": list.sort(Comparator.comparing(DetectionSingle::getFileName)); break;
            case "pname": list.sort(Comparator.comparing(DetectionSingle::getPName)); break;
            case "similarity": list.sort(Comparator.comparing(DetectionSingle::getSimilarity)); break;
            case "count": list.sort(Comparator.comparing(DetectionSingle::getCount)); break;
            case "avg": list.sort(Comparator.comparing(DetectionSingle::getAvg)); break;
            case "cluster": list.sort(Comparator.comparing(DetectionSingle::getCluster)); break;
            default: break;
        }
        if (SORT_DESC.equalsIgnoreCase(sortRule)) {
            Collections.reverse(list);
        }
    }

    /**
     * 对DetectionSingleRecord集合进行排序
     * @param list
     * @param sortPropertyName
     * @param sortRule
     * @param defaultSortPropertyName
     */
    public static void sortSingleRecordList(List<DetectionSingleRecord> list, String sortPropertyName, String sortRule, String defaultSortPropertyName){
        if (Objects.isNull(sortPropertyName)) {
            sortPropertyName = defaultSortPropertyName;
        }
        switch (sortPropertyName.toLowerCase()) {
            case "filenamea": list.sort((o1, o2) -> collator.compare(o1.getFileNameA(),o2.getFileNameA())); break;
            case "filenameb": list.sort((o1, o2) -> collator.compare(o1.getFileNameB(),o2.getFileNameB())); break;
            case "pname": list.sort(Comparator.comparing(DetectionSingleRecord::getPName)); break;
            case "similarity": list.sort(Comparator.comparing(DetectionSingleRecord::getSimilarity)); break;
            case "count": list.sort(Comparator.comparing(DetectionSingleRecord::getCount)); break;
            case "avg": list.sort(Comparator.comparing(DetectionSingleRecord::getAvg)); break;
            case "cluster": list.sort(Comparator.comparing(DetectionSingleRecord::getCluster)); break;
            default: break;
        }
        if (SORT_DESC.equalsIgnoreCase(sortRule)) {
            Collections.reverse(list);
        }
    }

    /**
     * 对DetectionPair集合进行排序
     * @param list
     * @param sortPropertyName
     * @param sortRule
     * @param defaultSortPropertyName
     */
    public static void sortPairList(List<DetectionPair> list, String sortPropertyName, String sortRule, String defaultSortPropertyName){
        if (Objects.isNull(sortPropertyName)) {
            sortPropertyName = defaultSortPropertyName;
        }
        switch (sortPropertyName.toLowerCase()){
            case "createtime": list.sort(Comparator.comparing(DetectionPair::getCreateTime)); break;
            case "filenamea": list.sort((o1, o2) -> collator.compare(o1.getFileNameA(),o2.getFileNameA())); break;
            case "filenameb": list.sort((o1, o2) -> collator.compare(o1.getFileNameB(),o2.getFileNameB())); break;
            case "pname": list.sort(Comparator.comparing(DetectionPair::getPName)); break;
            case "similarity": list.sort(Comparator.comparing(DetectionPair::getSimilarity)); break;
            case "count": list.sort(Comparator.comparing(DetectionPair::getCount)); break;
            case "avg": list.sort(Comparator.comparing(DetectionPair::getAvg)); break;
            case "cluster": list.sort(Comparator.comparing(DetectionPair::getCluster)); break;
            default:break;
        }
        if (SORT_DESC.equalsIgnoreCase(sortRule)) {
            Collections.reverse(list);
        }
    }

    /**
     * 对DetectionBatch集合进行排序
     * @param list
     * @param sortPropertyName
     * @param sortRule
     * @param defaultSortPropertyName
     */
    public static void sortBatchList(List<DetectionBatch> list, String sortPropertyName, String sortRule, String defaultSortPropertyName){
        if (Objects.isNull(sortPropertyName)) {
            sortPropertyName = defaultSortPropertyName;
        }
        switch (sortPropertyName.toLowerCase()){
            case "createtime": list.sort(Comparator.comparing(DetectionBatch::getCreateTime)); break;
            default:break;
        }
        if (SORT_DESC.equalsIgnoreCase(sortRule)) {
            Collections.reverse(list);
        }
    }

    /**
     * 对DetectionBatchRecord集合进行排序
     * @param list
     * @param sortPropertyName
     * @param sortRule
     * @param defaultSortPropertyName
     */
    public static void sortBatchRecordList(List<DetectionBatchRecord> list, String sortPropertyName, String sortRule, String defaultSortPropertyName){
        if (Objects.isNull(sortPropertyName)) {
            sortPropertyName = defaultSortPropertyName;
        }
        switch (sortPropertyName.toLowerCase()){
            case "filenamea": list.sort((o1, o2) -> collator.compare(o1.getFileNameA(),o2.getFileNameA())); break;
            case "filenameb": list.sort((o1, o2) -> collator.compare(o1.getFileNameB(),o2.getFileNameB())); break;
            case "similarity": list.sort(Comparator.comparing(DetectionBatchRecord::getSimilarity));
            case "count": list.sort(Comparator.comparing(DetectionBatchRecord::getCount)); break;
            case "avg": list.sort(Comparator.comparing(DetectionBatchRecord::getAvg)); break;
            case "cluster": list.sort(Comparator.comparing(DetectionBatchRecord::getCluster)); break;
            default:break;
        }
        if (SORT_DESC.equalsIgnoreCase(sortRule)) {
            Collections.reverse(list);
        }
    }

    /**
     * 对DetectionBatchDto集合进行排序
     * @param list
     * @param sortPropertyName
     * @param sortRule
     * @param defaultSortPropertyName
     */
    public static void sortBatchDtoList(List<DetectionBatchDto> list, String sortPropertyName, String sortRule, String defaultSortPropertyName){
        if (Objects.isNull(sortPropertyName)) {
            sortPropertyName = defaultSortPropertyName;
        }
        switch (sortPropertyName.toLowerCase()){
            case "createtime": list.sort(Comparator.comparing(DetectionBatchDto::getCreateTime)); break;
            default:break;
        }
        if (SORT_DESC.equalsIgnoreCase(sortRule)) {
            Collections.reverse(list);
        }
    }
    
}
