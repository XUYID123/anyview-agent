package com.anyview.scheme.service.excel.knowledgepoint.analysis;

import com.anyview.scheme.util.SheetAnalysisUtil;
import com.anyview.scheme.service.excel.analysis.AnalysisUtil;
import com.anyview.scheme.service.excel.knowledgepoint.receiver.ChapterReceiver;

/**
 * chapter中的sheet分析工具
 * @author fzw
 * @date 2021-10-26 20:01
 */

public class ChapterAnalysisUtil implements AnalysisUtil<ChapterReceiver> {

    private SheetAnalysisUtil<String> numberAnalysisUtil;
    private SheetAnalysisUtil<String> nameAnalysisUtil;
    private SheetAnalysisUtil<Integer> requiredOfMasteryAnalysisUtil;
    private SheetAnalysisUtil<Integer> degreeOfDifficultyAnalysisUtil;

    public ChapterAnalysisUtil() {
        String sheetName = "chapter";
        Integer beginRow = 3;
        numberAnalysisUtil = new SheetAnalysisUtil<>(sheetName,"编号(id)", beginRow);
        nameAnalysisUtil = new SheetAnalysisUtil<>(sheetName, "名称(name)", beginRow);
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
    public void analysis(ChapterReceiver chapterReceiver) {
        numberAnalysisUtil.simpleTestAndAdd(chapterReceiver.getNumber());
        nameAnalysisUtil.noNullAndAdd(chapterReceiver.getName());
        requiredOfMasteryAnalysisUtil.noNullAndAdd(chapterReceiver.getRequiredOfMastery());
        degreeOfDifficultyAnalysisUtil.noNullAndAdd(chapterReceiver.getDegreeOfDifficulty());
    }

    /** 获取所有分析章节时出现的问题信息*/
    @Override
    public String getMessage() {
        return numberAnalysisUtil.getMessage()
                + nameAnalysisUtil.getMessage()
                + requiredOfMasteryAnalysisUtil.getMessage()
                + degreeOfDifficultyAnalysisUtil.getMessage();
    }

    /**判断获取过的所有章节是否是合理的*/
    @Override
    public boolean isLegitimate () {
        return nameAnalysisUtil.isNoProblem() && numberAnalysisUtil.isNoProblem()
                && requiredOfMasteryAnalysisUtil.isNoProblem() && degreeOfDifficultyAnalysisUtil.isNoProblem();
    }
}
