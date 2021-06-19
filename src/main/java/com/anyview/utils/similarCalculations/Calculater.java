package com.anyview.utils.similarCalculations;


import com.anyview.entity.*;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 相似度计算者，CPU密集型
 */
public class Calculater implements Runnable{
	
	/** 递增变量，区分一道题的多个检测报告 */
	private static Integer id=0;

	/** 唯一标识，区分各道题的检测报告 */
    private String folderCode = UUID.randomUUID().toString().replace("-", "").toLowerCase();
	
    /**
     * 存储检测结果
     */
    private List<DetectionResult> drs = null;
    private List<FileGrammar> fileGrammars = null;
    private Integer gst_k = 0;
    private String subPath;
    private List<BatchDetectionResult> batchDetectionResults = null;
    private GSTGeneral gstGeneral = GSTGeneral.getGstGeneral();
    private RowSelected rs = RowSelected.getRowSelected();
    private CallBack callBack;

    private static String REQUEST_PATH = "/detection-file/";

    /**
     * 禁用默认构造器
     */
    private Calculater() {

    }

    public Calculater(List<FileGrammar> fileGrammars, Integer gst_k, String subPath,
                      List<BatchDetectionResult> batchDetectionResults, CallBack callBack) {
        this.fileGrammars = fileGrammars;
        this.gst_k = gst_k;
        this.subPath = subPath;
        this.batchDetectionResults = batchDetectionResults;
        this.callBack = callBack;
    }

    @Override
    public void run() {
        DetectionResult dr;
        drs = new ArrayList<>();
        DecimalFormat df = new DecimalFormat("0.00");
        //计算根据文法计算两篇文档的相似度
        for (int i = 0; i < fileGrammars.size(); i++) {
            for (int j = i + 1; j < fileGrammars.size(); j++) {
                //文法失败情况下使用GST算法
                if (fileGrammars.get(i).isFlag() == false
                    || fileGrammars.get(j).isFlag() == false) {
                    dr = gstGeneral.gstCompere(fileGrammars.get(i).getFileTexts(),
                            fileGrammars.get(j).getFileTexts(), gst_k);
                } else {
                    dr = rs.rowSelected(fileGrammars.get(i).getFileTexts(),
                            fileGrammars.get(j).getFileTexts(), fileGrammars.get(i),
                            fileGrammars.get(j), 0.75);
                }
                //构建值对象
                BatchDetectionResult bdr = new BatchDetectionResult();
                bdr.setId(id);
                bdr.setFolderCode(folderCode);
                bdr.setAvg(Double.parseDouble(df.format(dr.getAvg())));
                bdr.setCluster(Double.parseDouble(df.format(dr.getCluster())));
                bdr.setSimilarity(Double.parseDouble(df.format(dr.getSimilarity() * 100)));
                bdr.setCount(dr.getCount());
                bdr.setFileAname(dr.getBatchFileTextA().getFile().getName());
                bdr.setFileBname(dr.getBatchFileTextB().getFile().getName());
                bdr.setOutputLocal(REQUEST_PATH + subPath +"/"+ folderCode + "/detection"+id+"/index.html");
                batchDetectionResults.add(bdr);
                drs.add(dr);
                id++;
            }
        }
        //批量报告结果设置完成后重新置为0
        id=0;
        callBack.endCalculater(batchDetectionResults, drs);
    }

    public List<BatchDetectionResult> getBatchDetectionResults() {
        return batchDetectionResults;
    }

    public List<DetectionResult> getDrs() {
        return drs;
    }
}

