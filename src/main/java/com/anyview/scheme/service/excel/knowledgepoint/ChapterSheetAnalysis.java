package com.anyview.scheme.service.excel.knowledgepoint;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.alibaba.excel.exception.ExcelDataConvertException;
import com.anyview.entity.Chapter;
import com.anyview.scheme.exception.ImportantErrorException;
import com.anyview.scheme.service.ChapterService;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.StringUtils;

import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * @author dada
 * @date 2021/7/15-21:13
 */
public class ChapterSheetAnalysis extends ExcelAnalysisForASheetTemplate<Chapter, ChapterSheetAnalysis.ChapterReceiver> {
    private final Map<String,Integer> numberToRowIndex = new HashMap<>();
    private ChapterService chapterService;
    private Long systemCourseId;

    public ChapterSheetAnalysis(ChapterService chapterService, Long systemCourseId) {
        super("chapter", 2,ChapterReceiver.class);
        this.chapterService = chapterService;
        this.systemCourseId = systemCourseId;
    }


    @Override
    public Chapter transform(ChapterReceiver receiver) {
        Chapter chapter = new Chapter();

        chapter.setNumber(receiver.number);
        chapter.setName(receiver.name);
        chapter.setSummarize(receiver.summarize);
        chapter.setAnotherName(receiver.anotherName);
        chapter.setRequiredOfMastery(receiver.requiredOfMastery);
        chapter.setRemark(receiver.remark);
        chapter.setCourseId(systemCourseId);
        chapter.setDegreeOfDifficulty(receiver.degreeOfDifficulty);

        return chapter;
    }

    @Override
    protected void doWhenInvoke(Chapter chapter, AnalysisContext context) {
        Integer rowIndex = context.readRowHolder().getRowIndex() + 1;

        if (StringUtils.isEmpty(chapter.getNumber().trim())) {
            String message = String.format("sheet[%s]第%d行的number为空，请检查",
                    sheetName,rowIndex);
            throw new ExcelAnalysisException(message);
        }


        if (numberToRowIndex.containsKey(chapter.getNumber())) {
            String message = String.format("sheet[%s]第%d行与第%d的number相同，请检查",
                    sheetName,rowIndex,numberToRowIndex.get(chapter.getNumber()));
            throw new ExcelAnalysisException(message);
        }
        numberToRowIndex.put(chapter.getNumber(), rowIndex);

        Map<String, Object> map = Collections.singletonMap("number", chapter.getNumber());
        Chapter chapterInDatabase = chapterService.find(map);
        if (chapterInDatabase != null) {
            if(chapterInDatabase.getCourseId().equals(chapter.getCourseId())) {
                chapter.setId(chapterInDatabase.getId());
                chapterService.update(chapter);
                updateNum++;
            } else{
                throw new ExcelAnalysisException("第"+ rowIndex +"行章number与章["+ chapterInDatabase.getName()+ "]number重复");
            }
        } else {
            chapterService.insert(chapter);
            saveNum++;
        }
    }

    @Override
    public List<Chapter> listLastHad() {
        //检查章是否减少
        List<Chapter> oldChapters = chapterService.findList("courseId",systemCourseId);
        Set<String> newDataNumber = data.stream().map(new Function<Chapter, String>() {
            @Override
            public String apply(Chapter chapter) {
                return chapter.getNumber();
            }
        }).collect(Collectors.toSet());

        oldChapters.removeIf(new Predicate<Chapter>() {
            @Override
            public boolean test(Chapter chapter) {
                return newDataNumber.contains(chapter.getNumber());
            }
        });
        return oldChapters;
    }

    @Data
    @NoArgsConstructor
    public static class ChapterReceiver {
        /** 章的编号 */
        @ExcelProperty(index = 0)
        private String number;

        /** 章的名称 */
        @ExcelProperty(index = 1)
        private String name;

        /** 章的概述 */
        @ExcelProperty(index = 3)
        private String summarize;

        /** 章的别名 */
        @ExcelProperty(index = 4)
        private String anotherName;

        /** 要求掌握程度 */
        @ExcelProperty(index = 5)
        private Integer requiredOfMastery;

        /** 难度 */
        @ExcelProperty(index = 6)
        private Integer degreeOfDifficulty;

        /** 备注 */
        @ExcelProperty(index = 7)
        private String remark;
    }
}
