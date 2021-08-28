package com.anyview.utils.similarCalculations;

import com.anyview.entity.CallBack;
import com.anyview.entity.DetectionResult;

import java.io.File;
import java.util.List;

/**
 * 报告生成者（多线程，消费计算结果，I/O密集型）
 */
public class Reporter implements Runnable {

    /**
     * 存储检测结果
     */
    private List<DetectionResult> drs = null;
    private HtmlReport htmlReport = HtmlReport.getHtmlReport();
    private File baseDir = null;
    private CallBack callBack;

    /**
     * 禁用默认构造器
     */
    private Reporter() {

    }

    public Reporter(List<DetectionResult> drs, File baseDir, CallBack callBack, String folderCode, Long createId, String createTime) {
        String path = baseDir.toString() + "/DetectionResult" +"/"+ createId +"/"+ createTime +"/"+ folderCode;
        File output = new File(path);
        output.mkdirs();

        this.drs = drs;
        this.baseDir = baseDir;
        this.callBack = callBack;
        this.baseDir = output;
    }

    @Override
    public void run() {
        try {
            for (int i = 0; i < drs.size(); i++) {
                DetectionResult dr = drs.get(i);
                htmlReport.generateReport(baseDir, dr, i);
            }
            callBack.endReport();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}

