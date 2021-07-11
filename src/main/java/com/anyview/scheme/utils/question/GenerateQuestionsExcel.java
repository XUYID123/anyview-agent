package com.anyview.scheme.utils.question;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.alibaba.excel.write.style.column.LongestMatchColumnWidthStyleStrategy;
import com.anyview.constants.EnumConstants;
import com.anyview.entity.Question;

import java.io.OutputStream;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author dada
 * @date 2021/6/11-19:58
 */
public class GenerateQuestionsExcel {

    private List<Question> questions;
    private OutputStream outputStream;

    private GenerateQuestionsExcel(OutputStream outputStream, List<Question> questions) {
        this.outputStream = outputStream;
        this.questions = questions;
    }

    public static void generate(OutputStream outputStream, List<Question> questions) {
        new GenerateQuestionsExcel(outputStream, questions).generate();
    }

    private void generate() {
        ExcelWriter excelWriter = null;
        excelWriter = EasyExcel.write(outputStream, ExcelQuestionReceiver.class).build();
        if (questions.size() == 0) {
            throw new RuntimeException("当前题库没有题目可导出");
        }

        try {

            Map<Integer, List<ExcelQuestionReceiver>> chapterToQuestions = questions.stream().map(new Function<Question, ExcelQuestionReceiver>() {
                @Override
                public ExcelQuestionReceiver apply(Question question) {
                    ExcelQuestionReceiver excelQuestionReceiver = new ExcelQuestionReceiver();
                    excelQuestionReceiver.setName(question.getName());
                    excelQuestionReceiver.setDifficulty(question.getDifficulty());
                    excelQuestionReceiver.setKnowledgePointNames(question.getNumberAndNameOfKnowledgePoints());
                    excelQuestionReceiver.setRemark(question.getRemark());
                    excelQuestionReceiver.setUpdatedBy(question.getUpdatedBy());
                    excelQuestionReceiver.setChapter(question.getChapter());
                    excelQuestionReceiver.setUpdatedDate(question.getUpdatedDate());
                    Integer type = question.getType();


                    for (EnumConstants.questionType value : EnumConstants.questionType.values()) {
                        if (value.getId() == type) {
                            excelQuestionReceiver.setType(value.getName());
                        }
                    }
                    if (excelQuestionReceiver.getType() == null) {
                        throw new RuntimeException("无法获取正确的题目类型");
                    }

                    return excelQuestionReceiver;
                }
            }).collect(Collectors.groupingBy(ExcelQuestionReceiver::getChapter));
            int sheetIndex = 0;
            int chapterIndex = 1;
            while (sheetIndex < chapterToQuestions.size()  && chapterToQuestions.size() != 0 ) {
                List<ExcelQuestionReceiver> questionsInAChapter = chapterToQuestions.get(chapterIndex);
                if (questionsInAChapter != null) {
                    WriteSheet writeSheet = EasyExcel.writerSheet(sheetIndex, "第" + chapterIndex + "章").build();
                    excelWriter.write(questionsInAChapter, writeSheet);
                    sheetIndex++;
                }
                chapterIndex++;
            }
        } finally {
            // 千万别忘记finish 会帮忙关闭流
            if (excelWriter != null) {
                excelWriter.finish();
            }
        }
    }



}
