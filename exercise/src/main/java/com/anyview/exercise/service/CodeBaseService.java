package com.anyview.exercise.service;

import com.anyview.dto.ResultDto;
import com.anyview.entity.CodeBase;
import com.anyview.service.BaseService;
import org.dom4j.DocumentException;

import java.text.ParseException;
import java.util.Date;
import java.util.List;

/**
 * @author dyr
 * @date 2022/2/20
 * @apiNote
 */
public interface CodeBaseService extends BaseService<Long, CodeBase> {

    /**
     * 批量检测存量数据(前)
     * @param status 存量检测阶段参数，0代表开始时间之前的检测,1代表开始之后的检测
     */
    ResultDto<?> batchInspection(Integer status);

    /**
     * 批量检测存量数据(后)
     * @param status
     * @param date
     * @throws ParseException
     */
     ResultDto<?> batchInspectionAfterTime(Integer status, String date) throws ParseException;

    /**
     * 增量检测存数据，并且将最高相似度返回
     * @param eid
     */
    void  incrementalDetection(Long eid);

    /**
     * 撤销某道题目的代码库内容
     * @param pid
     */
     ResultDto<?> changeCodeBaseStatus(Integer pid);


    /**
     * 初始化最高相似度为-1；
     */
     ResultDto<?> changeMostSimilarityStatus();


    /**
     * 获取两个比较得出的相似度代码相同部分高亮显示
     */
    ResultDto<?> getSimilarityContent(Long eid1, Long eid2, Long createId) throws DocumentException;


    /**
     * 获取对应最高相似度的学生信息
     * @param eid
     */
    ResultDto<?> getMostSimilarityStudents(List<Integer> eid);


    /**
     * 定时删除批量检测文件
     */
    void deleteFile();


    /**
     * 存量检测补丁
     */
    ResultDto<?> completeResult();

    /**
     *测试接口
     */
    ResultDto<?> test();

    /**
     * 获取学生代码相似度情况
     * @param eid
     * @return
     */
    ResultDto<?> stuMostSimilarCompare(Long eid);
}
