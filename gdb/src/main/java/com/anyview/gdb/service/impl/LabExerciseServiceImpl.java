package com.anyview.gdb.service.impl;

import com.alibaba.fastjson.JSON;
import com.anyview.dao.CodeContentDao;
import com.anyview.dao.LabExerciseDao;
import com.anyview.dao.LabQuestionDao;
import com.anyview.dto.ResultDto;
import com.anyview.entity.CodeContent;
import com.anyview.entity.LabExercise;
import com.anyview.gdb.enums.constants.MqConstants;
import com.anyview.gdb.service.LabExerciseService;
import com.anyview.gdb.utils.XMLUtil;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.annotations.Param;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

import static com.anyview.gdb.constant.DebugConstants.COMMA;

/**
 * @author ojj
 */
@Service
@Slf4j
public class LabExerciseServiceImpl implements LabExerciseService {

    @Resource
    LabQuestionDao labQuestionDao;

    @Resource
    LabExerciseDao labExerciseDao;

    @Resource
    CodeContentDao codeContentDao;

    @Resource
    RabbitTemplate rabbitTemplate;

    @Override
    public ResultDto<List<CodeContent>> getCode(Long labExerciseId) {
        return ResultDto.buildSuccessData(codeContentDao.queryAllCodeContentByLabExerciseId(labExerciseId));
    }

    @Override
    // todo 实现
    public ResultDto<?> saveRunResult(Data data,LabExercise labExercise) {
        return null;
    }

    @Override
    public void detectCode(LabExercise labExercise){
        HashMap<String,Integer> map = new HashMap<>(4);
        map.put("eid",labExercise.getId().intValue());
        rabbitTemplate.convertAndSend(MqConstants.DIRECT_EXCHANGE,MqConstants.CODEBASE_ROUTING,map);
        log.info("发送的消息为：{}", map);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public ResultDto<?> saveCode(Long labExerciseId, List<CodingFileInfo> codeInfo) {
        List<CodeContent> codeContentList = codeContentDao.queryAllCodeContentByLabExerciseId(labExerciseId);

        for (CodingFileInfo info : codeInfo) {
            // 修改代码的逻辑
            // 寻找数据库中与info.path相同的数据
            Optional<CodeContent> codeContentOptional = codeContentList.stream().filter(codeContent -> codeContent.getPath().equals(info.getPath())).findAny();
            if(codeContentOptional.isPresent()){
                CodeContent content = codeContentOptional.get();
                // 匹配到数据库中有相同的文件名数据 从codeContentList删除，之后要从数据库中删除codeContentList多出来的数据
                codeContentList.remove(content);
                // 断点或者代码信息不相同才更新
                try {
                    if(JSON.toJSONString(info.getBreakPoints().split(COMMA)).equals(content.getBreakPoint()) && new XMLUtil().stringToXML_String(info.getCodeContent()).equals(content.getEContent())){
                        continue;
                    }
                } catch (TransformerConfigurationException e) {
                    e.printStackTrace();
                    // 回滚
                    TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                    return ResultDto.buildSimpleErrorMessage("保存代码失败");
                }
                // 格式转换 info 2 content
                ResultDto<?> result = codingFileInfo2CodeContent(labExerciseId, info, content);
                // 判断转换结果
                if(result.isErrorResult()){
                    return  result;
                }
                // 更新
                if(codeContentDao.update(content) <= 0){
                    // 更新失败
                    // 回滚
                    TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                    return ResultDto.buildSimpleErrorMessage("保存代码失败");
                }
            }
            // 插入逻辑
            else {
                CodeContent codeContent = new CodeContent();
                // 格式转换 info 2 content
                ResultDto<?> result = codingFileInfo2CodeContent(labExerciseId, info, codeContent);
                // 判断转换结果
                if(result.isErrorResult()){
                    return  result;
                }
                if(codeContentDao.insert(codeContent) <= 0) {
                    // 回滚
                    TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                    return ResultDto.buildSimpleErrorMessage("保存代码失败");
                }
            }
        }
        // 删除逻辑
        for (CodeContent codeContent : codeContentList) {
            codeContentDao.delete(codeContent.getCodeContentId());
        }
        return ResultDto.buildSuccessResult();
    }

    @Override
    public ResultDto<?> deleteExerciseAllCodeContent(Long labExerciseId) {
            if(codeContentDao.deleteAllLabExerciseCode(labExerciseId) < 0){
                return ResultDto.buildSimpleErrorMessage("删除代码信息失败 labExerciseId: " + labExerciseId);
            }
            return ResultDto.buildSuccessResult();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LabExercise getExercise(Long labExerciseId) {
        LabExercise labExercise = labExerciseDao.getExerciseByEid(labExerciseId);
        labExercise.setCodeContentList(codeContentDao.queryAllCodeContentByLabExerciseId(labExerciseId));
        return labExercise;
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public LabExercise getDetailLabExercise(Long labExerciseId) {
        List<CodeContent> codeContentList = codeContentDao.queryAllCodeContentByLabExerciseId(labExerciseId);
        LabExercise labExercise = labExerciseDao.getExerciseByEid(labExerciseId);
        labExercise.setCodeContentList(codeContentList);
        return labExercise;
    }

    @Override
    public ResultDto<?> updateDetailLabExercise(LabExercise labExercise) {
        return null;
    }

    @Override
    public ResultDto<Void> saveWatchPoint(LabExercise labExercise) {
        labExerciseDao.saveWatchPoints(labExercise);
        return ResultDto.buildSuccessResult();
    }

    @Override
    public int getQuestionLanguageByExerciseId(@Param("exerciseId") long labExerciseId) {
        return labQuestionDao.findLanguageByExerciseId(labExerciseId);
    }

    private ResultDto<?> codingFileInfo2CodeContent(Long labExerciseId, CodingFileInfo info, CodeContent content){
        content.setLabExerciseId(labExerciseId);
        try {
            content.setEContent(new XMLUtil().stringToXML_String(info.getCodeContent()));
        } catch (TransformerConfigurationException e) {
            e.printStackTrace();
            // 回滚
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return ResultDto.buildSimpleErrorMessage("保存代码失败");
        }
        Optional.ofNullable(info.getBreakPoints())
                .ifPresent(
                        breakPoints -> content.setBreakPoint(JSON.toJSONString(breakPoints.split(COMMA)))
                );
        content.setPath(info.getPath());
        return ResultDto.buildSuccessResult();
    }
}
