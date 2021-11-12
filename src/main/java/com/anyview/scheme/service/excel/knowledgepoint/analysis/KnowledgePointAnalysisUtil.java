package com.anyview.scheme.service.excel.knowledgepoint.analysis;

import com.anyview.entity.KnowledgePoint;
import com.anyview.scheme.service.excel.knowledgepoint.receiver.KnowledgePointReceiver;

/**
 * 知识点分析工具
 * @author nbzw
 * @date 2021-10-26 21:07
 */
public class KnowledgePointAnalysisUtil {
    private RepeatAndNoValueErrorMessageUtil<String> numberAnalysisUtil;
    private RepeatAndNoValueErrorMessageUtil<String> nameAnalysisUtil;
    private RepeatAndNoValueErrorMessageUtil<String> sectionNumberAnalysisUtil;
    private RepeatAndNoValueErrorMessageUtil<Integer> requiredOfMasteryAnalysisUtil;
    private RepeatAndNoValueErrorMessageUtil<Integer> degreeOfDifficultyAnalysisUtil;

    public KnowledgePointAnalysisUtil() {
        String sheetName = "knowledge_point";
        Integer beginRow = 3;
        numberAnalysisUtil = new RepeatAndNoValueErrorMessageUtil<>(sheetName,"编号(id)", beginRow);
        nameAnalysisUtil = new RepeatAndNoValueErrorMessageUtil<>(sheetName, "名称(name)", beginRow);
        sectionNumberAnalysisUtil = new RepeatAndNoValueErrorMessageUtil<>(sheetName, "所属节（section）", beginRow);
        requiredOfMasteryAnalysisUtil = new RepeatAndNoValueErrorMessageUtil<>(sheetName, "要求掌握程度(Required_of_ mastery)", beginRow);
        degreeOfDifficultyAnalysisUtil = new RepeatAndNoValueErrorMessageUtil<>(sheetName, "难度(degree_of_difficulty)", beginRow);
    }

    public void analysis(KnowledgePointReceiver knowledgePoint) {
        numberAnalysisUtil.simpleTestAndAdd(knowledgePoint.getNumber());
        nameAnalysisUtil.noNullAndAdd(knowledgePoint.getName());
        sectionNumberAnalysisUtil.noNullAndAdd(knowledgePoint.getSectionNumber());
        requiredOfMasteryAnalysisUtil.noNullAndAdd(knowledgePoint.getRequiredOfMastery());
        degreeOfDifficultyAnalysisUtil.noNullAndAdd(knowledgePoint.getDegreeOfDifficulty());
    }

    public String getMessage() {
        return numberAnalysisUtil.getMessage()
                + nameAnalysisUtil.getMessage()
                + sectionNumberAnalysisUtil.getMessage()
                + requiredOfMasteryAnalysisUtil.getMessage()
                + degreeOfDifficultyAnalysisUtil.getMessage();
    }

    public boolean isLegitimate () {
        return nameAnalysisUtil.isNoProblem() && numberAnalysisUtil.isNoProblem()
                && sectionNumberAnalysisUtil.isNoProblem() && requiredOfMasteryAnalysisUtil.isNoProblem()
                && degreeOfDifficultyAnalysisUtil.isNoProblem();
    }
}
