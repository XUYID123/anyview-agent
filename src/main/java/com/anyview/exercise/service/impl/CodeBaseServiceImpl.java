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
import org.springframework.data.redis.core.StringRedisTemplate;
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
    @Autowired
    private StringRedisTemplate stringRedisTemplate;


    private final int core = Runtime.getRuntime().availableProcessors();


    @Value("${detection.path}")
    private String SERVER_PATH;
    private static String REQUEST_PATH = "/detection-file/";
    private static Integer SINGLE_LIMIT = 10;
    private static Integer PAIR_LIMIT = 100;
    private static Integer BATCH_LIMIT = 2;
    private static String FROM_EMAIL = "ad_progview@foxmail.com";

    @Resource(name = "batchInspectionExecutor")
    private ThreadPoolExecutor batchInspectionExecutor;



    public static Integer DETECTION_STATUS = 2;

    public static Long EXPIRATION_TIME = 2L;


    public void batchInspectionOfsingle(List<Integer> questions, Date date, Integer status) {
        //改存量对于例题的逻辑
        for (Integer pid : questions) {
            List<Double> res = new ArrayList<>();
            if (questionDao.getProblemKindMaster(pid.longValue()) == 3) {
                log.info("题目{}为例题，不用进行检测", pid);
            } else {
                try {
                    List<CodeBase> list = null;
                    boolean result = false;
                    //获取对应题库
                    Integer lid = questionDao.getLidByPidMaster(pid);
                    if (lid == null) {
                        log.info("题目{}无对应的题库!", pid);
                    } else {
                        //获取一道题目对应的所有答案并添加到代码库中
                        List<Exercise> exList = exerciseDao.getAllByPidMaster(pid);
                        if (exList.size() > 0) {
                            list = new ArrayList<>();
                            ;
                            CodeBase codeBase = null;
                            for (Exercise exercise : exList) {
                                if (exercise.getFirstPastTime() == null) {
                                    continue;
                                }
                                // 时间小于开始测试的时间的数据
                                if (status == 1) {
                                    if (exercise.getFirstPastTime().before(date)) {
                                        codeBase = new CodeBase(null, lid.longValue(), pid, exercise.getEid(), exercise.getFirstPastCode(), 0L, 0L, 0L, 0L, CodeBaseStatusConstant.ENABLE);
                                        list.add(codeBase);
                                    }
                                } else if (status == 0) {
                                    if (exercise.getFirstPastTime().after(date)) {
                                        codeBase = new CodeBase(null, lid.longValue(), pid, exercise.getEid(), exercise.getFirstPastCode(), 0L, 0L, 0L, 0L, CodeBaseStatusConstant.ENABLE);
                                        list.add(codeBase);
                                    }
                                }
                            }
                            //两两进行比较
                            AnyviewC anyc = null;
                            Long weight = null;
                            for (int i = 0; i < list.size(); i++) {
                                Double mostSimilarity = 0d;
                                Long mostSimilarityVersion = 0L;
                                CodeBase codeBaseOne = list.get(i);
                                if (codeBaseDao.getByVersionMaster(codeBaseOne.getVersion()) != null) {
                                    continue;
                                }
                                Long eid = null;
                                result = false;
                                List<CodeBase> listOne = new ArrayList<>();
                                String fpc1 = codeBaseOne.getCode();
                                String answer1 = null;
                                weight = 0L;
                                if (fpc1 == null) {
                                    continue;
                                }
                                try {
                                    listOne.add(codeBaseOne);
                                    answer1 = DocumentHelper.parseText(fpc1).getRootElement().getText();
                                    for (int j = 0; j < list.size(); j++) {
                                        //自身不再进行重复比较
                                        if (j == i) {
                                            continue;
                                        }
                                        String fpc2 = list.get(j).getCode();
                                        if (fpc2 == null) {
                                            continue;
                                        }
                                        CodeBase codeBaseTwo = list.get(j);
                                        String answer2 = DocumentHelper.parseText(fpc2).getRootElement().getText();
                                        //调用AnyviewC编译器进行文法编译
                                        anyc = new AnyviewC();
                                        FileGrammar fg1 = anyc.ac(answer1);
                                        FileGrammar fg2 = anyc.ac(answer2);
                                        //文法失败情况下使用GST算法
                                        if (!fg1.isFlag() || !fg2.isFlag()) {
                                            //获取GST算法对应相似度
                                            //相似度不为100，直接相加相似度
                                            GSTGeneral gstGeneral = GSTGeneral.getGstGeneral();
                                            double similarity = gstGeneral.gstCompareTwo(answer1, answer2, 10);
                                            //相似度为100
                                            if (Math.abs(1.000000d - similarity) == CodeSimilarityErrorConstant.SIMILARITY_ERROR) {
                                                if (codeBaseDao.getByVersionMaster(codeBaseTwo.getVersion()) == null) {
                                                    codeBaseTwo.setSameSimilarityVersion(codeBaseOne.getVersion());
                                                    listOne.add(codeBaseTwo);
                                                    result = true;
                                                }
                                            } else {
                                                if (similarity > mostSimilarity) {
                                                    mostSimilarity = similarity;
                                                    mostSimilarityVersion = list.get(j).getVersion();
                                                }
                                            }
                                            weight += new Double(similarity * 100).longValue();

                                        } else {
                                            //获取行选算法对应相似度
                                            RowSelected rs = RowSelected.getRowSelected();
                                            double similarity = rs.rowSelectdTwo(answer1, answer2, fg1, fg2, 0.75);
                                            if (similarity > 1.0d) {
                                                similarity = codeComparision(fpc1, fpc2);
                                            }
                                            //相似度为100
                                            if (Math.abs(1.000000d - similarity) == CodeSimilarityErrorConstant.SIMILARITY_ERROR) {
                                                if (codeBaseDao.getByVersionMaster(codeBaseTwo.getVersion()) == null) {
                                                    codeBaseTwo.setSameSimilarityVersion(codeBaseOne.getVersion());
                                                    listOne.add(codeBaseTwo);
                                                    result = true;
                                                }
                                            }
                                            //相似度不为100时找出最大相似度以及对应的版本
                                            else {
                                                if (similarity > mostSimilarity) {
                                                    mostSimilarity = similarity;
                                                    mostSimilarityVersion = list.get(j).getVersion();
                                                }
                                            }
                                            weight += new Double(similarity * 100).longValue();
                                        }

                                    }
                                } catch (DocumentException e) {
                                    e.printStackTrace();
                                }
                                //存在相似度为100的代码
                                if (result) {
                                    List<Exercise> arrayList = new ArrayList<>();
                                    for (CodeBase code : listOne) {
                                        Exercise exercise = exerciseDao.getExerciseByEidMaster(code.getVersion().intValue());
                                        arrayList.add(exercise);
                                    }
                                    //获取最早通过的eid
                                    //以最早通过的代码为对应题目的代码库内容，其他相代码舍去
                                    eid = getEarliestEid(arrayList);
                                    for (CodeBase base : listOne) {
                                        base.setSameSimilarityVersion(eid);
                                        if (!eid.equals(base.getVersion()) && !base.getVersion().equals(base.getSameSimilarityVersion())) {
                                            base.setEnable(CodeBaseStatusConstant.UNABLE);
                                        }
                                        if (eid.equals(base.getVersion())) {
                                            //修改权重
                                            base.setWeight(weight);
                                            base.setMostSimilarity(new Double(mostSimilarity * 100).longValue());
                                            base.setMostSimilarityVersion(mostSimilarityVersion);
                                        }
                                    }
                                }
                                //不存在相似度为100的情况时，更新自身
                                if (listOne.size() == 1) {
                                    listOne.get(0).setWeight(weight);
                                    listOne.get(0).setMostSimilarity(new Double(mostSimilarity * 100).longValue());
                                    listOne.get(0).setMostSimilarityVersion(mostSimilarityVersion);
                                    listOne.get(0).setSameSimilarityVersion(list.get(i).getVersion());
                                }
                                codeBaseDao.insertAll(listOne);
                                //最后对exercise表进行修改最高相似度
                                for (CodeBase base : listOne) {
                                    if (base.getSameSimilarityVersion().equals(base.getVersion())) {
                                        exerciseDao.updateTheMostSimilarityMaster(base.getVersion(), base.getMostSimilarity());
                                    } else {
                                        exerciseDao.updateTheMostSimilarityMaster(base.getVersion(), 100L);
                                    }
                                }
                            }
                            log.info("题目 {} 已经建立代码完成!", pid);
                        }
                    }
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
            }
        }

    }


    @Override
    public ResultDto batchInspection(Integer status) {
        //总共459
        List<Integer> allPid = exerciseDao.getAllPidMaster();
        //获取开始的时间
        Date date = new Date();
        batchInspectionExecutor.execute(new Runnable() {
            @Override
            public void run() {
                batchInspectionOfsingle(allPid, date, status);
            }
        });
        return ResultDto.buildSuccessMessage("全部题目的代码库已经建立完毕!");
    }


    //后
    @Override
    public ResultDto batchInspectionAfterTime(Integer status, String date) throws ParseException {
        List<Integer> allPid = exerciseDao.getAllPid();
        //获取开始的时间
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        Date date1 = simpleDateFormat.parse(date);
        batchInspectionExecutor.execute(new Runnable() {
            @Override
            public void run() {
                batchInspectionOfsingle(allPid, date1, status);
            }
        });
        return ResultDto.buildSuccessMessage("全部题目的代码库已经建立完毕!");
    }


    //增量检测
    //获取最高相似度以及增加对应代码版本权重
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

    @Override
    public ResultDto changeMostSimilarityStatus() {
        //开启八个线程进行exercise_master的初始化
        List<Exercise> exercises = exerciseDao.getAllExerciseMaster();
        batchInspectionExecutor.execute(new Runnable() {
            @Override
            public void run() {
                updateTheMostSimilarityMaster(exercises.subList(0, exercises.size() / 8));
            }
        });
        batchInspectionExecutor.execute(new Runnable() {
            @Override
            public void run() {
                updateTheMostSimilarityMaster(exercises.subList(exercises.size() / 8, exercises.size() / 4));
            }
        });
        batchInspectionExecutor.execute(new Runnable() {
            @Override
            public void run() {
                updateTheMostSimilarityMaster(exercises.subList(exercises.size() / 4, exercises.size() / (8 / 3)));
            }
        });
        batchInspectionExecutor.execute(new Runnable() {
            @Override
            public void run() {
                updateTheMostSimilarityMaster(exercises.subList(exercises.size() / (8 / 3), exercises.size() / 2));
            }
        });
        batchInspectionExecutor.execute(new Runnable() {
            @Override
            public void run() {
                updateTheMostSimilarityMaster(exercises.subList(exercises.size() / 2, exercises.size() / (8 / 5)));
            }
        });
        batchInspectionExecutor.execute(new Runnable() {
            @Override
            public void run() {
                updateTheMostSimilarityMaster(exercises.subList(exercises.size() / (8 / 5), exercises.size() / (3 / 4)));
            }
        });
        batchInspectionExecutor.execute(new Runnable() {
            @Override
            public void run() {
                updateTheMostSimilarityMaster(exercises.subList(exercises.size() / (4 / 3), exercises.size() / (8 / 7)));
            }
        });
        batchInspectionExecutor.execute(new Runnable() {
            @Override
            public void run() {
                updateTheMostSimilarityMaster(exercises.subList(exercises.size() / (8 / 7), exercises.size()));
            }
        });
        return ResultDto.buildSuccessMessage("初始化最高相似度完毕!");

    }


    private void updateTheMostSimilarityMaster(List<Exercise> exercises) {
        for (Exercise exercise : exercises) {
            exerciseDao.updateTheMostSimilarityMaster(exercise.getEid(), -1L);
        }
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

    @Override
    //每天早上4点触发
    @Scheduled(cron = "0 0 4 * * ?")
    public void deleteFile() {
        List<DetectionBatch> detectionBatchDaoList = detectionBatchDao.getAll();
        if (detectionBatchDaoList.size() <= 0) {
            log.info("无对应的批量检测消息记录!");
            return;
        }
        Date date = new Date();
        //将时间设置为开始检测时间的两天后
        Date expirationTime = new Date(date.getTime() + EXPIRATION_TIME * 24 * 60 * 60 * 1000);
        List<String> batchCodes = new ArrayList<>();
        for (DetectionBatch detectionBatch : detectionBatchDaoList) {
            Date createTime = detectionBatch.getCreateTime();
            if (createTime.after(expirationTime)) {
                batchCodes.add(detectionBatch.getBatchCode());
            }
        }

        Long[] result = new Long[]{0L, 0L};
        for (String batchCode : batchCodes) {
            //置“正在清除”标志位
            detectionBatchDao.isClearing(batchCode);
            //删除服务器上（整个批次）的检测报告
            List<String> idList = detectionBatchDao.findIdByCode(batchCode);
            DetectionBatchRecord batchRecord = detectionBatchRecordDao.findByBatchId(idList.get(0)).get(0);
            String[] split = batchRecord.getPath().split("/");
            try {
                String tmpPath = SERVER_PATH + "tmp/";
                if (!(new File(tmpPath).exists())) {
                    Runtime.getRuntime().exec("mkdir " + tmpPath);
                }
                String command = "rsync --delete-before -d " + tmpPath + " " + SERVER_PATH + split[split.length - 6] + "/" + split[split.length - 5] + "/" + split[split.length - 4] + "/";
                ShellUtil.execShell(command);
            } catch (IOException e) {
                log.error("命令删除文件异常", e);
            }

            //将信息表记录置为不可用并删除结果
            result[0] += detectionBatchDao.clearByBatchCode(batchCode);
            for (String id : idList) {
                result[1] += detectionBatchRecordDao.deleteRecord(id);
            }
            log.info("定时删除结束,批量检测批号 {} 已经被删除!", batchCode);
        }
    }


    @Override
    public ResultDto completeResult() {
        //哇，有点恶心了哈
        //1.获取所有的exercises
        //2.判断是否为例题，不是例题才能够进行后序
        //3.查看在代码库中是否存在，存在则跳过，不存在则进行弥补检测
        List<Exercise> exercises = exerciseDao.getAllExercises();
        for (Exercise exercise : exercises) {
            if (questionDao.getProblemKind(exercise.getPid()) == 3) {
                continue;
            }
            if (exercise.getFirstPastCode() != null && codeBaseDao.getByVersion(exercise.getEid()) == null ) {
                //进行检测
                Integer lid = questionDao.getLidByPid(exercise.getPid().intValue());
                CodeBase codeBaseOne = new CodeBase(null, lid.longValue(), exercise.getPid().intValue(), exercise.getEid(), exercise.getFirstPastCode(), 0L, 0L, 0L, 0L, CodeBaseStatusConstant.ENABLE);
                List<Exercise> list1 = exerciseDao.getAllByPid2(exercise.getPid().intValue());
                CodeBase codeBase = null;
                List<CodeBase> list = null;
                for (Exercise exercise1 : list1) {
                    codeBase = new CodeBase(null, lid.longValue(), exercise1.getPid().intValue(), exercise1.getEid(), exercise1.getFirstPastCode(), 0L, 0L, 0L, 0L, CodeBaseStatusConstant.ENABLE);
                    list.add(codeBase);
                }
                AnyviewC anyc = null;
                Long weight = null;
                Double mostSimilarity = 0d;
                Long mostSimilarityVersion = 0L;
                Long eid = null;
                boolean result = false;
                List<CodeBase> listOne = new ArrayList<>();
                String fpc1 = codeBaseOne.getCode();
                String answer1 = null;
                weight = 0L;
                if (fpc1 == null) {
                    continue;
                }
                try {
                    listOne.add(codeBaseOne);
                    answer1 = DocumentHelper.parseText(fpc1).getRootElement().getText();
                    for (int j = 0; j < list.size(); j++) {
                        //自身不再进行重复比较
                        if (list.get(j).getVersion().equals(codeBaseOne.getVersion())) {
                            continue;
                        }
                        String fpc2 = list.get(j).getCode();
                        if (fpc2 == null) {
                            continue;
                        }
                        CodeBase codeBaseTwo = list.get(j);
                        String answer2 = DocumentHelper.parseText(fpc2).getRootElement().getText();
                        //调用AnyviewC编译器进行文法编译
                        anyc = new AnyviewC();
                        FileGrammar fg1 = anyc.ac(answer1);
                        FileGrammar fg2 = anyc.ac(answer2);
                        //文法失败情况下使用GST算法
                        if (!fg1.isFlag() || !fg2.isFlag()) {
                            //获取GST算法对应相似度
                            //相似度不为100，直接相加相似度
                            GSTGeneral gstGeneral = GSTGeneral.getGstGeneral();
                            double similarity = gstGeneral.gstCompareTwo(answer1, answer2, 10);
                            //相似度为100
                            if (Math.abs(1.000000d - similarity) == CodeSimilarityErrorConstant.SIMILARITY_ERROR) {
                                if (codeBaseDao.getByVersion(codeBaseTwo.getVersion()) == null) {
                                    codeBaseTwo.setSameSimilarityVersion(codeBaseOne.getVersion());
                                    listOne.add(codeBaseTwo);
                                    result = true;
                                }
                            } else {
                                if (similarity > mostSimilarity) {
                                    mostSimilarity = similarity;
                                    mostSimilarityVersion = list.get(j).getVersion();
                                }
                            }
                            weight += new Double(similarity * 100).longValue();

                        } else {
                            //获取行选算法对应相似度
                            RowSelected rs = RowSelected.getRowSelected();
                            double similarity = rs.rowSelectdTwo(answer1, answer2, fg1, fg2, 0.75);
                            if (similarity > 1.0d) {
                                similarity = codeComparision(fpc1, fpc2);
                            }
                            //相似度为100
                            if (Math.abs(1.000000d - similarity) == CodeSimilarityErrorConstant.SIMILARITY_ERROR) {
                                if (codeBaseDao.getByVersion(codeBaseTwo.getVersion()) == null) {
                                    codeBaseTwo.setSameSimilarityVersion(codeBaseOne.getVersion());
                                    listOne.add(codeBaseTwo);
                                    result = true;
                                }
                            }
                            //相似度不为100时找出最大相似度以及对应的版本
                            else {
                                if (similarity > mostSimilarity) {
                                    mostSimilarity = similarity;
                                    mostSimilarityVersion = list.get(j).getVersion();
                                }
                            }
                            weight += new Double(similarity * 100).longValue();
                        }

                    }
                } catch (DocumentException e) {
                    e.printStackTrace();
                }
                //存在相似度为100的代码
                if (result) {
                    List<Exercise> arrayList = new ArrayList<>();
                    for (CodeBase code : listOne) {
                        Exercise exercise2 = exerciseDao.getExerciseByEid(code.getVersion().intValue());
                        arrayList.add(exercise2);
                    }
                    //获取最早通过的eid
                    //以最早通过的代码为对应题目的代码库内容，其他相代码舍去
                    eid = getEarliestEid(arrayList);
                    for (CodeBase base : listOne) {
                        base.setSameSimilarityVersion(eid);
                        if (!eid.equals(base.getVersion()) && !base.getVersion().equals(base.getSameSimilarityVersion())) {
                            if (base.getEnable().equals(CodeBaseStatusConstant.ENABLE)) {
                                base.setWeight(0L);
                                base.setMostSimilarityVersion(0L);
                                base.setMostSimilarity(0L);
                                base.setSameSimilarityVersion(eid);
                            }
                            base.setSameSimilarityVersion(eid);
                            base.setEnable(CodeBaseStatusConstant.UNABLE);
                        }
                        if (eid.equals(base.getVersion())) {
                            //修改权重
                            base.setWeight(weight);
                            base.setMostSimilarity(new Double(mostSimilarity * 100).longValue());
                            base.setMostSimilarityVersion(mostSimilarityVersion);

                        }
                    }
                }
                //不存在相似度为100的情况时，更新自身
                if (listOne.size() == 1) {
                    listOne.get(0).setWeight(weight);
                    listOne.get(0).setMostSimilarity(new Double(mostSimilarity * 100).longValue());
                    listOne.get(0).setMostSimilarityVersion(mostSimilarityVersion);
                    listOne.get(0).setSameSimilarityVersion(codeBaseOne.getVersion());
                    codeBaseDao.insertAll(listOne);
                }
                //新的进行插入，其他进行修改
                else if (listOne.size() > 1) {
                    for (CodeBase base : listOne) {
                        if (base.getVersion().equals(exercise.getEid())) {
                            codeBaseDao.insert(base);
                        } else {
                            codeBaseDao.update(base);
                        }
                    }
                }
                //最后对exercise表进行修改最高相似度
                for (CodeBase base : listOne) {
                    if (base.getSameSimilarityVersion().equals(base.getVersion())) {
                        exerciseDao.updateTheMostSimilarity(base.getVersion(), base.getMostSimilarity());
                    } else {
                        exerciseDao.updateTheMostSimilarity(base.getVersion(), 100L);
                    }
                }
            }

        }
        return ResultDto.buildSuccessMessage("补救结束!");
    }

    @Override
    public ResultDto test() {
        List<Exercise> list = new ArrayList<>();
        List<Exercise> exercises = exerciseDao.getAllExercises();
        for (Exercise exercise : exercises) {
            if (questionDao.getProblemKind(exercise.getPid()) == 3) {
                continue;
            }
            if (exercise.getFirstPastCode() != null && codeBaseDao.getByVersion(exercise.getEid()) == null ) {
                list.add(exercise);
            }
            log.info("内容为{}",list);
            log.info("个数为{}",list.size());
        }
        return ResultDto.buildSuccessMessage("已经可以查看!");
    }


}
