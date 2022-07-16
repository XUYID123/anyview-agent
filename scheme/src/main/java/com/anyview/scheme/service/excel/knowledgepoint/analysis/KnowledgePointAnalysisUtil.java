package com.anyview.scheme.service.excel.knowledgepoint.analysis;

import com.anyview.scheme.util.SheetAnalysisUtil;
import com.anyview.scheme.service.excel.analysis.AnalysisUtil;
import com.anyview.scheme.service.excel.knowledgepoint.receiver.KnowledgePointReceiver;

/**
 * 知识点分析工具
 * @author fzw
 * @date 2021-10-26 21:07
 */
public class KnowledgePointAnalysisUtil implements AnalysisUtil<KnowledgePointReceiver> {
    private SheetAnalysisUtil<String> numberAnalysisUtil;
    private SheetAnalysisUtil<String> nameAnalysisUtil;
    private SheetAnalysisUtil<String> sectionNumberAnalysisUtil;
    private SheetAnalysisUtil<Integer> requiredOfMasteryAnalysisUtil;
    private SheetAnalysisUtil<Integer> degreeOfDifficultyAnalysisUtil;

    public KnowledgePointAnalysisUtil() {
        String sheetName = "knowledge_point";
        Integer beginRow = 3;
        numberAnalysisUtil = new SheetAnalysisUtil<>(sheetName,"编号(id)", beginRow);
        nameAnalysisUtil = new SheetAnalysisUtil<>(sheetName, "名称(name)", beginRow);
        sectionNumberAnalysisUtil = new SheetAnalysisUtil<>(sheetName, "所属节（section）", beginRow);
        requiredOfMasteryAnalysisUtil = new SheetAnalysisUtil<>(sheetName, "要求掌握程度(Required_of_ mastery)", beginRow);
        degreeOfDifficultyAnalysisUtil = new SheetAnalysisUtil<>(sheetName, "难度(degree_of_difficulty)", beginRow);
    }

    /**
     * 进行分析操作
     * 分析规则为
     * number:不为空，且不重复
     * 其它校验属性不为空
     */
    @Override
    public void analysis(KnowledgePointReceiver knowledgePoint) {
        numberAnalysisUtil.simpleTestAndAdd(knowledgePoint.getNumber());
        nameAnalysisUtil.noNullAndAdd(knowledgePoint.getName());
        sectionNumberAnalysisUtil.noNullAndAdd(knowledgePoint.getSectionNumber());
        requiredOfMasteryAnalysisUtil.noNullAndAdd(knowledgePoint.getRequiredOfMastery());
        degreeOfDifficultyAnalysisUtil.noNullAndAdd(knowledgePoint.getDegreeOfDifficulty());
    }

    @Override
    public String getMessage() {
        return numberAnalysisUtil.getMessage()
                + nameAnalysisUtil.getMessage()
                + sectionNumberAnalysisUtil.getMessage()
                + requiredOfMasteryAnalysisUtil.getMessage()
                + degreeOfDifficultyAnalysisUtil.getMessage();
    }

    /**判断获取过的所有章节是否是合理的*/
    @Override
    public boolean isLegitimate () {
        return nameAnalysisUtil.isNoProblem() && numberAnalysisUtil.isNoProblem()
                && sectionNumberAnalysisUtil.isNoProblem() && requiredOfMasteryAnalysisUtil.isNoProblem()
                && degreeOfDifficultyAnalysisUtil.isNoProblem();
    }
}
