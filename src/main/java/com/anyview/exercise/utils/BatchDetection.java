package com.anyview.exercise.utils;

import com.anyview.constants.DetectionEnum;
import com.anyview.entity.*;
import com.anyview.utils.similarCalculations.AnyviewC;
import com.anyview.utils.similarCalculations.Calculater;
import com.anyview.utils.similarCalculations.FileUtil;
import com.anyview.utils.similarCalculations.Reporter;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * for代码检测
 * @Author hwy
 * @Date 2021/4/8
 */

@Slf4j
public class BatchDetection implements CallBack {

    private Integer gst_k=10;
    public List<BatchDetectionResult> batchDetectionResults;
    private File[] files;
    private Long createId;
    private Date date;
    BaseDetectionInfo baseInfo;

    public BatchDetection(File[] files, String serverPath, Long createId, Date date){
        this.files = files;
        this.createId = createId;
        this.date = date;
        baseInfo = new BaseDetectionInfo(new File(".\\"), new File(serverPath));
    }

    public List<BatchDetectionResult> Detection() {
        ArrayList children = new ArrayList();
        FileUtil.getFolder(this.files, children, DetectionEnum.LanguageEnum.C);
        //children包含了各个文件路径的集合
        log.info("children.size = "+children.size());
        if (children.size() <= 1) {
            return null;
        } else {
            log.info("开始检测");

            baseInfo.initFileTexts();
            log.info("正在读取文件......");
            for (int i = 0; i < children.size(); i++) {
                log.info(children.get(i).toString());
                FileText ft = new FileText(new File(children.get(i).toString()));
                //每个文档的内容
                baseInfo.addFileText(ft);
            }
            List<FileGrammar> fileGrammars = new ArrayList<>();
            log.info("文件读取完成，正在调用AnyviewC编译器进行文法编译......");
            AnyviewC anyc = new AnyviewC();
            for (FileText fileText : baseInfo.getFileTexts()) {
                FileGrammar fileGrammar = anyc.ac(fileText.getTextContent());
                fileGrammar.setFileTexts(fileText);
                fileGrammars.add(fileGrammar);
            }
            log.info("文法编译完成，正在计算代码相似度......");
            List<BatchDetectionResult> batchDetectionResults =new ArrayList<>();
            String subPath = "DetectionResult" +"/"+ createId +"/"+ new SimpleDateFormat("yyyyMMddhhmmss").format(date);
            Calculater calculater = new Calculater(fileGrammars, gst_k, subPath, batchDetectionResults, BatchDetection.this);
            Thread calculate = new Thread(calculater);
            log.info("启动相似度计算进程calculate");
            calculate.start();

            //暂时设置本线程休眠，等待批量检测完毕，否则batchDetectionResults可能返回空
            while (calculate.isAlive()){
                System.out.print("s");
            }
            return batchDetectionResults;
        }
    }

    @Override
    public void endCalculater(List<BatchDetectionResult> batchDetectionResults, List<DetectionResult> drs) {
        this.batchDetectionResults=batchDetectionResults;
        log.info("代码相似度计算完成，正在生成检测报告......\n");
        String folderCode = batchDetectionResults.get(0).getFolderCode();
        String createTime = new SimpleDateFormat("yyyyMMddhhmmss").format(date);
        Reporter reporter = new Reporter(drs, baseInfo.getOutputPath(), BatchDetection.this, folderCode, createId, createTime);
        Thread report = new Thread(reporter);
        report.start();
    }

    @Override
    public void endReport() {

    }
}
