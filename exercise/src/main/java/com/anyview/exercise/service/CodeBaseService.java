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
 * @data 2022/2/20
 * @apiNote
 */
public interface CodeBaseService extends BaseService<Long, CodeBase> {

    /**
     * 增量检测存数据，并且将最高相似度返回
     * @param eid
     * @return
     */
    void  incrementalDetection(Long eid);


    /**
     * 撤销某道题目的代码库内容,即改变状态
     * @param pid
     * @return
     */
    ResultDto changeCodeBaseStatus(Integer pid);




    /**
     * 获取两个比较得出的相似度代码相同部分高亮显示
     * @return
     */
    ResultDto getSimilarityContent(Long eid1, Long eid2,Long createId) throws DocumentException;



    /**
     * 获取对应最高相似度的学生信息
     * @param eid
     * @return
     */
    ResultDto getMostSimilarityStudents(List<Integer> eid);



}
