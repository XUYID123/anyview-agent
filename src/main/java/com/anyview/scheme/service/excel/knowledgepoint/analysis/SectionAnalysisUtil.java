package com.anyview.scheme.service.excel.knowledgepoint.analysis;

import com.anyview.scheme.service.excel.knowledgepoint.receiver.SectionReceiver;

/**
 * section分析
 * @author fzw
 * @date 2021-10-26 20:58
 */
public class SectionAnalysisUtil implements AnalysisUtil<SectionReceiver>{

    private AnalysisDataUtil<String> numberAnalysisUtil;
    private AnalysisDataUtil<String> nameAnalysisUtil;
    private AnalysisDataUtil<String> chapterNumberAnalysisUtil;
    private AnalysisDataUtil<Integer> requiredOfMasteryAnalysisUtil;
    private AnalysisDataUtil<Integer> degreeOfDifficultyAnalysisUtil;

    public SectionAnalysisUtil() {
        String sheetName = "section";
        Integer beginRow = 3;
        numberAnalysisUtil = new AnalysisDataUtil<>(sheetName,"编号(id)", beginRow);
        nameAnalysisUtil = new AnalysisDataUtil<>(sheetName, "名称(name)", beginRow);
        chapterNumberAnalysisUtil = new AnalysisDataUtil<>(sheetName, "所属章(chapter)", beginRow);
        requiredOfMasteryAnalysisUtil = new AnalysisDataUtil<>(sheetName, "要求掌握程度(Required_of_ mastery)", beginRow);
        degreeOfDifficultyAnalysisUtil = new AnalysisDataUtil<>(sheetName, "难度(degree_of_difficulty)", beginRow);
    }

    /**
     * 进行分析操作
     * 分析规则为
     * number:不为空，且不重复
     * 其它校验属性不为空
     */
    @Override
    public void analysis(SectionReceiver sectionReceiver) {
        numberAnalysisUtil.simpleTestAndAdd(sectionReceiver.getNumber());
        nameAnalysisUtil.noNullAndAdd(sectionReceiver.getName());
        chapterNumberAnalysisUtil.noNullAndAdd(sectionReceiver.getChapterNumber());
        requiredOfMasteryAnalysisUtil.noNullAndAdd(sectionReceiver.getRequiredOfMastery());
        degreeOfDifficultyAnalysisUtil.noNullAndAdd(sectionReceiver.getDegreeOfDifficulty());
    }

    @Override
    public String getMessage() {
        return numberAnalysisUtil.getMessage()
                + nameAnalysisUtil.getMessage()
                + chapterNumberAnalysisUtil.getMessage()
                + requiredOfMasteryAnalysisUtil.getMessage()
                + degreeOfDifficultyAnalysisUtil.getMessage();
    }

    /**判断获取过的所有章节是否是合理的*/
    @Override
    public boolean isLegitimate () {
        return nameAnalysisUtil.isNoProblem() && numberAnalysisUtil.isNoProblem()
                && chapterNumberAnalysisUtil.isNoProblem() && requiredOfMasteryAnalysisUtil.isNoProblem()
                && degreeOfDifficultyAnalysisUtil.isNoProblem();
    }
}
