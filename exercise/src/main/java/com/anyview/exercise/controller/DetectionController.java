package com.anyview.exercise.controller;

import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.OperateMessage;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.ResultDto;
import com.anyview.entity.*;
import com.anyview.exercise.dto.DetectionBatchDetailDto;
import com.anyview.exercise.dto.DetectionBatchDto;
import com.anyview.exercise.dto.DetectionBatchRecordDto;
import com.anyview.exercise.dto.DetectionResultDto;
import com.anyview.exercise.service.DetectionService;
import com.anyview.exercise.service.ExerciseService;
import com.anyview.exercise.service.StudentService;
import com.anyview.exercise.util.PageUtil;
import com.anyview.exercise.util.SortComparator;
import com.anyview.utils.JwtUtil;
import org.dom4j.DocumentException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

/**
 * @Author hwy
 * @Date 2021/4/10
 */

@RestController
@RequestMapping("/detection")
public class DetectionController {

    @Autowired
    ExerciseService exerciseService;
    @Autowired
    StudentService studentService;
    @Autowired
    DetectionService detectionService;

    @Value("${detection.path}")
    private String UPLOAD_PATH;

    /**
     * 单人检测
     * @param token
     * @param vId 作业表id
     * @param pId 题目id
     * @param sId 学生id
     * @return
     * @throws DocumentException
     */
    @PostMapping("/single")
    public ResultDto<?> singleDetection(@RequestHeader("token") String token,
                                        @RequestParam("vId") Long vId,
                                        @RequestParam("pId") Long pId,
                                        @RequestParam("sId") Long sId) throws DocumentException, ExecutionException, InterruptedException {
        Date date = new Date();
        Long createId = JwtUtil.getCurrentUser(token).getId();
        Future<List<DetectionResultDto>> singleAsyncResult = detectionService.singleDetection(vId, pId, sId, createId, date);
        List<DetectionResultDto> drDtoList = singleAsyncResult.get();
        return ResultDto.buildSuccessData(drDtoList);
    }

    /**
     * 获取历史单人检测信息
     * @param token
     * @param pageNumber
     * @param pageSize
     * @param sortPropertyName
     * @param sortRule
     * @return
     */
    @GetMapping("/getSingle")
    public ResultDto<?> getSingle(@RequestHeader("token") String token,
                                  Integer pageNumber, Integer pageSize,
                                  String sortPropertyName, String sortRule){
        List<DetectionSingle> singleList = detectionService.getSingle(JwtUtil.getCurrentUser(token).getId());
        //排序
        singleList.sort(new SortComparator(DetectionSingle.class, sortPropertyName, sortRule, "createTime"));
        //分页
        AnyviewPageInfo<DetectionSingle> pageInfo = PageUtil.toPage(singleList, pageNumber, pageSize);
        return ResultDto.buildSuccessData(pageInfo);
    }

    /**
     * 获取历史单人检测结果
     * @param singleId 单人检测信息表id
     * @param search
     * @param pageNumber
     * @param pageSize
     * @param sortPropertyName
     * @param sortRule
     * @return
     */
    @GetMapping("getSingleRecord")
    public ResultDto<?> getSingleRecord(@RequestParam("singleId") String singleId,
                                        String search,
                                        Integer pageNumber, Integer pageSize,
                                        String sortPropertyName, String sortRule){
        List<DetectionSingleRecord> singleRecordList = detectionService.getSingleRecord(singleId);
        List<DetectionSingleRecord> resList = singleRecordList;
        //筛选
        if (search != null && !"".equals(search)){
            resList = singleRecordList.stream().filter(e -> e.getFileNameB().contains(search)).collect(Collectors.toList());
        }
        //排序
        resList.sort(new SortComparator(DetectionSingleRecord.class, sortPropertyName, sortRule, "similarity"));
        //分页
        AnyviewPageInfo<DetectionSingleRecord> pageInfo = PageUtil.toPage(resList, pageNumber, pageSize);
        return ResultDto.buildSuccessData(pageInfo);
    }

    /**
     * 清除单人检测结果
     * @param singIds 单人检测信息表id
     * @return
     */
    @GetMapping("/clearSingle")
    public ResultDto<?> clearSingle(@RequestParam("singleIds") String[] singIds){
        Long[] result = detectionService.clearSingle(singIds);
        return ((result[0]>0)&&(result[1]>0)) ? ResultDto.buildSuccessMessage(OperateMessage.OPERATE_SUCCESS) : ResultDto.buildSimpleErrorMessage(OperateMessage.OPERATE_FALSE);
    }

    /**
     * 删除单人检测记录
     * @param singIds 单人检测信息表id
     * @return
     */
    @GetMapping("/deleteSingle")
    public ResultDto<?> deleteSingle(@RequestParam("singleIds") String[] singIds){
        Long result = detectionService.deleteSingle(singIds);
        return (result>0) ? ResultDto.buildSuccessMessage(OperateMessage.OPERATE_SUCCESS) : ResultDto.buildSimpleErrorMessage(OperateMessage.OPERATE_FALSE);
    }

    /**
     * 发送单人检测报告邮件
     * @param token
     * @param singleIds 单人检测信息表id数组
     * @return
     */
    @GetMapping("/mailSingle")
    public ResultDto<?> mailSingle(@RequestHeader("token") String token,
                                   @RequestParam("singleIds") String[] singleIds){
        Long createId = JwtUtil.getCurrentUser(token).getId();
        Long roleId = JwtUtil.getCurrentUser(token).getRoleId();
        detectionService.mailSingle(createId, roleId, singleIds);
        return ResultDto.buildSuccessData("发送完毕");
    }

    /**
     * 导入文件
     * @param multipartFile 上传的文件
     * @return
     * @throws IOException
     */
    @PostMapping("/import")
    public ResultDto<JSONObject> importFile(@RequestParam("file") MultipartFile multipartFile) throws IOException {
        File file = new File(UPLOAD_PATH + "tempFileDir");
        JSONObject jsonObject = detectionService.importFile(multipartFile, file);
        return ResultDto.buildSuccessData(jsonObject);
    }

    /**
     * 两两检测（上传检测）
     * @param token
     * @param map 包含待检测答案及相关信息的map
     * @return
     */
    @PostMapping("/pairImport")
    public ResultDto<DetectionResultDto> pairDetectionImport(@RequestHeader("token") String token,
                                                             @RequestBody Map<String,String> map){
        Date date = new Date();
        Long createId = JwtUtil.getCurrentUser(token).getId();
        DetectionResultDto drDto = detectionService.pairDetectionImport(map, createId, date);
        return ResultDto.buildSuccessData(drDto);
    }

    /**
     * 两两检测（在线检测）
     * @param token
     * @param vId 作业表id
     * @param pId 题目id
     * @param sId1 学生1id
     * @param sId2 学生2id
     * @return
     * @throws DocumentException
     */
    @GetMapping("/pairOnline")
    public ResultDto<DetectionResultDto> pairDetectionOnline(@RequestHeader("token") String token,
                                                             @RequestParam("vId") Long vId,
                                                             @RequestParam("pId") Long pId,
                                                             @RequestParam("sId1") Long sId1,
                                                             @RequestParam("sId2") Long sId2) throws DocumentException {
        Date date = new Date();
        Long createId = JwtUtil.getCurrentUser(token).getId();
        DetectionResultDto drDto = detectionService.pairDetectionOnline(vId, pId, sId1, sId2, createId, date);
        return ResultDto.buildSuccessData(drDto);
    }

    /**
     * 获取历史两两检测结果
     * @param token
     * @param search
     * @param pageNumber
     * @param pageSize
     * @param sortPropertyName
     * @param sortRule
     * @return
     */
    @GetMapping("/getPair")
    public ResultDto<?> getPair(@RequestHeader("token") String token,
                                String search,
                                Integer pageNumber, Integer pageSize,
                                String sortPropertyName, String sortRule){
        List<DetectionPair> pairList = detectionService.getPair(JwtUtil.getCurrentUser(token).getId());
        List<DetectionPair> resList = pairList;
        //筛选
        if (search != null && !"".equals(search)){
            resList = pairList.stream().filter(e -> (e.getFileNameA().contains(search) || e.getFileNameB().contains(search))).collect(Collectors.toList());
        }
        //排序
        resList.sort(new SortComparator(DetectionPair.class, sortPropertyName, sortRule, "createTime"));
        //分页
        AnyviewPageInfo<DetectionPair> pageInfo = PageUtil.toPage(resList, pageNumber, pageSize);
        return ResultDto.buildSuccessData(pageInfo);
    }

    /**
     * 清除两两检测结果
     * @param ids 两两检测结果表id
     * @return
     */
    @GetMapping("/clearPair")
    public ResultDto<?> clearPair(@RequestParam("Ids") Long[] ids){
        Long result = detectionService.clearPair(ids);
        return (result>0) ? ResultDto.buildSuccessMessage(OperateMessage.OPERATE_SUCCESS) : ResultDto.buildSimpleErrorMessage(OperateMessage.OPERATE_FALSE);
    }

    /**
     * 删除两两检测记录
     * @param ids 两两检测结果表id
     * @return
     */
    @GetMapping("/deletePair")
    public ResultDto<?> deletePair(@RequestParam("Ids") Long[] ids){
        Long result = detectionService.deletePair(ids);
        return (result>0) ? ResultDto.buildSuccessMessage(OperateMessage.OPERATE_SUCCESS) : ResultDto.buildSimpleErrorMessage(OperateMessage.OPERATE_FALSE);
    }

    /**
     * 发送两两检测报告邮件
     * @param token
     * @param ids 两两检测结果表id
     * @return
     */
    @GetMapping("/mailPair")
    public ResultDto<?> mailPair(@RequestHeader("token") String token,
                                 @RequestParam("Ids") Long[] ids){
        Long createId = JwtUtil.getCurrentUser(token).getId();
        Long roleId = JwtUtil.getCurrentUser(token).getRoleId();
        detectionService.mailPair(createId, roleId, ids);
        return ResultDto.buildSuccessData("发送完毕");
    }

    /**
     * 批量检测（上传检测）
     * @param token
     * @param multipartFiles 上传的文件
     * @return
     * @throws IOException
     * @throws ExecutionException
     * @throws InterruptedException
     */
    @PostMapping("/batchImport")
    public ResultDto<List<BatchDetectionResult>> batchDetectionImport(@RequestHeader("token") String token,
                                                                      @RequestParam("file") List<MultipartFile> multipartFiles) throws IOException, ExecutionException, InterruptedException {
        Date date = new Date();
        Long createId = JwtUtil.getCurrentUser(token).getId();
        Future<List<BatchDetectionResult>> batchAsyncResult = detectionService.batchDetectionImport(multipartFiles, createId, date);
        List<BatchDetectionResult> batchDetectionResults = batchAsyncResult.get();
        return ResultDto.buildSuccessData(batchDetectionResults);
    }

    /**
     * 批量检测（在线检测）
     * @param token
     * @param cIds 班级id
     * @param courseId 课程id
     * @param vId 作业表id
     * @return
     */
    @GetMapping("/batchOnline")
    public ResultDto<?> batchDetectionOnline(@RequestHeader("token") String token,
                                             @RequestParam("cIds") Long[] cIds,
                                             @RequestParam("courseId") Long courseId,
                                             @RequestParam("vId") Long vId) throws DocumentException {
        Date date = new Date();
        Long createId = JwtUtil.getCurrentUser(token).getId();
        detectionService.batchDetectionOnline(cIds, courseId, vId, createId, date);
        return ResultDto.buildSuccessData("检测已开始");
    }

    /**
     * 获取历史批量检测信息（上传检测）
     * @param token
     * @param pageNumber
     * @param pageSize
     * @param sortPropertyName
     * @param sortRule
     * @return
     */
    @GetMapping("/getBatchImport")
    public ResultDto<?> getImportBatch(@RequestHeader("token") String token,
                                 Integer pageNumber, Integer pageSize,
                                 String sortPropertyName, String sortRule){
        List<DetectionBatch> batchList = detectionService.getBatchImport(JwtUtil.getCurrentUser(token).getId());
        //排序
        batchList.sort(new SortComparator(DetectionBatch.class, sortPropertyName, sortRule, "createTime"));
        //分页
        AnyviewPageInfo<DetectionBatch> pageInfo = PageUtil.toPage(batchList, pageNumber, pageSize);
        return ResultDto.buildSuccessData(pageInfo);
    }

    /**
     * 获取历史批量检测结果（上传检测）
     * @param batchId 批量检测信息表id
     * @param pageNumber
     * @param pageSize
     * @param sortPropertyName
     * @param sortRule
     * @return
     */
    @GetMapping("/getBatchRecordImport")
    public ResultDto<?> getImportBatchRecord(@RequestParam("batchId") String batchId,
                                             String search,
                                             Integer pageNumber, Integer pageSize,
                                             String sortPropertyName, String sortRule){
        List<DetectionBatchRecord> batchRecordList = detectionService.getBatchRecordImport(batchId);
        List<DetectionBatchRecord> resList = batchRecordList;
        //筛选
        if (search != null && !"".equals(search)){
            resList = batchRecordList.stream().filter(e -> (e.getFileNameA().contains(search) || e.getFileNameB().contains(search))).collect(Collectors.toList());
        }
        //排序
        resList.sort(new SortComparator(DetectionBatchRecord.class, sortPropertyName, sortRule, "similarity"));
        //分页
        AnyviewPageInfo<DetectionBatchRecord> pageInfo = PageUtil.toPage(resList, pageNumber, pageSize);
        return ResultDto.buildSuccessData(pageInfo);
    }

    /**
     * 获取历史批量检测信息（在线检测）
     * @param token
     * @param pageNumber
     * @param pageSize
     * @param sortPropertyName
     * @param sortRule
     * @return
     */
    @GetMapping("/getBatchOnline")
    public ResultDto<?> getOnlineBatch(@RequestHeader("token") String token,
                                       Integer pageNumber, Integer pageSize,
                                       String sortPropertyName, String sortRule){
        List<DetectionBatchDto> batchDtoList = detectionService.getBatchOnline(JwtUtil.getCurrentUser(token).getId());
        //排序
        batchDtoList.sort(new SortComparator(DetectionBatchDto.class, sortPropertyName, sortRule, "createTime"));
        //分页
        AnyviewPageInfo<DetectionBatchDto> pageInfo = PageUtil.toPage(batchDtoList, pageNumber, pageSize);
        return ResultDto.buildSuccessData(pageInfo);
    }

    /**
     * 获取历史批量检测信息详情（在线检测）
     * @param batchCode 检测批号
     * @param pageNumber
     * @param pageSize
     * @return
     */
    @GetMapping("/getBatchDetail")
    public ResultDto<?> getBatchDetail(@RequestParam("batchCode") String batchCode,
                                       Integer pageNumber, Integer pageSize){
        List<DetectionBatchDetailDto> detailDtoList = detectionService.getBatchDetail(batchCode);
        //分页
        AnyviewPageInfo<DetectionBatchDetailDto> pageInfo = PageUtil.toPage(detailDtoList, pageNumber, pageSize);
        return ResultDto.buildSuccessData(pageInfo);
    }

    /**
     * 获取历史批量检测结果（在线检测）
     * @param batchId 批量检测信息表id
     * @param sId 学生id
     * @param pId 题目id
     * @param sortPropertyName
     * @param sortRule
     * @return
     */
    @GetMapping("/getBatchRecordOnline")
    public ResultDto<?> getBatchRecordOnline(@RequestParam("batchId") String batchId,
                                             @RequestParam("sId") Long sId,
                                             @RequestParam("pId") Long pId,
                                             Integer pageNumber, Integer pageSize,
                                             String sortPropertyName, String sortRule){
        List<DetectionBatchRecordDto> recordDtoList = detectionService.getBatchRecordOnline(batchId, sId, pId);
        //排序
        recordDtoList.sort(new SortComparator(DetectionBatchRecordDto.class, sortPropertyName, sortRule, "similarity"));
        //分页
        AnyviewPageInfo<DetectionBatchRecordDto> pageInfo = PageUtil.toPage(recordDtoList, pageNumber, pageSize);
        return ResultDto.buildSuccessData(pageInfo);
    }

    /**
     * 清除批量检测结果
     * @param batchCodes 批量检测批号
     * @return
     */
    @GetMapping("/clearBatch")
    public ResultDto<?> clearBatch(@RequestParam("batchCodes") String[] batchCodes) throws ExecutionException, InterruptedException {
        Future<Long[]> asyncResult = detectionService.clearBatch(batchCodes);
        Long[] result = asyncResult.get();
        return ((result[0]>0)&&(result[1]>0)) ? ResultDto.buildSuccessMessage(OperateMessage.OPERATE_SUCCESS) : ResultDto.buildSimpleErrorMessage(OperateMessage.OPERATE_FALSE);
    }

    /**
     * 删除批量检测记录
     * @param batchCodes 批量检测批号
     * @return
     */
    @GetMapping("/deleteBatch")
    public ResultDto<?> deleteBatch(@RequestParam("batchCodes") String[] batchCodes){
        Long result = detectionService.deleteBatch(batchCodes);
        return (result>0) ? ResultDto.buildSuccessMessage(OperateMessage.OPERATE_SUCCESS) : ResultDto.buildSimpleErrorMessage(OperateMessage.OPERATE_FALSE);
    }

    @GetMapping("/mailBatchImport")
    public ResultDto<?> mailBatchImport(@RequestHeader("token") String token,
                                        @RequestParam("batchIds") String[] batchIds){
        Long createId = JwtUtil.getCurrentUser(token).getId();
        Long roleId = JwtUtil.getCurrentUser(token).getRoleId();
        detectionService.mailBatchImport(createId, roleId, batchIds);
        return ResultDto.buildSuccessData("发送完毕");
    }

    @GetMapping("/mailBatchOnline")
    public ResultDto<?> mailBatchOnline(@RequestHeader("token") String token,
                                        @RequestParam("batchCodes") String[] batchCodes){
        Long createId = JwtUtil.getCurrentUser(token).getId();
        Long roleId = JwtUtil.getCurrentUser(token).getRoleId();
        detectionService.mailBatchOnline(createId, roleId, batchCodes);
        return ResultDto.buildSuccessData("发送完毕");
    }
}
