package com.anyview.scheme.service.excel.knowledgepoint;

import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.anyview.dao.ChapterDao;
import com.anyview.dao.SectionDao;
import com.anyview.entity.Chapter;
import com.anyview.entity.Section;
import com.anyview.scheme.service.excel.analysis.AbstractExcelAnalysisForSheet;
import com.anyview.scheme.service.excel.knowledgepoint.analysis.SectionAnalysisUtil;
import com.anyview.scheme.service.excel.knowledgepoint.receiver.SectionReceiver;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 节sheet分析
 * @author dada fzw
 * @date 2021/7/18-7:36
 */
public class SectionSheetAnalysis extends AbstractExcelAnalysisForSheet<Section, SectionReceiver> {

    private ChapterDao chapterDao;
    private SectionDao sectionDao;
    private Map<String, Long> chapterNumberToId;
    private final Long systemCourseId;
    private SectionAnalysisUtil sectionAnalysisUtil;
    /** sectionid是否含有 */
    private StringBuilder chapterNumberMessage = new StringBuilder();
    /** number重复信息 */
    private StringBuilder numberRepeatMessage = new StringBuilder();


    public SectionSheetAnalysis(ChapterDao chapterDao, SectionDao sectionDao,List<Chapter> newChapters, Long systemCourseId) {
        super("section", 2, SectionReceiver.class);
        this.systemCourseId = systemCourseId;

        this.chapterDao = chapterDao;
        this.sectionDao = sectionDao;
        //把表上的chapter中的id与number对应起来
        chapterNumberToId = new HashMap<>(newChapters.size());
        for (Chapter chapter : newChapters) {
            chapterNumberToId.put(chapter.getNumber(),chapter.getId());
        }
        sectionAnalysisUtil = new SectionAnalysisUtil();

    }


    @Override
    protected void doWhenInvoke(SectionReceiver sectionReceiver, AnalysisContext context) {
        //对新接收的section进行章id的赋值
        sectionReceiver.setId(null);
        sectionReceiver.setChapterId(chapterNumberToId.get(sectionReceiver.getChapterNumber()));
        //处理number中的空格
        if (sectionReceiver.getNumber() != null) {
            sectionReceiver.setNumber(sectionReceiver.getNumber().trim());
        }
        //这个当前数据排数
        Integer rowIndex = context.readRowHolder().getRowIndex() + 1;
        //判断数据是否合法
        sectionAnalysisUtil.analysis(sectionReceiver);
        //判断所属章是否合理
        if (!"".equals(sectionReceiver.getChapterNumber()) && sectionReceiver.getChapterNumber() != null && sectionReceiver.getChapterId() == null) {
            String message = String.format("sheet[%s]第%d行节找不到对应的[所属章]\n",
                    sheetName,rowIndex);
            chapterNumberMessage.append(message);
        }
        //检验number是否与数据库重复
        isRepeatWithDatabase(sectionReceiver, rowIndex);
        data.add(sectionReceiver);
    }

    @Override
    protected void doAfterAllAnalysed(AnalysisContext context){
        //判断数据是否合法
        if (!sectionAnalysisUtil.isLegitimate() || !"".contentEquals(numberRepeatMessage) || !"".contentEquals(chapterNumberMessage)) {
            throw new ExcelAnalysisException(sectionAnalysisUtil.getMessage()
                    + numberRepeatMessage
                    + chapterNumberMessage);
        }
        for (Section sectionReceiver : data) {
            //进行更新或插入
            Map<String, Object> map = Collections.singletonMap("number", sectionReceiver.getNumber());
            List<Section> sections = sectionDao.findByParams(map);
            if (!sections.isEmpty()) {
                Section oldSection = sections.get(0);
                //判断是章
                sectionReceiver.setId(oldSection.getId());
                sectionDao.update(sectionReceiver);
                updateNum++;
            } else {
                sectionDao.insert(sectionReceiver);
                saveNum++;
            }
        }
    }

    /**
     *  检验是否有number与数据库重复的请况
     */
    private void isRepeatWithDatabase(SectionReceiver sectionReceiver, Integer rowIndex) {
        if (sectionReceiver.getNumber() != null) {
            Map<String, Object> map = Collections.singletonMap("number", sectionReceiver.getNumber());
            List<Section> sections = sectionDao.findByParams(map);
            if (!sections.isEmpty()) {
                //获取oldSection对应的systemCourseId
                Section oldSection = sections.get(0);
                Chapter chapter = chapterDao.findByParams(Collections.singletonMap("id", oldSection.getChapterId())).get(0);
                Long oldSystemCourseId = chapter.getSystemCourseId();
                //判断number是否和其他的systemCourse中的number重复
                if (!oldSystemCourseId.equals(systemCourseId)) {
                    String message = String.format("sheet[%s]第%d行节number与数据库中节[%s]number重复\n",
                            sheetName, rowIndex, oldSection.getName());
                    numberRepeatMessage.append(message);
                }
            }
        }
    }
    /**
     * 获取数据中有，而excel中没有的section
     */
    @Override
    public List<Section> listLastHad() {
        //检查章是否减少
        List<Section> oldSections = sectionDao.findBySystemCourseId(systemCourseId);
        //获取数据excel中新增加section数据的number
        Set<String> newDataNumber = data.stream().map(Section::getNumber).collect(Collectors.toSet());
        //获取数据中有，而excel中没有的section
        oldSections.removeIf(section -> newDataNumber.contains(section.getNumber()));
        return oldSections;
    }

}
