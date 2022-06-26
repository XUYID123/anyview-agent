package com.anyview.scheme.service.analyse;

import com.anyview.dto.UserInfo;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.scheme.util.SchemeFileUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import static com.anyview.scheme.provider.BeanProvider.*;

/**
 * @author dada
 * @date 2022/3/3-13:57
 */
@Data
@AllArgsConstructor
@Slf4j
public class AnalyseTask implements Runnable {
    /** 压缩包文件 */
    private File file;

    /** 用户信息 */
    private UserInfo userInfo;

    /** 压缩包名称 */
    private String originName;

    /** 关联学校 */
    private List<Long> schoolIdList;

    /** 传入的题库 */
    private QuestionBank questionBank;

    /** 解析方式 */
    private AnalyseType analyseType;

    public AnalyseTask(MultipartFile multipartFile, UserInfo userInfo, List<Long> schoolIdList,
                       QuestionBank questionBank, AnalyseType analyseType) {
        this.userInfo = userInfo;
        this.schoolIdList = schoolIdList;
        this.analyseType = analyseType;
        this.questionBank = questionBank;
        try {
            transformMultipartFileToFile(multipartFile);
        } catch (IOException e) {
            throw new RuntimeException("暂存文件失败,创建任务失败");
        }
    }

    private void transformMultipartFileToFile(MultipartFile multipartFile) throws IOException {
        originName = questionBank.getName() + "[" + multipartFile.getOriginalFilename() + "]";
        String originalFile = multipartFile.getOriginalFilename();
        //获取无.zip的文件名称
        String[] filename = Objects.requireNonNull(originalFile).split("\\.");
        file= File.createTempFile("temp", SchemeFileUtil.getFileName(filename[1]));
        multipartFile.transferTo(file);
    }

    public enum AnalyseType {

        /**插入题库*/
        INSERT_BANK(0),
        /**更新题库*/
        UPDATE_BANK(1);

        private Integer type;
        AnalyseType(Integer type) {
            this.type = type;
        }

    }


    @Override
    public void run() {
        try {
            SchemeApplicationHelper.setCurrentUserInfo(userInfo);
            invoke();
        } finally {
            //删除文件前 必须关闭文件
            FileUtils.deleteQuietly(file);
        }
    }

    public void invoke() {
        Date startTime = new Date();
        long taskId = startTime.getTime();

        log.info("用户id[{}]-任务id[{}]的题库解析任务开始执行,开始时间:[{}]",userInfo.getId(), taskId, startTime);
        AnalyseResult analyseResult = new AnalyseResult();
        analyseResult.setTaskId(taskId);
        analyseResult.setAnalyseTypeId(analyseType.type);
        analyseResult.setAnalyseName(originName);

        //任务启动 设置结果缓存
        analyseResultService.setResult(analyseResult, userInfo.getId());
        String message = null;
        try {
            if(analyseType.equals(AnalyseType.INSERT_BANK )) {
                message = questionBankService.insertQuestionBank(file, questionBank, userInfo, schoolIdList);
            } else if(analyseType.equals(AnalyseType.UPDATE_BANK)) {
                message = questionBankService.updateQuestionBank(file, questionBank, userInfo, schoolIdList);
            }

            analyseResult.setSucceed(true);
        } catch (Exception e) {
            log.warn("Exception Found:",e);
            message = e.getMessage();

            analyseResult.setSucceed(false);
        }

        long second = (System.currentTimeMillis() - startTime.getTime()) / 1000;
        analyseResult.setFinished(true);
        analyseResult.setUseSeconds(second);
        analyseResult.setMessage(message);
        log.info("用户id[{}]-任务id[{}]的题库解析任务执行完毕，总时长:{}s,执行结果:{}", userInfo.getId(), taskId, second, message);

        //任务结束 再次设置缓存
        analyseResultService.setResult(analyseResult, userInfo.getId());
    }
}


