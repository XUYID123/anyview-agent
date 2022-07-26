package com.anyview.exercise.service.impl;

import com.anyview.dao.*;
import com.anyview.dto.ResultDto;
import com.anyview.entity.*;
import com.anyview.exercise.dto.DetectionResultDto;
import com.anyview.exercise.dto.MostSimilarityStudentsDto;
import com.anyview.exercise.service.CodeBaseService;
import com.anyview.exercise.service.ExerciseService;
import com.anyview.exercise.service.constant.CodeBaseStatusConstant;
import com.anyview.exercise.service.constant.CodeSimilarityErrorConstant;
import com.anyview.exercise.util.ShellUtil;
import com.anyview.exercise.util.SortComparator;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.similarCalculations.AnyviewC;
import com.anyview.utils.similarCalculations.GSTGeneral;
import com.anyview.utils.similarCalculations.HtmlReport;
import com.anyview.utils.similarCalculations.RowSelected;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import javax.annotation.PropertyKey;
import javax.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

/**
 * @author dyr
 * @data 2022/1/20
 * @apiNote
 */

@Service
@Slf4j
public class CodeBaseServiceImpl extends BaseServiceImpl<Long,CodeBase> implements CodeBaseService {

    @Autowired
    private CodeBaseDao codeBaseDao;
    @Autowired
    private ExerciseDao exerciseDao;
    @Autowired
    private QuestionDao questionDao;
    @Autowired
    private StudentDao studentDao;
    @Autowired
    private DetectionSingleDao detectionSingleDao;
    @Autowired
    private DetectionSingleRecordDao detectionSingleRecordDao;
    @Autowired
    private ClassDao classDao;
    @Autowired
    private DetectionPairDao detectionPairDao;
    @Autowired
    private DetectionBatchDao detectionBatchDao;
    @Autowired
    private DetectionBatchRecordDao detectionBatchRecordDao;



    @Value("${detection.path}")
    private String SERVER_PATH;
    private static String REQUEST_PATH = "/detection-file/";



    public static Integer DETECTION_STATUS = 2;

    public static Long EXPIRATION_TIME = 2L;




    @Override
    public void incrementalDetection(Long eid) {

        //获取新增的exercise
        Exercise exercise = exerciseDao.getExerciseContent(eid);
        //判断是否存在相似度为100的结果，true为有，false为无
        //需要先判断题目是否为例题,为例题就不进行检测
        if (questionDao.getProblemKind(exercise.getPid()) == 3) {
            log.info("Eid为{}为例题无需检测!", exercise.getEid());
        } else {
            try {
                boolean tag = false;
                Long weight = 0L;
                Long maxSimilarity = 0L;
                Long mostSimilarVersion = 0L;
                HashMap<String, Object> map = null;
                map = new HashMap<>();
                //获取题目对应的题库id
                Question question = questionDao.getById(exercise.getPid());
                CodeBase codeBase = new CodeBase(null, question.getBankId(), exercise.getPid().intValue(), exercise.getEid(), exercise.getFirstPastCode(), 0L, 0L, 0L, exercise.getEid(), CodeBaseStatusConstant.ENABLE);
                //获取对应的题目所有的代码
                map = new HashMap<>();
                map.put("pid", exercise.getPid());
                map.put("enable", CodeBaseStatusConstant.ENABLE);
                map.put("sortRule", "DESC");
                map.put("sortRuleName", "weight");
                List<CodeBase> codeBases = codeBaseDao.findByParams(map);
                if (codeBases.size() <= 0) {
                    codeBaseDao.insert(codeBase);
                } else {
                    for (int i = 0; i < codeBases.size(); i++) {
                        double similarity = codeComparision(exercise.getFirstPastCode(), codeBases.get(i).getCode());
                        //相似度为100时
                        if (Math.abs(1.000000d - similarity) < CodeSimilarityErrorConstant.SIMILARITY_ERROR) {
                            //设置相同版本值
                            codeBase.setSameSimilarityVersion(codeBases.get(i).getVersion());
                            //版本库更新权重
                            codeBases.get(i).setWeight(codeBases.get(i).getWeight() + new Double(similarity * 100).longValue());
                            codeBase.setEnable(CodeBaseStatusConstant.UNABLE);
                            maxSimilarity = new Double(similarity * 100).longValue();
                            tag = true;
                        } else {
                            //获取最大相似度的对应的版本
                            if (maxSimilarity < new Double(similarity * 100).longValue()) {
                                mostSimilarVersion = codeBases.get(i).getVersion();
                            }
                            //取较大的相似度
                            maxSimilarity = Math.max(maxSimilarity, new Double(similarity * 100).longValue());
                            //版本库更新权重
                            codeBases.get(i).setWeight(codeBases.get(i).getWeight() + new Double(similarity * 100).longValue());
                        }
                        weight += new Double(similarity * 100).longValue();
                        codeBaseDao.update(codeBases.get(i));

                    }
                    //不存在相似度为100的才会有最大相似度
                    if (!tag) {
                        codeBase.setWeight(weight);
                        codeBase.setMostSimilarityVersion(mostSimilarVersion);
                        codeBase.setMostSimilarity(maxSimilarity);
                        //修改exercise的最高相似度
                        exerciseDao.updateTheMostSimilarity(codeBase.getVersion(), maxSimilarity);
                    } else {
                        //存在相似度为100
                        exerciseDao.updateTheMostSimilarity(codeBase.getVersion(), 100L);
                    }
                    codeBaseDao.insert(codeBase);
                    log.info("Eid为{}代码检测完毕!", codeBase.getVersion());
                }
            } catch (Exception o) {
                o.printStackTrace();
            }
        }
    }


    /**
     * 获取相同代码下最早通过的version
     *
     * @param exercises
     */
    private Long getEarliestEid(List<Exercise> exercises) {
        //自定义对比时间
        String s = "2050-12-12 00:00:00";
        Long eid = 0L;
        Integer sign = -1;
        try {
            SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date date = simpleDateFormat.parse(s);
            for (int i = 0; i < exercises.size(); i++) {
                if (exercises.get(i).getFirstPastTime().before(date)) {
                    date = exercises.get(i).getFirstPastTime();
                    sign = i;
                }
            }
            eid = exercises.get(sign).getEid();
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return eid;
    }


    /**
     * 一对一代码相似度比对获取值
     *
     * @return
     */

    private double codeComparision(String fpc1, String fpc2) {
        double similarity = 0.0d;
        try {
            String answer1 = DocumentHelper.parseText(fpc1).getRootElement().getText();
            String answer2 = DocumentHelper.parseText(fpc2).getRootElement().getText();
            AnyviewC anyc = new AnyviewC();
            FileGrammar fg1 = anyc.ac(answer1);
            FileGrammar fg2 = anyc.ac(answer2);
            if (!fg1.isFlag() || !fg2.isFlag()) {
                //获取GST算法对应相似度
                GSTGeneral gstGeneral = GSTGeneral.getGstGeneral();
                similarity = gstGeneral.gstCompareTwo(answer1, answer2, 10);
            } else {
                //获取行选算法对应相似度
                RowSelected rs = RowSelected.getRowSelected();
                similarity = rs.rowSelectdTwo(answer1, answer2, fg1, fg2, 0.75);
            }
        } catch (DocumentException e) {
            e.printStackTrace();
        }
        return similarity;
    }





    @Override
    protected void setBaseDao() {
        this.baseDao = codeBaseDao;
    }

    @Override
    public ResultDto changeCodeBaseStatus(Integer pid) {
        List<CodeBase> codeBaseList = codeBaseDao.getAllByPid(pid);
        for (CodeBase codeBase : codeBaseList) {
            codeBase.setEnable(CodeBaseStatusConstant.UNABLE);
            codeBaseDao.update(codeBase);
        }
        return ResultDto.buildSuccessMessage("已修改对应题目的代码库状态!");
    }



    /**
     * 获取两个比较得出的相似度情况
     *
     * @return
     */
    @Override
    public ResultDto getSimilarityContent(Long eid1, Long eid2, Long createId) throws DocumentException {
        if (eid1 == null || eid2 == null) {
            return ResultDto.buildSimpleErrorMessage("参数有误！");
        }
        //获取相关信息内容
        DetectionResultDto drDto = new DetectionResultDto();
        Exercise exercise1 = exerciseDao.getExerciseByEid(eid1.intValue());
        Exercise exercise2 = exerciseDao.getExerciseByEid(eid2.intValue());
        String fpc1 = exercise1.getFirstPastCode();
        String fpc2 = exercise2.getFirstPastCode();
        if (fpc1 != null && !fpc1.isEmpty() && fpc2 != null && !fpc2.isEmpty()) {
            DetectionResult dr;
            Student stu1 = studentDao.findByExerciseId(eid1);
            Student stu2 = studentDao.findByExerciseId(eid2);
            String file1name = stu1.getUsername() + "_" + stu1.getName();
            String file2name = stu2.getUsername() + "_" + stu2.getName();
            String answer1 = DocumentHelper.parseText(fpc1).getRootElement().getText();
            String answer2 = DocumentHelper.parseText(fpc2).getRootElement().getText();
            Date date = new Date();
            String subPath = "DetectionResult" + "/" + createId + "/" + new SimpleDateFormat("yyyyMMddhhmmss").format(date);
            File output = new File(SERVER_PATH + subPath);
            output.mkdirs();

            //调用AnyviewC编译器进行文法编译
            AnyviewC anyc = new AnyviewC();
            FileGrammar fg1 = anyc.ac(answer1);
            FileGrammar fg2 = anyc.ac(answer2);
            //文法失败情况下使用GST算法
            if (!fg1.isFlag() || !fg2.isFlag()) {
                GSTGeneral gstGeneral = GSTGeneral.getGstGeneral();
                dr = gstGeneral.gstCompere(file1name, file2name, answer1, answer2, 10);
            } else {
                RowSelected rs = RowSelected.getRowSelected();
                dr = rs.rowSelected(file1name, file2name, answer1, answer2, fg1, fg2, 0.75);
            }
            //生成检测报告
            try {
                HtmlReport hr = HtmlReport.getHtmlReport();
                hr.generateReport(output, dr, 0);
            } catch (Exception e) {
                e.printStackTrace();
            }
            BeanUtils.copyProperties(dr, drDto);
            drDto.setPath(REQUEST_PATH + subPath + "/detection" + 0 + "/index.html");

            //保存本次检测结果
            DetectionPair pair = new DetectionPair();
            pair.setCreateId(createId);
            pair.setCreateTime(date);
            pair.setFileNameA(file1name);
            pair.setFileNameB(file2name);
            pair.setPName(questionDao.getById(exercise1.getPid()).getName());
            pair.setSimilarity(drDto.getSimilarity());
            pair.setCount(drDto.getCount());
            pair.setAvg(drDto.getAvg());
            pair.setCluster(drDto.getCluster());
            pair.setPath(drDto.getPath());
            pair.setStatus(DETECTION_STATUS);
            return detectionPairDao.insertByDifferentStatus(pair) > 1 ? ResultDto.buildSuccessData(drDto) : ResultDto.buildSimpleErrorMessage("插入数据失败，请联系管理员!");
        }

        return null;
    }


    @Override
    public ResultDto getMostSimilarityStudents(List<Integer> eids) {
        List<MostSimilarityStudentsDto> msDto = new ArrayList<>();
        for (Integer eid : eids) {
            Exercise exercise = exerciseDao.getExerciseByEid(eid);
            Student student = studentDao.findByExerciseId(exercise.getEid());
            msDto.add(new MostSimilarityStudentsDto(eid.longValue(), student.getUsername(), student.getName(), classDao.getClassNameByCid(exercise.getCid().intValue())));
        }
        return ResultDto.buildSuccessData(msDto);
    }

}
