package com.anyview.scheme.service.excel.coursedesign;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.anyview.constants.QuestionEnum;
import com.anyview.entity.CourseDesignQuestion;
import com.anyview.scheme.service.excel.codequestion.ExcelQuestionReceiver;


import java.io.OutputStream;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author cjm
 * @date 2023-11-06 09:58
 */
public class GenerateCourseDesignQuestionsExcel {
    
    private List<CourseDesignQuestion> courseDesignQuestions;
    private OutputStream outputStream;

    private GenerateCourseDesignQuestionsExcel(OutputStream outputStream, List<CourseDesignQuestion> courseDesignQuestions) {
        this.outputStream = outputStream;
        this.courseDesignQuestions = courseDesignQuestions;
    }

    public static void generate(OutputStream outputStream, List<CourseDesignQuestion> courseDesignQuestions) {
        new GenerateCourseDesignQuestionsExcel(outputStream, courseDesignQuestions).generate();
    }

    private void generate() {
        ExcelWriter excelWriter = null;
        excelWriter = EasyExcel.write(outputStream, ExcelCourseDesignReceiver.class).build();

        try {

            Map<Integer, List<ExcelQuestionReceiver>> chapterToCourseDesignQuestions = courseDesignQuestions.stream().map(new Function<CourseDesignQuestion, ExcelQuestionReceiver>() {
                @Override
                public ExcelQuestionReceiver apply(CourseDesignQuestion courseDesignQuestion) {
                    ExcelQuestionReceiver excelQuestionReceiver = new ExcelQuestionReceiver();
                    excelQuestionReceiver.setName(courseDesignQuestion.getName());
                    excelQuestionReceiver.setDifficulty(courseDesignQuestion.getDifficulty());
                    excelQuestionReceiver.setKnowledgePointNames(courseDesignQuestion.getNumberAndNameOfKnowledgePoints());
                    excelQuestionReceiver.setRemark(courseDesignQuestion.getRemark());
                    excelQuestionReceiver.setUpdatedBy(courseDesignQuestion.getUpdatedBy());
                    excelQuestionReceiver.setChapter(courseDesignQuestion.getChapter());
                    excelQuestionReceiver.setUpdatedDate(courseDesignQuestion.getUpdatedDate());
                    Integer type = courseDesignQuestion.getType();


                    for (QuestionEnum.labQuestionKindEnum value : QuestionEnum.labQuestionKindEnum.values()) {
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
            while (sheetIndex < chapterToCourseDesignQuestions.size()  && chapterToCourseDesignQuestions.size() != 0 ) {
                List<ExcelQuestionReceiver> CourseDesignQuestionsInAChapter = chapterToCourseDesignQuestions.get(chapterIndex);
                if (CourseDesignQuestionsInAChapter != null) {
                    WriteSheet writeSheet = EasyExcel.writerSheet(sheetIndex, "第" + chapterIndex + "章").build();
                    excelWriter.write(CourseDesignQuestionsInAChapter, writeSheet);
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
