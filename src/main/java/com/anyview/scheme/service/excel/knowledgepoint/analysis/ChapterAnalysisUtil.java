package com.anyview.scheme.service.excel.knowledgepoint.analysis;

import com.anyview.scheme.service.excel.knowledgepoint.receiver.ChapterReceiver;

/**
 * chapter中的sheet分析工具
 * @author nbzw
 * @date 2021-10-26 20:01
 */

public class ChapterAnalysisUtil {

    private RepeatAndNoValueErrorMessageUtil<String> numberAnalysisUtil;
    private RepeatAndNoValueErrorMessageUtil<String> nameAnalysisUtil;
    private RepeatAndNoValueErrorMessageUtil<Integer> requiredOfMasteryAnalysisUtil;
    private RepeatAndNoValueErrorMessageUtil<Integer> degreeOfDifficultyAnalysisUtil;

    public ChapterAnalysisUtil() {
        String sheetName = "chapter";
        Integer beginRow = 3;
        numberAnalysisUtil = new RepeatAndNoValueErrorMessageUtil<>(sheetName,"编号(id)", beginRow);
        nameAnalysisUtil = new RepeatAndNoValueErrorMessageUtil<>(sheetName, "名称(name)", beginRow);
        requiredOfMasteryAnalysisUtil = new RepeatAndNoValueErrorMessageUtil<>(sheetName, "要求掌握程度(Required_of_ mastery)", beginRow);
        degreeOfDifficultyAnalysisUtil = new RepeatAndNoValueErrorMessageUtil<>(sheetName, "难度(degree_of_difficulty)", beginRow);
    }

    public void analysis(ChapterReceiver chapterReceiver) {
        numberAnalysisUtil.simpleTestAndAdd(chapterReceiver.getNumber());
        nameAnalysisUtil.noNullAndAdd(chapterReceiver.getName());
        requiredOfMasteryAnalysisUtil.noNullAndAdd(chapterReceiver.getRequiredOfMastery());
        degreeOfDifficultyAnalysisUtil.noNullAndAdd(chapterReceiver.getDegreeOfDifficulty());
    }

    public String getMessage() {
        return numberAnalysisUtil.getMessage()
                + nameAnalysisUtil.getMessage()
                + requiredOfMasteryAnalysisUtil.getMessage()
                + degreeOfDifficultyAnalysisUtil.getMessage();
    }

    public boolean isLegitimate () {
        return nameAnalysisUtil.isNoProblem() && numberAnalysisUtil.isNoProblem()
                && requiredOfMasteryAnalysisUtil.isNoProblem() && degreeOfDifficultyAnalysisUtil.isNoProblem();
    }
}
