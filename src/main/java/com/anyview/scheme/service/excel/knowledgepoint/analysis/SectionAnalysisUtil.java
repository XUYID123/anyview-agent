package com.anyview.scheme.service.excel.knowledgepoint.analysis;

import com.anyview.scheme.service.excel.knowledgepoint.receiver.SectionReceiver;

/**
 * section分析
 * @author nbzw
 * @date 2021-10-26 20:58
 */
public class SectionAnalysisUtil {

    private RepeatAndNoValueErrorMessageUtil<String> numberAnalysisUtil;
    private RepeatAndNoValueErrorMessageUtil<String> nameAnalysisUtil;
    private RepeatAndNoValueErrorMessageUtil<String> chapterNumberAnalysisUtil;
    private RepeatAndNoValueErrorMessageUtil<Integer> requiredOfMasteryAnalysisUtil;
    private RepeatAndNoValueErrorMessageUtil<Integer> degreeOfDifficultyAnalysisUtil;

    public SectionAnalysisUtil() {
        String sheetName = "section";
        Integer beginRow = 3;
        numberAnalysisUtil = new RepeatAndNoValueErrorMessageUtil<>(sheetName,"编号(id)", beginRow);
        nameAnalysisUtil = new RepeatAndNoValueErrorMessageUtil<>(sheetName, "名称(name)", beginRow);
        chapterNumberAnalysisUtil = new RepeatAndNoValueErrorMessageUtil<>(sheetName, "所属章(chapter)", beginRow);
        requiredOfMasteryAnalysisUtil = new RepeatAndNoValueErrorMessageUtil<>(sheetName, "要求掌握程度(Required_of_ mastery)", beginRow);
        degreeOfDifficultyAnalysisUtil = new RepeatAndNoValueErrorMessageUtil<>(sheetName, "难度(degree_of_difficulty)", beginRow);
    }

    public void analysis(SectionReceiver sectionReceiver) {
        numberAnalysisUtil.simpleTestAndAdd(sectionReceiver.getNumber());
        nameAnalysisUtil.noNullAndAdd(sectionReceiver.getName());
        chapterNumberAnalysisUtil.noNullAndAdd(sectionReceiver.getChapterNumber());
        requiredOfMasteryAnalysisUtil.noNullAndAdd(sectionReceiver.getRequiredOfMastery());
        degreeOfDifficultyAnalysisUtil.noNullAndAdd(sectionReceiver.getDegreeOfDifficulty());
    }

    public String getMessage() {
        return numberAnalysisUtil.getMessage()
                + nameAnalysisUtil.getMessage()
                + chapterNumberAnalysisUtil.getMessage()
                + requiredOfMasteryAnalysisUtil.getMessage()
                + degreeOfDifficultyAnalysisUtil.getMessage();
    }

    public boolean isLegitimate () {
        return nameAnalysisUtil.isNoProblem() && numberAnalysisUtil.isNoProblem()
                && chapterNumberAnalysisUtil.isNoProblem() && requiredOfMasteryAnalysisUtil.isNoProblem()
                && degreeOfDifficultyAnalysisUtil.isNoProblem();
    }
}
