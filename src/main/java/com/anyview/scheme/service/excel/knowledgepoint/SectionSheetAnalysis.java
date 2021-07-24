package com.anyview.scheme.service.excel.knowledgepoint;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.anyview.entity.Chapter;
import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.Section;
import com.anyview.scheme.exception.ImportantErrorException;
import com.anyview.scheme.service.ChapterService;
import com.anyview.scheme.service.SectionService;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.StringUtils;

import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * @author dada
 * @date 2021/7/18-7:36
 */
public class SectionSheetAnalysis extends ExcelAnalysisForASheetTemplate<Section, SectionSheetAnalysis.SectionReceiver> {
    private final Map<String, Integer> numberToRowIndex = new HashMap<>();
    private final SectionService sectionService;
    private Map<String, Long> chapterNumberToId;
    private final Long systemCourseId;
    private List<Chapter> newChapters;

    public SectionSheetAnalysis(SectionService sectionService, List<Chapter> newChapters, Long systemCourseId) {
        super("section", 2,SectionReceiver.class);
        this.sectionService = sectionService;
        this.systemCourseId = systemCourseId;
        this.newChapters = newChapters;

        chapterNumberToId = new HashMap<>(newChapters.size());
        for (Chapter chapter : newChapters) {
            chapterNumberToId.put(chapter.getNumber(),chapter.getId());
        }
    }

    @Override
    protected Section transform(SectionReceiver receiver) {
        Section section = new Section();

        section.setNumber(receiver.number);
        section.setName(receiver.name);
        section.setChapterId(chapterNumberToId.get(receiver.chapterNumber));
        section.setSummarize(receiver.summarize);
        section.setAnotherName(receiver.anotherName);
        section.setDegreeOfDifficulty(receiver.degreeOfDifficulty);
        section.setRemark(receiver.remark);
        section.setRequiredOfMastery(receiver.requiredOfMastery);

        return section;
    }

    @Override
    protected void doWhenInvoke(Section section, AnalysisContext context) {
        Integer rowIndex = context.readRowHolder().getRowIndex() + 1;

        if (StringUtils.isEmpty(section.getNumber().trim())) {
            String message = String.format("sheet[%s]第%d行的number为空，请检查",
                    sheetName,rowIndex);
            throw new ExcelAnalysisException(message);
        }

        if (section.getChapterId() == null) {
            String message = String.format("sheet[%s]第%d行节找不到对应的[所属章]，请检查",
                    sheetName,rowIndex);
            throw new ExcelAnalysisException(message);
        }

        if (numberToRowIndex.containsKey(section.getNumber())) {
            String message = String.format("sheet[%s]第%d行与第%d的number相同，请检查",
                    sheetName,rowIndex,numberToRowIndex.get(section.getNumber()));
            throw new ExcelAnalysisException(message);
        }
        numberToRowIndex.put(section.getNumber(), rowIndex);

        Map<String, Object> map = Collections.singletonMap("number", section.getNumber());
        Section sectionInDatabase = sectionService.find(map);
        if (sectionInDatabase != null) {
            if(sectionInDatabase.getChapterId().equals(section.getChapterId())) {
                section.setId(sectionInDatabase.getId());
                sectionService.update(section);
                updateNum++;
            }
            else{
                throw new ExcelAnalysisException("第"+ rowIndex +"行节number" + sectionInDatabase.getNumber() + "与节["+ sectionInDatabase.getName()+ "]number重复");
            }
        } else {
            sectionService.insert(section);
            saveNum++;
        }

    }

    @Override
    public List<Section> listLastHad() {
        //检查章是否减少
        List<Section> oldSections = sectionService.findBySystemCourseId(systemCourseId);
        Set<String> newDataNumber = data.stream().map(new Function<Section, String>() {
            @Override
            public String apply(Section section) {
                return section.getNumber();
            }
        }).collect(Collectors.toSet());

        oldSections.removeIf(new Predicate<Section>() {
            @Override
            public boolean test(Section section) {
                return newDataNumber.contains(section.getNumber());
            }
        });
        return oldSections;
    }

    @Data
    @NoArgsConstructor
    public static class SectionReceiver {
        /** 节的编号 */
        @ExcelProperty(index = 0)
        private String number;

        /** 节的名字 */
        @ExcelProperty(index = 1)
        private String name;

        /** 所属章的id */
        @ExcelProperty(index = 3)
        private String chapterNumber;

        /** 概述 */
        @ExcelProperty(index = 4)
        private String summarize;

        /** 别名 */
        @ExcelProperty(index = 5)
        private String anotherName;

        /** 要求掌握程度 */
        @ExcelProperty(index = 6)
        private Integer requiredOfMastery;

        /** 难度 */
        @ExcelProperty(index = 7)
        private Integer degreeOfDifficulty;

        /** 备注 */
        @ExcelProperty(index = 8)
        private String remark;
    }
}
