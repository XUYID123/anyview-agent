package com.anyview.scheme.service.excel.knowledgepoint;

import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.anyview.dao.KnowledgePointDao;
import com.anyview.dao.KnowledgePointRelationDao;
import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.KnowledgePointRelation;
import com.anyview.scheme.service.excel.analysis.AbstractExcelAnalysisForSheet;
import com.anyview.scheme.service.excel.knowledgepoint.analysis.KnowledgePointRelationAnalysisUtil;
import com.anyview.scheme.service.excel.knowledgepoint.receiver.KnowledgePointRelationReceiver;
import java.util.*;
import java.util.stream.Collectors;


/**
 * 知识关系分析工具
 * 与知识点，章节的策略不同，这里先获取所有以后再经行分析
 * @author fzw
 * @date 2021-11-23 15:41
 */
public class KnowledgePointRelationSheetAnalysis extends AbstractExcelAnalysisForSheet<KnowledgePointRelation, KnowledgePointRelationReceiver> {

    private KnowledgePointRelationAnalysisUtil relationAnalysisUtil;
    /** number到id的map*/
    private Map<String, Long> knowledgeNumberToId = new HashMap<>();
    private StringBuilder numberExistMessage = new StringBuilder();
    private KnowledgePointRelationDao knowledgePointRelationDao;
    private KnowledgePointDao knowledgePointDao;
    private Long systemCourseId;
    private String split = "、";

    public KnowledgePointRelationSheetAnalysis(List<KnowledgePoint> knowledgePoints,
                                               Long systemCourseId,
                                               KnowledgePointDao knowledgePointDao,
                                               KnowledgePointRelationDao knowledgePointRelationDao) {
        super("kp_relation", 2, KnowledgePointRelationReceiver.class);
        relationAnalysisUtil = new KnowledgePointRelationAnalysisUtil();
        knowledgePoints.forEach(x-> this.knowledgeNumberToId.put(x.getNumber(),x.getId()));
        this.knowledgePointRelationDao = knowledgePointRelationDao;
        this.knowledgePointDao = knowledgePointDao;
        this.systemCourseId = systemCourseId;
    }

    @Override
    protected void doWhenInvoke(KnowledgePointRelationReceiver relationReceiver, AnalysisContext context) {
        //处理空格
        disposeBlank(relationReceiver);
        //判断是否符合格式
        if (relationReceiver.getBeforeLearnNumbers() == null){
            return;
        }
        relationAnalysisUtil.analysis(relationReceiver);
        //判断number是否存在
        Integer rowIndex = context.readRowHolder().getRowIndex() + 1;
        isExist(relationReceiver, rowIndex);
        //添加处理的数据
        Long id = knowledgeNumberToId.get(relationReceiver.getNumber());
        List<String> beforeLearnNumbers = Arrays.asList(relationReceiver.getBeforeLearnNumbers().split(split));
        List<Long> beforeLearnIds =  beforeLearnNumbers.stream().map(x ->  {
            Long knowledgeId = knowledgeNumberToId.get(x);
            if (knowledgeId == null) {
                knowledgeId = knowledgePointDao.findIdByNumber(x);
            }
            return knowledgeId;
        }).collect(Collectors.toList());
        for (Long beforeLearnId : beforeLearnIds) {
            data.add(new KnowledgePointRelation(id, beforeLearnId));
        }
    }

    /**
     * 处理数据前后的空格
     */
    private void disposeBlank(KnowledgePointRelationReceiver relationReceiver) {
        if (relationReceiver.getBeforeLearnNumbers() == null || relationReceiver.getNumber() == null) {
            return;
        }
        relationReceiver.setNumber(relationReceiver.getNumber().trim());
        relationReceiver.setBeforeLearnNumbers(relationReceiver.getBeforeLearnNumbers().trim());
    }

    @Override
    protected void doAfterAllAnalysed(AnalysisContext context) {
        //检验数据合法性
        if (!"".equals(numberExistMessage.toString()) || !relationAnalysisUtil.isLegitimate()) {
            throw new ExcelAnalysisException(relationAnalysisUtil.getMessage() + numberExistMessage);
        }
        //添加到数据库
        knowledgePointRelationDao.deleteBySystemCourseId(systemCourseId);
        if (data.size() > 0) {
            knowledgePointRelationDao.insertList(data);
        }
    }

    /**
     * 用于检验知识点关系中的number是否存在
     */
    private void isExist(KnowledgePointRelationReceiver relationReceiver, Integer rowIndex){
        StringBuilder message = null;
        if (!knowledgeNumberToId.containsKey(relationReceiver.getNumber())){
            message = new StringBuilder(String.format("sheet[%s]第%d行编号id[%s]不存在,",
                    sheetName, rowIndex, relationReceiver.getNumber()));
        }
        List<String> noExistBeforeLearnNumber = new LinkedList<>();
        for (String number : relationReceiver.getBeforeLearnNumbers().split(split)) {
            Map<String, Object> params = Collections.singletonMap("number", number);
            if (!knowledgeNumberToId.containsKey(number) && knowledgePointDao.findByParams(params).size() == 0) {
                noExistBeforeLearnNumber.add(number);
            }
        }
        if (noExistBeforeLearnNumber.size() != 0) {
            if (message == null){
                message = new StringBuilder(String.format("sheet[%s]第%d行直接先修",
                        sheetName, rowIndex));
            } else {
                message.append(",直接先修");
            }
            for (String number : noExistBeforeLearnNumber) {
                message.append(String.format("[%s]", number));
            }
            message.append("不存在");
        }
        if (message != null) {
            message.append("\n");
            numberExistMessage.append(message);
        }
    }
}



