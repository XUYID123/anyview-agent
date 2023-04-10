package com.anyview.scheme.service.excel.labquestion;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.anyview.constants.QuestionEnum;
import com.anyview.entity.LabQuestion;
import com.anyview.scheme.service.excel.codequestion.ExcelQuestionReceiver;

import java.io.OutputStream;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class GenerateLabQuestionsExcel {

    private List<LabQuestion> labQuestions;
    private OutputStream outputStream;

    private GenerateLabQuestionsExcel(OutputStream outputStream, List<LabQuestion> labQuestions) {
        this.outputStream = outputStream;
        this.labQuestions = labQuestions;
    }

    public static void generate(OutputStream outputStream, List<LabQuestion> labQuestions) {
        new GenerateLabQuestionsExcel(outputStream, labQuestions).generate();
    }

    private void generate() {
        ExcelWriter excelWriter = null;
        excelWriter = EasyExcel.write(outputStream, ExcelQuestionReceiver.class).build();

        try {

            Map<Integer, List<ExcelQuestionReceiver>> chapterToLabQuestions = labQuestions.stream().map(new Function<LabQuestion, ExcelQuestionReceiver>() {
                @Override
                public ExcelQuestionReceiver apply(LabQuestion labQuestion) {
                    ExcelQuestionReceiver excelQuestionReceiver = new ExcelQuestionReceiver();
                    excelQuestionReceiver.setName(labQuestion.getName());
                    excelQuestionReceiver.setDifficulty(labQuestion.getDifficulty());
                    excelQuestionReceiver.setKnowledgePointNames(labQuestion.getNumberAndNameOfKnowledgePoints());
                    excelQuestionReceiver.setRemark(labQuestion.getRemark());
                    excelQuestionReceiver.setUpdatedBy(labQuestion.getUpdatedBy());
                    excelQuestionReceiver.setChapter(labQuestion.getChapter());
                    excelQuestionReceiver.setUpdatedDate(labQuestion.getUpdatedDate());
                    Integer type = labQuestion.getType();


                    for (QuestionEnum.labQuestionKindEnum value : QuestionEnum.labQuestionKindEnum.values()) {
                        if (value.getId().equals(type)) {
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
            while (sheetIndex < chapterToLabQuestions.size()  && chapterToLabQuestions.size() != 0 ) {
                List<ExcelQuestionReceiver> labQuestionsInAChapter = chapterToLabQuestions.get(chapterIndex);
                if (labQuestionsInAChapter != null) {
                    WriteSheet writeSheet = EasyExcel.writerSheet(sheetIndex, "第" + chapterIndex + "章").build();
                    excelWriter.write(labQuestionsInAChapter, writeSheet);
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
