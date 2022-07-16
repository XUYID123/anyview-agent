package com.anyview.scheme.service.excel.knowledgepoint;

import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.anyview.dao.ChapterDao;
import com.anyview.dao.KnowledgePointDao;
import com.anyview.dao.SectionDao;
import com.anyview.entity.Chapter;
import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.Section;
import com.anyview.scheme.service.excel.analysis.AbstractExcelAnalysisForSheet;
import com.anyview.scheme.service.excel.knowledgepoint.analysis.KnowledgePointAnalysisUtil;
import com.anyview.scheme.service.excel.knowledgepoint.receiver.KnowledgePointReceiver;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 知识点sheet分析
 * @author dada fzw
 * @date 2021/7/18-8:16
 */
public class KnowledgePointSheetAnalysis extends AbstractExcelAnalysisForSheet<KnowledgePoint, KnowledgePointReceiver> {

    private ChapterDao chapterDao;
    private SectionDao sectionDao;
    private KnowledgePointDao knowledgePointDao;
    private Map<String, Long> sectionNumberToId;
    private final Long systemCourseId;
    /** 知识点分析工具 */
    private KnowledgePointAnalysisUtil knowledgePointAnalysisUtil;
    /** number与数据库重复的报错信息*/
    private StringBuilder numberRepeatMessage = new StringBuilder();
    /** sectionNumber无法找到的信息*/
    private StringBuilder sectionNumberMessage = new StringBuilder();


    public KnowledgePointSheetAnalysis(ChapterDao chapterDao,
                                       SectionDao sectionDao,
                                       KnowledgePointDao knowledgePointDao,
                                       List<Section> sections,
                                       Long systemCourseId) {
        super("knowledge_point", 2, KnowledgePointReceiver.class);
        this.systemCourseId = systemCourseId;
        this.chapterDao = chapterDao;
        this.sectionDao = sectionDao;
        this.knowledgePointDao = knowledgePointDao;
        sectionNumberToId = new HashMap<>();
        for (Section section : sections) {
            sectionNumberToId.put(section.getNumber(),section.getId());
        }
        knowledgePointAnalysisUtil = new KnowledgePointAnalysisUtil();
    }

    @Override
    protected void doWhenInvoke(KnowledgePointReceiver knowledgePointReceiver, AnalysisContext context) {
        knowledgePointReceiver.setId(null);
        knowledgePointReceiver.setSectionId(sectionNumberToId.get(knowledgePointReceiver.getSectionNumber()));
        //处理number中的空格
        if (knowledgePointReceiver.getNumber() != null){
            knowledgePointReceiver.setNumber(knowledgePointReceiver.getNumber().trim());
        }

        Integer rowIndex = context.readRowHolder().getRowIndex() + 1;

        //分析知识点的数据是否合法
        knowledgePointAnalysisUtil.analysis(knowledgePointReceiver);

        //判断所属节是否合理且在数据中
        if (!"".equals(knowledgePointReceiver.getSectionNumber()) && knowledgePointReceiver.getSectionNumber() != null &&knowledgePointReceiver.getSectionId() == null) {
            String message = String.format("sheet[%s]第%d行知识点找不到所属节对应的[所属节]\n",
                    sheetName,rowIndex);
            sectionNumberMessage.append(message);
        }
        //判断是number和数据库中的重复
        isRepeatWithDatabase(knowledgePointReceiver, rowIndex);
        data.add(knowledgePointReceiver);
    }

    @Override
    protected void doAfterAllAnalysed(AnalysisContext context) {
        //判断数据是否合法
        if (!knowledgePointAnalysisUtil.isLegitimate() || !"".contentEquals(numberRepeatMessage) || !"".contentEquals(sectionNumberMessage)) {
            throw new ExcelAnalysisException(knowledgePointAnalysisUtil.getMessage() + numberRepeatMessage + sectionNumberMessage);
        }
        for (KnowledgePoint knowledgePoint : data) {
            //进行更新或插入
            Map<String, Object> map = Collections.singletonMap("number", knowledgePoint.getNumber());
            List<KnowledgePoint> knowledgePoints = knowledgePointDao.findByParams(map);
            if (!knowledgePoints.isEmpty()) {
                KnowledgePoint oldKnowledgePoint = knowledgePoints.get(0);
                //判断是章
                knowledgePoint.setId(oldKnowledgePoint.getId());
                knowledgePointDao.update(knowledgePoint);
                updateNum++;

            } else {
                knowledgePointDao.insert(knowledgePoint);
                saveNum++;
            }
        }
    }

    /**判断知识点number是否与数据库中的重复*/
    private void isRepeatWithDatabase(KnowledgePointReceiver knowledgePointReceiver, Integer rowIndex) {
        if (knowledgePointReceiver.getNumber() != null) {
            Map<String, Object> map = Collections.singletonMap("number", knowledgePointReceiver.getNumber());
            List<KnowledgePoint> knowledgePoints = knowledgePointDao.findByPage(map);
            if (!knowledgePoints.isEmpty()) {
                //获取的oldKnowledgePoints对应的systemCourseId
                KnowledgePoint oldKnowledgePoint = knowledgePoints.get(0);
                Section section = sectionDao.findByParams(Collections.singletonMap("id", oldKnowledgePoint.getSectionId())).get(0);
                Chapter chapter = chapterDao.findByParams(Collections.singletonMap("id", section.getChapterId())).get(0);
                Long oldSystemCourseId = chapter.getSystemCourseId();
                if(!oldSystemCourseId.equals(systemCourseId)) {
                    String message = String.format("sheet[%s]第%d行知识点number与数据库中知识点[%s]number重复\n",
                            sheetName, rowIndex, oldKnowledgePoint.getName());
                    numberRepeatMessage.append(message);
                }
            }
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
