package com.anyview.scheme.service.excel.practicequestion;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.anyview.constants.QuestionEnum;
import com.anyview.entity.LabQuestion;
import com.anyview.entity.PracticeQuestion;
import com.anyview.scheme.service.excel.codequestion.ExcelQuestionReceiver;
import com.anyview.scheme.service.excel.labquestion.ExcelLabQuestionReceiver;
import com.anyview.scheme.service.excel.labquestion.GenerateLabQuestionsExcel;

import javax.servlet.ServletOutputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class GeneratePracticeQuestionsExcel {

    private List<PracticeQuestion> practiceQuestions;
    private OutputStream outputStream;

    private GeneratePracticeQuestionsExcel(OutputStream outputStream, List<PracticeQuestion> practiceQuestions) {
        this.outputStream = outputStream;
        this.practiceQuestions = practiceQuestions;
    }

    public static void generate(OutputStream outputStream, List<PracticeQuestion> practiceQuestions) {
        new GeneratePracticeQuestionsExcel(outputStream, practiceQuestions).generate();
    }

    private void generate() {
        ExcelWriter excelWriter = null;
        excelWriter = EasyExcel.write(outputStream, ExcelQuestionReceiver.class).build();

        try {

            Map<Integer, List<ExcelQuestionReceiver>> chapterToQuestions = practiceQuestions.stream().map(new Function<PracticeQuestion, ExcelQuestionReceiver>() {
                @Override
                public ExcelQuestionReceiver apply(PracticeQuestion practiceQuestion) {
                    ExcelQuestionReceiver ExcelQuestionReceiver = new ExcelQuestionReceiver();
                    ExcelQuestionReceiver.setName(practiceQuestion.getName());
                    ExcelQuestionReceiver.setDifficulty(practiceQuestion.getDifficulty());
                    ExcelQuestionReceiver.setKnowledgePointNames(practiceQuestion.getNumberAndNameOfKnowledgePoints());
                    ExcelQuestionReceiver.setRemark(practiceQuestion.getRemark());
                    ExcelQuestionReceiver.setUpdatedBy(practiceQuestion.getUpdatedBy());
                    ExcelQuestionReceiver.setChapter(practiceQuestion.getChapter());
                    ExcelQuestionReceiver.setUpdatedDate(practiceQuestion.getUpdatedDate());
                    Integer type = practiceQuestion.getType();

                    for (QuestionEnum.practiceQuestionTypeEnum value : QuestionEnum.practiceQuestionTypeEnum.values()) {
                        if (value.getValue() == type) {
                            ExcelQuestionReceiver.setType(value.getText());
                        }
                    }
                    if (ExcelQuestionReceiver.getType() == null) {
                        throw new RuntimeException("无法获取正确的题目类型");
                    }

                    return ExcelQuestionReceiver;
                }
            }).collect(Collectors.groupingBy(ExcelQuestionReceiver::getChapter));
            int sheetIndex = 0;
            int chapterIndex = 1;
            while (sheetIndex < chapterToQuestions.size()  && chapterToQuestions.size() != 0 ) {
                List<ExcelQuestionReceiver> practiceQuestionsInAChapter = chapterToQuestions.get(chapterIndex);
                if (practiceQuestionsInAChapter != null) {
                    WriteSheet writeSheet = EasyExcel.writerSheet(sheetIndex, "第" + chapterIndex + "章").build();
                    excelWriter.write(practiceQuestionsInAChapter, writeSheet);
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
