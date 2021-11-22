package com.anyview.exercise.service;

import com.alibaba.fastjson.JSONObject;
import com.anyview.entity.*;
import com.anyview.exercise.dto.DetectionBatchDetailDto;
import com.anyview.exercise.dto.DetectionBatchDto;
import com.anyview.exercise.dto.DetectionBatchRecordDto;
import com.anyview.exercise.dto.DetectionResultDto;
import org.dom4j.DocumentException;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Future;

/**
 * @Author hwy
 * @Date 2021/4/19
 */

public interface DetectionService {

    /**
     * 单人检测
     * @param vId 作业表id
     * @param pId 题目id
     * @param sId 学生id
     * @param createId 检测操作者id
     * @param date 检测时间
     * @return
     * @throws DocumentException
     */
    Future<List<DetectionResultDto>> singleDetection(Long vId, Long pId, Long sId, Long createId, Date date) throws DocumentException;

    /**
     * 获取历史单人检测信息
     * @param createId 检测操作者id
     * @return
     */
    List<DetectionSingle> getSingle(Long createId);

    /**
     * 获取历史单人检测结果
     * @param singleId 单人检测信息表id
     * @return
     */
    List<DetectionSingleRecord> getSingleRecord(String singleId);

    /**
     * 清除单人检测结果
     * @param singleIds 单人检测信息表id数组
     * @return
     */
    Long[] clearSingle(String[] singleIds);

    /**
     * 删除单人检测记录
     * @param singleIds 单人检测信息表id数组
     * @return
     */
    Long deleteSingle(String[] singleIds);

    /**
     * 发送单人检测报告邮件
     * @param createId 检测操作者id
     * @param roleId 检测操作者角色
     * @param singleIds 单人检测信息表id数组
     */
    void mailSingle(Long createId, Long roleId, String[] singleIds);

    /**
     * 导入文件
     * @param multipartFile 上传的源文件
     * @param file 目标文件
     * @return
     * @throws IOException
     */
    JSONObject importFile(MultipartFile multipartFile, File file) throws IOException;

    void deleteImport();

    /**
     * 两两检测（上传检测）
     * @param map 包含待检测答案及相关信息的map
     * @param createId 检测操作者id
     * @param date 检测时间
     * @return
     */
    DetectionResultDto pairDetectionImport(Map<String, String> map, Long createId, Date date);

    /**
     * 两两检测（在线检测）
     * @param vId 作业表id
     * @param pId 题目id
     * @param sId1 学生1id
     * @param sId2 学生2id
     * @param createId 检测操作者id
     * @param date 检测时间
     * @return
     * @throws DocumentException
     */
    DetectionResultDto pairDetectionOnline(Long vId, Long pId, Long sId1, Long sId2, Long createId, Date date) throws DocumentException;

    /**
     * 获取历史两两检测结果
     * @param createId 检测操作者id
     * @return
     */
    List<DetectionPair> getPair(Long createId);

    /**
     * 清除两两检测结果
     * @param ids 两两检测记录表id数组
     * @return
     */
    Long clearPair(Long[] ids);

    /**
     * 删除两两检测记录
     * @param ids 两两检测记录表id数组
     * @return
     */
    Long deletePair(Long[] ids);

    /**
     * 发送两两检测报告邮件
     * @param createId 检测操作者id
     * @param roleId 检测操作者角色
     * @param ids 两两检测记录表id数组
     */
    void mailPair(Long createId, Long roleId, Long[] ids);

    /**
     * 批量检测（上传检测）
     * @param multipartFiles 上传的文件
     * @param createId 检测操作者id
     * @param date 检测时间
     * @return
     * @throws IOException
     */
    Future<List<BatchDetectionResult>> batchDetectionImport(List<MultipartFile> multipartFiles, Long createId, Date date) throws IOException;

    /**
     * 批量检测（在线检测）
     * @param cIds 班级id
     * @param courseId 课程id
     * @param vId 作业表id
     * @param createId 检测操作者id
     * @param date 检测时间
     * @return
     */
    Future<List<DetectionResultDto>> batchDetectionOnline(Long[] cIds, Long courseId, Long vId, Long createId, Date date) throws DocumentException;

    /**
     * 获取历史批量检测信息（上传检测）
     * @param createId 检测操作者id
     * @return
     */
    List<DetectionBatch> getBatchImport(Long createId);

    /**
     * 获取历史批量检测结果（上传检测）
     * @param batchId 批量检测信息表id
     * @return
     */
    List<DetectionBatchRecord> getBatchRecordImport(String batchId);

    /**
     * 获取历史批量检测信息（在线检测）
     * @param createId 检测操作者id
     * @return
     */
    List<DetectionBatchDto> getBatchOnline(Long createId);

    /**
     * 获取历史批量检测信息详情（在线检测）
     * @param batchCode 检测批号
     * @return
     */
    List<DetectionBatchDetailDto> getBatchDetail(String batchCode);

    /**
     * 获取历史批量检测结果（在线检测）
     * @param batchId 批量检测信息表id
     * @param sId 学生id
     * @param pId 题目id
     * @return
     */
    List<DetectionBatchRecordDto> getBatchRecordOnline(String batchId, Long sId, Long pId);

    /**
     * 清除批量检测结果
     * @param batchCodes 批量检测批号数组
     * @return
     */
    Future<Long[]> clearBatch(String[] batchCodes);

    /**
     * 删除批量检测记录
     * @param batchCodes 批量检测批号数组
     * @return
     */
    Long deleteBatch(String[] batchCodes);

    /**
     * 发送批量检测报告邮件（上传检测）
     * @param createId 检测操作者id
     * @param roleId 检测操作者角色
     * @param batchIds 批量检测信息表id数组
     */
    void mailBatchImport(Long createId, Long roleId, String[] batchIds);

    /**
     * 发送批量检测报告邮件（在线检测）
     * @param createId 检测操作者id
     * @param roleId 检测操作者角色
     * @param batchCodes 检测批号数组
     */
    void mailBatchOnline(Long createId, Long roleId, String[] batchCodes);
}
