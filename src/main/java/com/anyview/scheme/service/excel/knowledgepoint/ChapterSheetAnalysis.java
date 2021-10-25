package com.anyview.scheme.service.excel.knowledgepoint;

import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.anyview.dao.ChapterDao;
import com.anyview.entity.Chapter;
import com.anyview.scheme.service.excel.knowledgepoint.receiver.ChapterReceiver;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * 章分析
 * @author dada fzw
 * @date 2021/7/15-21:13
 */
public class ChapterSheetAnalysis extends AbstractExcelAnalysisForSheet<Chapter, ChapterReceiver> {

    private ChapterDao chapterDao;
    private RepeatAndNoValueErrorMessageUtil numberMessageUtil;
    private Long systemCourseId;

    public ChapterSheetAnalysis(ChapterDao chapterDao, Long systemCourseId) {
        super("chapter", 2, ChapterReceiver.class);
        this.systemCourseId = systemCourseId;
        this.chapterDao = chapterDao;
        numberMessageUtil = new RepeatAndNoValueErrorMessageUtil("chapter","number", 2);
    }

    @Override
    protected void doWhenInvoke(ChapterReceiver chapterReceiver, AnalysisContext context) {
        //对传入chapter中的知识点集合进行赋值
        chapterReceiver.setSystemCourseId(systemCourseId);
        chapterReceiver.setId(null);
        //这个当前数据排数
        Integer rowIndex = context.readRowHolder().getRowIndex() + 1;

        //判断新数据chapterReceiver为空且不重复
        numberMessageUtil.noNull(chapterReceiver.getNumber().trim());
        numberMessageUtil.noRepeat(chapterReceiver.getNumber().trim());
        numberMessageUtil.add(chapterReceiver.getNumber().trim(), rowIndex);

        //进行更新或插入
        Map<String, Object> map = Collections.singletonMap("number", chapterReceiver.getNumber().trim());
        List<Chapter> chapters = chapterDao.findByParams(map);
        if (!chapters.isEmpty()) {
            Chapter oldChapter = chapters.get(0);
            if(oldChapter.getSystemCourseId().equals(chapterReceiver.getSystemCourseId())) {
                chapterReceiver.setId(oldChapter.getId());
                chapterDao.update(chapterReceiver);
                updateNum++;
            } else{
                throw new ExcelAnalysisException("第"+ rowIndex +"行章number与章["+ oldChapter.getName()+ "]number重复");
            }
        } else {
            chapterDao.insert(chapterReceiver);
            saveNum++;
        }
    }

    /**
     * 获得更新需要删除的数据
     */
    @Override
    public List<Chapter> listLastHad() {
        //检查章是否减少
        List<Chapter> oldChapters = chapterDao.findBySystemCourseId(systemCourseId);
        //获取excel表中的所有number
        Set<String> newDataNumber = super.data.stream().map(Chapter::getNumber).collect(Collectors.toSet());
        //获得此次更新需要删除的excel数据
        oldChapters.removeIf(chapter -> newDataNumber.contains(chapter.getNumber()));
        return oldChapters;
    }

}
