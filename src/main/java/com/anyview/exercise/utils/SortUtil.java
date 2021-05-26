package com.anyview.exercise.utils;

import com.anyview.dto.SchemeClassDto;
import com.anyview.dto.SchemeDetailDto;
import com.anyview.dto.StuExerciseDetail;
import com.anyview.dto.StuScore;
import com.anyview.entity.*;
import com.anyview.exercise.dto.DetectionBatchDetailDto;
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
     * 对SchemeDetailDto集合进行排序
     * @param list
     * @param sortPropertyName
     */
    public static void sortListSchemeDetailDto(List<SchemeDetailDto> list, String sortPropertyName, String sortRule, String defaultSortPropertyName) {
        if (Objects.isNull(sortPropertyName)) {
            sortPropertyName = defaultSortPropertyName;
        }
        switch (sortPropertyName.toLowerCase()) {
            case "pid": list.sort(Comparator.comparing(SchemeDetailDto::getPID)); break;
            case "vid": list.sort(Comparator.comparing(SchemeDetailDto::getVID)); break;
            case "vpname": list.sort((o1,o2) -> collator.compare(o1.getVPName(),o2.getVPName())); break;
            case "subject": list.sort((o1,o2) -> collator.compare(o1.getSubject(),o2.getSubject())); break;
            case "vchapname": list.sort((o1,o2) -> collator.compare(o1.getVChapName(),o2.getVChapName())); break;
            case "difficulty": list.sort(Comparator.comparing(SchemeDetailDto::getDifficulty)); break;
            case "passnum": list.sort(Comparator.comparing(SchemeDetailDto::getPassNum)); break;
            case "comprightavg": list.sort(Comparator.comparing(SchemeDetailDto::getCompRightAvg)); break;
            case "comperroravg": list.sort(Comparator.comparing(SchemeDetailDto::getCompErrorAvg)); break;
            case "runrightavg": list.sort(Comparator.comparing(SchemeDetailDto::getRunRightAvg)); break;
            case "runerroravg": list.sort(Comparator.comparing(SchemeDetailDto::getRunErrorAvg)); break;
            case "accumtimeavg": list.sort(Comparator.comparing(SchemeDetailDto::getAccumTimeAvg)); break;
            case "allcomprightavg": list.sort(Comparator.comparing(SchemeDetailDto::getAllCompRightAvg)); break;
            case "allcomperroravg": list.sort(Comparator.comparing(SchemeDetailDto::getAllCompErrorAvg)); break;
            case "allrunrightavg": list.sort(Comparator.comparing(SchemeDetailDto::getAllRunRightAvg)); break;
            case "allrunerroravg": list.sort(Comparator.comparing(SchemeDetailDto::getAllRunErrorAvg)); break;
            case "allaccumtimeavg": list.sort(Comparator.comparing(SchemeDetailDto::getAllAccumTimeAvg)); break;
            default: break;
        }
        if (SORT_DESC.equalsIgnoreCase(sortRule)) {
            Collections.reverse(list);
        }
    }

    /**
     * 对StuExerciseDetail集合进行排序
     * @param list
     * @param sortPropertyName
     */
    public static void sortListStuExerciseDetail(List<StuExerciseDetail> list, String sortPropertyName, String sortRule, String defaultSortPropertyName) {
        if (Objects.isNull(sortPropertyName)) {
            sortPropertyName = defaultSortPropertyName;
        }
        switch (sortPropertyName.toLowerCase()) {
            case "chapter": list.sort((o1,o2) -> collator.compare(o1.getChapter(),o2.getChapter())); break;
            case "questionname": list.sort((o1,o2) -> collator.compare(o1.getQuestionName(),o2.getQuestionName())); break;
            case "difficulty": list.sort(Comparator.comparing(StuExerciseDetail::getDifficulty)); break;
            case "cmprightcount": list.sort(Comparator.comparing(StuExerciseDetail::getCmpRightCount)); break;
            case "cmperrorcount": list.sort(Comparator.comparing(StuExerciseDetail::getCmpErrorCount)); break;
            case "runrightcount": list.sort(Comparator.comparing(StuExerciseDetail::getRunRightCount)); break;
            case "runerrcount": list.sort(Comparator.comparing(StuExerciseDetail::getRunErrCount)); break;
            case "accumtime": list.sort(Comparator.comparing(StuExerciseDetail::getAccumTime)); break;
            case "paperscore": list.sort(Comparator.comparing(StuExerciseDetail::getPaperScore)); break;
            case "attitudescore": list.sort(Comparator.comparing(StuExerciseDetail::getAttitudeScore)); break;
            default: break;
        }
        if (SORT_DESC.equalsIgnoreCase(sortRule)) {
            Collections.reverse(list);
        }
    }

    /**
     * 对SchemeClassDto集合进行排序
     * @param list
     * @param sortPropertyName
     */
    public static void sortListSchemeClassDto(List<SchemeClassDto> list, String sortPropertyName, String sortRule, String defaultSortPropertyName) {
        if (Objects.isNull(sortPropertyName)) {
            sortPropertyName = defaultSortPropertyName;
        }
        switch (sortPropertyName.toLowerCase()) {
            case "classname": list.sort((o1, o2) -> collator.compare(o1.getClassName(),o2.getClassName())); break;
            case "studentamount": list.sort(Comparator.comparing(SchemeClassDto::getStudentAmount)); break;
            case "passnum":
                list.sort(Comparator.comparing(SchemeClassDto::getAllNumInt));
                list.sort(Comparator.comparing(SchemeClassDto::getPassNumInt));
                break;
            default: break;
        }
        if (SORT_DESC.equalsIgnoreCase(sortRule)) {
            Collections.reverse(list);
        }
    }

    /**
     * 对StuScore集合进行排序
     * @param list
     * @param sortPropertyName
     * @param sortRule
     * @param defaultSortPropertyName
     */
    public static void sortListStuScore(List<StuScore> list, String sortPropertyName, String sortRule, String defaultSortPropertyName) {
        if (Objects.isNull(sortPropertyName)) {
            sortPropertyName = defaultSortPropertyName;
        }
        switch (sortPropertyName.toLowerCase()) {
            case "classname": list.sort((o1, o2) -> collator.compare(o1.getClassName(),o2.getClassName())); break;
            case "username": list.sort(Comparator.comparing(StuScore::getUsername)); break;
            case "name": list.sort((o1, o2) -> collator.compare(o1.getName(),o2.getName())); break;
            case "coursename": list.sort(((o1, o2) -> collator.compare(o1.getCourseName(),o2.getCourseName()))); break;
            case "tablename": list.sort(((o1, o2) -> collator.compare(o1.getTableName(),o2.getTableName()))); break;
            case "comprightcount": list.sort(Comparator.comparing(StuScore::getCompRightCount)); break;
            case "comperrorcount": list.sort(Comparator.comparing(StuScore::getCompErrorCount)); break;
            case "runrightcount": list.sort(Comparator.comparing(StuScore::getRunRightCount)); break;
            case "runerrorcount": list.sort(Comparator.comparing(StuScore::getRunErrorCount)); break;
            case "score": list.sort(Comparator.comparing(StuScore::getScore)); break;
            case "pagescore": list.sort(Comparator.comparing(StuScore::getPageScore)); break;
            case "attitudescore": list.sort(Comparator.comparing(StuScore::getAttitudeScore)); break;
            case "passnum":
                list.sort(Comparator.comparing(StuScore::getAllNumInt));
                list.sort(Comparator.comparing(StuScore::getPassNumInt));
                break;
            case "totalTime": list.sort(Comparator.comparing(StuScore::getTotalTime)); break;
            default: break;
        }
        if (SORT_DESC.equalsIgnoreCase(sortRule)) {
            Collections.reverse(list);
        }
    }

    /**
     * 对Scheme集合进行排序
     * @param list
     * @param sortPropertyName
     * @param sortRule
     * @param defaultSortPropertyName
     */
    public static void sortListScheme(List<Scheme> list, String sortPropertyName, String sortRule, String defaultSortPropertyName) {
        if (Objects.isNull(sortPropertyName)) {
            sortPropertyName = defaultSortPropertyName;
        }
        switch (sortPropertyName.toLowerCase()) {
            case "name": list.sort((o1, o2) -> collator.compare(o1.getName(),o2.getName())); break;
            case "createdby": list.sort((o1, o2) -> collator.compare(o1.getCreatedBy(),o2.getCreatedBy())); break;
            case "createddate": list.sort(Comparator.comparing(Scheme::getCreatedDate)); break;
            case "updatedby": list.sort((o1, o2) -> collator.compare(o1.getUpdatedBy(),o2.getUpdatedBy())); break;
            case "updateddate": list.sort(Comparator.comparing(Scheme::getUpdatedDate)); break;
            case "questioncount": list.sort(Comparator.comparing(Scheme::getQuestionCount)); break;
            case "coursename": list.sort((o1, o2) -> collator.compare(o1.getCourseName(),o2.getCourseName())); break;
            case "collegename": list.sort((o1, o2) -> collator.compare(o1.getCollegeName(),o2.getCollegeName())); break;
            case "schoolname": list.sort((o1, o2) -> collator.compare(o1.getSchoolName(),o2.getSchoolName())); break;
            case "passnum": list.sort(Comparator.comparing(Scheme::getPassNum)); break;
            case "totalchapternum": list.sort(Comparator.comparing(Scheme::getTotalChapterNum)); break;
            case "totalexercisenum": list.sort(Comparator.comparing(Scheme::getTotalExerciseNum)); break;
            default: break;
        }
        if (SORT_DESC.equalsIgnoreCase(sortRule)) {
            Collections.reverse(list);
        }
    }

    /**
     * 对VisualDto集合进行排序
     * @param list
     * @param sortPropertyName
     * @param sortRule
     * @param defaultSortPropertyName
     */
    public static <T,K> void sortListVisualDto(List<VisualDto<T,K>> list, String sortPropertyName, String sortRule, String defaultSortPropertyName) {
        if (Objects.isNull(sortPropertyName)) {
            sortPropertyName = defaultSortPropertyName;
        }
        switch (sortPropertyName.toLowerCase()) {
            case "name": list.sort((o1, o2) -> collator.compare(o1.getName(),o2.getName())); break;
            default: break;
        }
        if (SORT_DESC.equalsIgnoreCase(sortRule)) {
            Collections.reverse(list);
        }
    }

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
     * 对DetectionBatchDetailDto集合进行排序
     * @param list
     * @param sortPropertyName
     * @param sortRule
     * @param defaultSortPropertyName
     */
    public static void sortBatchDtoList(List<DetectionBatchDetailDto> list, String sortPropertyName, String sortRule, String defaultSortPropertyName){
        if (Objects.isNull(sortPropertyName)) {
            sortPropertyName = defaultSortPropertyName;
        }
        switch (sortPropertyName.toLowerCase()){
            case "createtime": list.sort(Comparator.comparing(DetectionBatchDetailDto::getCreateTime)); break;
            default:break;
        }
        if (SORT_DESC.equalsIgnoreCase(sortRule)) {
            Collections.reverse(list);
        }
    }
    
}
