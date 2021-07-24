package com.anyview.scheme.service.excel.knowledgepoint;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.anyview.entity.AnyviewEntity;
import com.anyview.entity.Chapter;
import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.Section;
import com.anyview.scheme.exception.ImportantErrorException;
import com.anyview.scheme.service.KnowledgePointService;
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
 * @date 2021/7/18-8:16
 */
public class KnowledgePointSheetAnalysis extends ExcelAnalysisForASheetTemplate<KnowledgePoint, KnowledgePointSheetAnalysis.KnowledgePointReceiver> {
    private final Map<String, Integer> numberToRowIndex = new HashMap<>();
    private final KnowledgePointService knowledgePointService;
    private Map<String, Long> sectionNumberToId;
    private final Long systemCourseId;
    private List<Section> sections;

    public KnowledgePointSheetAnalysis(KnowledgePointService knowledgePointService, List<Section> sections, Long systemCourseId) {
        super("knowledge_point", 2,KnowledgePointReceiver.class);
        this.knowledgePointService = knowledgePointService;
        this.systemCourseId = systemCourseId;
        this.sections = sections;

        sectionNumberToId = new HashMap<>();
        for (Section section : sections) {
            sectionNumberToId.put(section.getNumber(),section.getId());
        }
    }


    @Override
    protected KnowledgePoint transform(KnowledgePointReceiver receiver) {
        KnowledgePoint knowledgePoint = new KnowledgePoint();

        knowledgePoint.setNumber(receiver.number);
        knowledgePoint.setName(receiver.name);
        knowledgePoint.setDefinition(receiver.definition);
        knowledgePoint.setAnotherName(receiver.anotherName);
        knowledgePoint.setRequiredOfMastery(receiver.requiredOfMastery);
        knowledgePoint.setDegreeOfDifficulty(receiver.degreeOfDifficulty);
        knowledgePoint.setRemark(receiver.remark);
        knowledgePoint.setSectionId(sectionNumberToId.get(receiver.sectionNumber));

        return knowledgePoint;
    }

    @Override
    protected void doWhenInvoke(KnowledgePoint knowledgePoint, AnalysisContext context) {
        Integer rowIndex = context.readRowHolder().getRowIndex() + 1;

        if (StringUtils.isEmpty(knowledgePoint.getNumber().trim())) {
            String message = String.format("sheet[%s]第%d行的number为空，请检查",
                    sheetName,rowIndex);
            throw new ExcelAnalysisException(message);
        }

        if (knowledgePoint.getSectionId() == null) {
            String message = String.format("sheet[%s]第%d行知识点找不到所属节对应的[所属节]，请检查",
                    sheetName,rowIndex);
            throw new ExcelAnalysisException(message);
        }

        if (numberToRowIndex.containsKey(knowledgePoint.getNumber())) {
            String message = String.format("sheet[%s]第%d行与第%d的number相同，请检查",
                    sheetName,rowIndex,numberToRowIndex.get(knowledgePoint.getNumber()));
            throw new ExcelAnalysisException(message);
        }
        numberToRowIndex.put(knowledgePoint.getNumber(), rowIndex);

        Map<String, Object> map = Collections.singletonMap("number", knowledgePoint.getNumber());
        KnowledgePoint knowledgePointInDatabase = knowledgePointService.find(map);
        if (knowledgePointInDatabase != null) {
            if(knowledgePointInDatabase.getSectionId().equals(knowledgePoint.getSectionId())) {
                knowledgePoint.setId(knowledgePointInDatabase.getId());
                knowledgePointService.update(knowledgePoint);
                updateNum++;
            }
            else{
                throw new ExcelAnalysisException("第"+ rowIndex +"行知识点number与知识点["+ knowledgePointInDatabase.getName()+ "]number重复");
            }
        } else {
            knowledgePointService.insert(knowledgePoint);
            saveNum++;
        }
    }

    @Override
    public List<KnowledgePoint> listLastHad() {
        List<KnowledgePoint> oldKnowledgePoints = knowledgePointService.findList("systemCourseId",systemCourseId);
        Set<String> newDataNumber = data.stream().map(new Function<KnowledgePoint, String>() {
            @Override
            public String apply(KnowledgePoint knowledgePoint) {
                return knowledgePoint.getNumber();
            }
        }).collect(Collectors.toSet());

        oldKnowledgePoints.removeIf(new Predicate<KnowledgePoint>() {
            @Override
            public boolean test(KnowledgePoint knowledgePoint) {
                return newDataNumber.contains(knowledgePoint.getNumber());
            }
        });

        return oldKnowledgePoints;
    }

    @Data
    @NoArgsConstructor
    public static class KnowledgePointReceiver implements AnyviewEntity {
        /** 知识点编号 */
        @ExcelProperty(index = 0)
        private String number;

        /** 知识点名称 */
        @ExcelProperty(index = 1)
        private String name;

        /** 知识点所属节id */
        @ExcelProperty(index = 4)
        private String sectionNumber;

        /** 知识点定义 */
        @ExcelProperty(index = 5)
        private String definition;

        /** 知识点别名 */
        @ExcelProperty(index = 6)
        private String anotherName;

        /** 知识点要求掌握程度 */
        @ExcelProperty(index = 7)
        private Integer requiredOfMastery;

        /** 知识点难度等级 */
        @ExcelProperty(index = 8)
        private Integer degreeOfDifficulty;

        /** 知识点备注 */
        @ExcelProperty(index = 10)
        private String remark;
    }
}
