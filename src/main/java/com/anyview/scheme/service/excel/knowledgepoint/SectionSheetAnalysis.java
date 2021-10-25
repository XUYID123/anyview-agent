package com.anyview.scheme.service.excel.knowledgepoint;

import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.anyview.dao.SectionDao;
import com.anyview.entity.Chapter;
import com.anyview.entity.Section;
import com.anyview.scheme.service.excel.knowledgepoint.receiver.SectionReceiver;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * 节sheet分析
 * @author dada fzw
 * @date 2021/7/18-7:36
 */
public class SectionSheetAnalysis extends AbstractExcelAnalysisForSheet<Section, SectionReceiver> {

    private SectionDao sectionDao;
    private RepeatAndNoValueErrorMessageUtil numberMessageUtil;
    private Map<String, Long> chapterNumberToId;
    private final Long systemCourseId;

    public SectionSheetAnalysis(SectionDao sectionDao, List<Chapter> newChapters, Long systemCourseId) {
        super("section", 2, SectionReceiver.class);
        this.systemCourseId = systemCourseId;
        this.sectionDao = sectionDao;
        numberMessageUtil = new RepeatAndNoValueErrorMessageUtil("section","number", 2);

        //把表上的chapter中的id与number对应起来
        chapterNumberToId = new HashMap<>(newChapters.size());
        for (Chapter chapter : newChapters) {
            chapterNumberToId.put(chapter.getNumber(),chapter.getId());
        }
    }

    @Override
    protected void doWhenInvoke(SectionReceiver sectionReceiver, AnalysisContext context) {
        //对新接收的section进行章id的赋值
        sectionReceiver.setId(null);
        sectionReceiver.setChapterId(chapterNumberToId.get(sectionReceiver.getChapterNumber()));
        //这个当前数据排数
        Integer rowIndex = context.readRowHolder().getRowIndex() + 1;

        //判断是否为空，且不为重复
        numberMessageUtil.noNull(sectionReceiver.getNumber().trim());
        numberMessageUtil.noRepeat(sectionReceiver.getNumber().trim());
        numberMessageUtil.add(sectionReceiver.getNumber().trim(), rowIndex);

        //判断所属章是否合理且在数据中
        if (sectionReceiver.getChapterId() == null) {
            String message = String.format("sheet[%s]第%d行节找不到对应的[所属章]，请检查",
                    sheetName,rowIndex);
            throw new ExcelAnalysisException(message);
        }

        //进行更新或插入
        Map<String, Object> map = Collections.singletonMap("number", sectionReceiver.getNumber());
        List<Section> sections = sectionDao.findByParams(map);
        if (!sections.isEmpty()) {
            Section oldSection = sections.get(0);
            if(oldSection.getChapterId().equals(sectionReceiver.getChapterId())) {
                sectionReceiver.setId(oldSection.getId());
                sectionDao.update(sectionReceiver);
                updateNum++;
            }
            else{
                throw new ExcelAnalysisException("第"+ rowIndex +"行节number" + oldSection.getNumber() + "与节["+ oldSection.getName()+ "]number重复");
            }
        } else {
            sectionDao.insert(sectionReceiver);
            saveNum++;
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
