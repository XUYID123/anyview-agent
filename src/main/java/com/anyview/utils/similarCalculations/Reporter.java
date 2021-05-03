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

    private String uuid;

    /**
     * 禁用默认构造器
     */
    private Reporter() {

    }

    public Reporter(List<DetectionResult> drs, File baseDir, CallBack callBack, String uuid) {
        this.uuid = uuid;
        this.drs = drs;
        this.baseDir = baseDir;
        File output = new File(baseDir.toString() + "/DetectionResult/"+uuid);
        System.out.println("已经进入"+output);
        if (output.exists()) {
            FileUtil.deleteDir(output);
        }
        //注意，mkdirs才能建立二级或以上文件夹
        output.mkdirs();
        System.out.println("创建文件夹"+output.mkdir());
        this.baseDir = output;
        this.callBack = callBack;
        //htmlReport.generateBootStrap(output);

        //每天凌晨5点删除生成的检测报告（重构版需要保留检测历史记录，不清除）
//        SchedulTask.unusedFiles.add(output);
    }

    @Override
    public void run() {
        try {
            for (int i = 0; i < drs.size(); i++) {
                DetectionResult dr = drs.get(i);
                htmlReport.generateReport(baseDir, dr, i + 1);
                dr = null;
            }
            callBack.endReport();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}

