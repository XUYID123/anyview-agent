package com.anyview.scheme.service.excel.knowledgepoint;

import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.anyview.dao.ChapterDao;
import com.anyview.entity.Chapter;
import com.anyview.scheme.service.excel.analysis.AbstractExcelAnalysisForSheet;
import com.anyview.scheme.service.excel.knowledgepoint.analysis.ChapterAnalysisUtil;
import com.anyview.scheme.service.excel.knowledgepoint.receiver.ChapterReceiver;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 章分析
 * @author dada fzw
 * @date 2021/7/15-21:13
 */
public class ChapterSheetAnalysis extends AbstractExcelAnalysisForSheet<Chapter, ChapterReceiver> {

    private ChapterDao chapterDao;
    private Long systemCourseId;
    /** 检验工具集合 */
    private ChapterAnalysisUtil chapterAnalysisUtil;
    /** number重复信息 */
    private StringBuilder numberRepeatMessage = new StringBuilder();

    public ChapterSheetAnalysis(ChapterDao chapterDao, Long systemCourseId) {
        super("chapter", 2, ChapterReceiver.class);
        this.systemCourseId = systemCourseId;
        this.chapterDao = chapterDao;
        this.chapterAnalysisUtil = new ChapterAnalysisUtil();
    }

    @Override
    protected void doWhenInvoke(ChapterReceiver chapterReceiver, AnalysisContext context) {
        //对传入chapter中的知识点集合进行赋值
        chapterReceiver.setSystemCourseId(systemCourseId);
        chapterReceiver.setId(null);
        //处理number中的空格
        if (chapterReceiver.getNumber() != null) {
            chapterReceiver.setNumber(chapterReceiver.getNumber().trim());
        }
        //这个当前数据排数
        Integer rowIndex = context.readRowHolder().getRowIndex() + 1;
        //校验chapterReceiver的参数是否合法
        chapterAnalysisUtil.analysis(chapterReceiver);
        //检验是否有number与数据库重复的请况
        isRepeatWithDatabase(chapterReceiver, rowIndex);
        data.add(chapterReceiver);
    }

    @Override
    protected void doAfterAllAnalysed(AnalysisContext context) {
        //判断数据是否合法
        if (!chapterAnalysisUtil.isLegitimate() || !"".contentEquals(numberRepeatMessage)) {
            throw new ExcelAnalysisException(chapterAnalysisUtil.getMessage() + numberRepeatMessage);
        }
        for (Chapter chapterReceiver : data) {
            //进行更新或插入
            Map<String, Object> map = Collections.singletonMap("number", chapterReceiver.getNumber());
            List<Chapter> chapters = chapterDao.findByParams(map);
            if (!chapters.isEmpty()) {
                Chapter oldChapter = chapters.get(0);
                chapterReceiver.setId(oldChapter.getId());
                chapterDao.update(chapterReceiver);
                updateNum++;
            } else {
                chapterDao.insert(chapterReceiver);
                saveNum++;
            }
        }
    }

    private void isRepeatWithDatabase(ChapterReceiver chapterReceiver, Integer rowIndex) {
        if (chapterReceiver.getNumber() != null){
            Map<String, Object> map = Collections.singletonMap("number", chapterReceiver.getNumber());
            List<Chapter> chapters = chapterDao.findByParams(map);
            if (!chapters.isEmpty()) {
                Chapter oldChapter = chapters.get(0);
                //判断数据库中的章是否和传递过来的章是是属于同一个systemCourse，如果不是，则说明重复了
                if(!oldChapter.getSystemCourseId().equals(chapterReceiver.getSystemCourseId())) {
                    String message = String.format("sheet[%s]第%d行章number与数据库中章[%s]number重复\n",
                            sheetName, rowIndex, oldChapter.getName());
                    numberRepeatMessage.append(message);
                }
            }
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
