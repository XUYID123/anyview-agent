package com.anyview.scheme.service.excel.knowledgepoint;

import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.anyview.dao.KnowledgePointDao;
import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.Section;
import com.anyview.scheme.service.excel.knowledgepoint.receiver.KnowledgePointReceiver;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * 知识点sheet分析
 * @author dada fzw
 * @date 2021/7/18-8:16
 */
public class KnowledgePointSheetAnalysis extends AbstractExcelAnalysisForSheet<KnowledgePoint, KnowledgePointReceiver> {

    private KnowledgePointDao knowledgePointDao;
    private RepeatAndNoValueErrorMessageUtil numberMessageUtil;
    private Map<String, Long> sectionNumberToId;
    private final Long systemCourseId;

    public KnowledgePointSheetAnalysis(KnowledgePointDao knowledgePointDao, List<Section> sections, Long systemCourseId) {
        super("knowledge_point", 2, KnowledgePointReceiver.class);
        this.systemCourseId = systemCourseId;
        this.knowledgePointDao = knowledgePointDao;
        numberMessageUtil = new RepeatAndNoValueErrorMessageUtil("knowledge_point", "number", 2);
        sectionNumberToId = new HashMap<>();
        for (Section section : sections) {
            sectionNumberToId.put(section.getNumber(),section.getId());
        }
    }

    @Override
    protected void doWhenInvoke(KnowledgePointReceiver knowledgePointReceiver, AnalysisContext context) {
        knowledgePointReceiver.setId(null);
        knowledgePointReceiver.setSectionId(sectionNumberToId.get(knowledgePointReceiver.getSectionNumber()));

        Integer rowIndex = context.readRowHolder().getRowIndex() + 1;

        //判断number属性是否为空，且不重复
        numberMessageUtil.noNull(knowledgePointReceiver.getNumber().trim());
        numberMessageUtil.noRepeat(knowledgePointReceiver.getNumber().trim());
        numberMessageUtil.add(knowledgePointReceiver.getNumber().trim(), rowIndex);

        //判断所属节是否合理且在数据中
        if (knowledgePointReceiver.getSectionId() == null) {
            String message = String.format("sheet[%s]第%d行知识点找不到所属节对应的[所属节]，请检查",
                    sheetName,rowIndex);
            throw new ExcelAnalysisException(message);
        }

        //进行更新或插入
        Map<String, Object> map = Collections.singletonMap("number", knowledgePointReceiver.getNumber());
        List<KnowledgePoint> knowledgePoints = knowledgePointDao.findByPage(map);
        if (!knowledgePoints.isEmpty()) {
            KnowledgePoint oldKnowledgePoint = knowledgePoints.get(0);
            if(oldKnowledgePoint.getSectionId().equals(knowledgePointReceiver.getSectionId())) {
                knowledgePointReceiver.setId(oldKnowledgePoint.getId());
                knowledgePointDao.update(knowledgePointReceiver);
                updateNum++;
            }
            else{
                throw new ExcelAnalysisException("第"+ rowIndex +"行知识点number与知识点["+ oldKnowledgePoint.getName()+ "]number重复");
            }
        } else {
            knowledgePointDao.insert(knowledgePointReceiver);
            saveNum++;
        }
    }

    /**
     * 获取所有数据库中含有而excel中不含有的知识点，也就是获取要删除的知识点
     */
    @Override
    public List<KnowledgePoint> listLastHad() {
        Map<String, Object> map = Collections.singletonMap("systemCourseId", systemCourseId);
        List<KnowledgePoint> oldKnowledgePoints = knowledgePointDao.findByParams(map);
        //获取excel中的knowledge的number数据
        Set<String> newDataNumber = super.data.stream().map(KnowledgePoint::getNumber).collect(Collectors.toSet());
        //获取所有数据库中含有而excel中不含有的知识点，也就是获取要删除的知识点
        oldKnowledgePoints.removeIf(knowledgePoint -> newDataNumber.contains(knowledgePoint.getNumber()));

        return oldKnowledgePoints;
    }


}
