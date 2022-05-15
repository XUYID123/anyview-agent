package com.anyview.scheme.service.excel.knowledgepoint.analysis;
import com.anyview.scheme.util.SheetAnalysisUtil;
import com.anyview.scheme.service.excel.analysis.AnalysisUtil;
import com.anyview.scheme.service.excel.knowledgepoint.receiver.KnowledgePointRelationReceiver;

/**
 * 知识点关系的判断
 * @author fzw
 * @date 2021-11-23 16:19
 */
public class KnowledgePointRelationAnalysisUtil implements AnalysisUtil<KnowledgePointRelationReceiver> {
    private SheetAnalysisUtil<String> numberAnalysisUtil;
    private SheetAnalysisUtil<String> beforeLearnUtil;

    public KnowledgePointRelationAnalysisUtil() {
        String sheetName = "kp_relation";
        Integer beginRow = 3;
        numberAnalysisUtil = new SheetAnalysisUtil<>(sheetName,"编号(id)", beginRow);
        beforeLearnUtil = new SheetAnalysisUtil<>(sheetName, "", beginRow);
    }


    /**
     * 分析规则为
     * 每个number编号都要使用`,`分隔且都是9位数字
     * @param relationReceiver :
     */
    @Override
    public void analysis(KnowledgePointRelationReceiver relationReceiver) {
        numberAnalysisUtil.simpleTestAndAdd(relationReceiver.getNumber());
        beforeLearnUtil.analysisFormat(relationReceiver.getBeforeLearnNumbers(),"^(\\d{9}、)*\\d{9}$");
    }

    @Override
    public String getMessage() {
        return numberAnalysisUtil.getMessage() + beforeLearnUtil.getMessage();
    }

    @Override
    public boolean isLegitimate () {
        return numberAnalysisUtil.isNoProblem() && beforeLearnUtil.isNoProblem();
    }

}
