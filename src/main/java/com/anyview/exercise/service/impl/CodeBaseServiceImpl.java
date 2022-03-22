package com.anyview.exercise.service.impl;

import com.anyview.dao.*;
import com.anyview.dto.ResultDto;
import com.anyview.entity.*;
import com.anyview.exercise.service.CodeBaseService;
import com.anyview.exercise.service.constant.CodeBaseStatusConstant;
import com.anyview.exercise.service.constant.CodeSimilarityErrorConstant;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.similarCalculations.AnyviewC;
import com.anyview.utils.similarCalculations.GSTGeneral;
import com.anyview.utils.similarCalculations.RowSelected;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * @author dyr
 * @data 2022/1/20
 * @apiNote
 */

@Service
@Slf4j
public class CodeBaseServiceImpl extends BaseServiceImpl<Long,CodeBase> implements CodeBaseService {
@Autowired
private  CodeBaseDao codeBaseDao;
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
private  StringRedisTemplate stringRedisTemplate;

    private final int core = Runtime.getRuntime().availableProcessors();



public   ResultDto batchInspectionOfsingle(List<Integer> questions) {
    try {
        HashMap<String, Object> map = null;
        for (Integer pid : questions) {
            List<CodeBase> list = null;
            boolean result = false;
            //获取对应题库
            Integer lid = questionDao.getLidByPid(pid);
            if (lid == null) {
                return ResultDto.buildErrorMessage("无对应题库!", false);
            } else {
                map = new HashMap<>();
                //获取一道题目对应的所有答案并添加到代码库中
                List<Exercise> exList = exerciseDao.getAllByPid(pid);
                if (exList.size() > 0) {
                    list = new ArrayList<>();
                    CodeBase codeBase = null;
                    for (Exercise exercise : exList) {
                        codeBase = new CodeBase(null, lid.longValue(), pid, exercise.getEid(), exercise.getFirstPastCode(), 0L, 0L, 0L, 0L, CodeBaseStatusConstant.ENABLE);
                        list.add(codeBase);
                    }
                    //两两进行比较
                    AnyviewC anyc = null;
                    Long weight = null;
                    for (int i = 0; i < list.size(); i++) {
                        Double mostSimilarity = 0d;
                        Long mostSimilarityVersion = 0L;
                        CodeBase codeBaseOne = list.get(i);
                        //都得从数据库里面取值判断好吧
                        if (codeBaseDao.getByVersion(codeBaseOne.getVersion()) != null) {
                            continue;
                        }
                        Long eid = null;
                        result = false;
                        ArrayList<CodeBase> listOne = new ArrayList<>();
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
                                    if (Math.abs(1.000000d - similarity) <= CodeSimilarityErrorConstant.SIMILARITY_ERROR) {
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
                                    //相似度为100
                                    if (Math.abs(1.000000d - similarity) <= CodeSimilarityErrorConstant.SIMILARITY_ERROR) {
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
                                Exercise exercise = exerciseDao.getExerciseByEid(code.getVersion().intValue());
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
                    }
                    log.info("题目 {} 已经建立代码完成!", pid);
                }
            }
             }
        }
    catch(Exception e){
            log.error(e.getMessage());
            return ResultDto.buildSimpleErrorMessage("代码库建立出错!");
        }
        return ResultDto.buildSuccessMessage("全部题目的代码库已经建立完毕!");
    }



    //TODO:改为多线程执行，不然速度实在是太慢了，这得跑到什么时候。。。。
    @Override
    public ResultDto batchInspection() {
        List<List<Integer>> res = new ArrayList<>();
        List<Integer> allPid = questionDao.getAllPid();
        int size = allPid.size()/8;
        new Thread(new Runnable() {
            @Override
            public void run() {
                batchInspectionOfsingle(allPid.subList(0,size+1));
            }
        }).start();
        new Thread(new Runnable() {
            @Override
            public void run() {
                batchInspectionOfsingle(allPid.subList(size+1,2*size+1));
            }
        }).start();
        new Thread(new Runnable() {
            @Override
            public void run() {
                batchInspectionOfsingle(allPid.subList(2*size+1,3*size+1));
            }
        }).start();
        new Thread(new Runnable() {
            @Override
            public void run() {
                batchInspectionOfsingle(allPid.subList(3*size+1,4*size+1));
            }
        }).start();
        new Thread(new Runnable() {
            @Override
            public void run() {
                batchInspectionOfsingle(allPid.subList(4*size+1,5*size+1));
            }
        }).start();
        new Thread(new Runnable() {
            @Override
            public void run() {
                batchInspectionOfsingle(allPid.subList(5*size+1,6*size+1));
            }
        }).start();
        new Thread(new Runnable() {
            @Override
            public void run() {
                batchInspectionOfsingle(allPid.subList(6*size+1,7*size+1));
            }
        }).start();
        new Thread(new Runnable() {
            @Override
            public void run() {
                batchInspectionOfsingle(allPid.subList(7*size+1,8*size));
            }
        }).start();
        return ResultDto.buildSuccessMessage("全部题目的代码库已经建立完毕!");
    }




    //增量检测
    //获取最高相似度以及增加对应代码版本权重
    @Override
    public void  incrementalDetection(Long eid) {
       try {
           //判断是否存在相似度为100的结果，true为有，false为无
           boolean tag = false;
           Long weight = 0L;
           Long maxSimilarity = 0L;
           Long mostSimilarVersion = 0L;
           HashMap<String, Object> map = null;
           map = new HashMap<>();
           //获取新增的exercise
           Exercise exercise = exerciseDao.getExerciseContent(eid);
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
                        maxSimilarity=new Double(similarity * 100).longValue();
                        tag = true;
                        // return  ResultDto.buildSuccessResult("抄袭他人！",new Double(similarity * 100).longValue());
                    }
                    else {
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
                if (!tag) {
                    codeBase.setWeight(weight);
                    codeBase.setMostSimilarityVersion(mostSimilarVersion);
                    codeBase.setMostSimilarity(maxSimilarity);
                }
                codeBaseDao.insert(codeBase);
                log.info("Eid为{}代码检测完毕!",codeBase.getVersion());
            }
       }catch (Exception  o){
           o.printStackTrace();
        }

   }






    /**
     * 获取相同代码下最早通过的version
     * @param exercises
     */
     private  Long getEarliestEid(List<Exercise> exercises){
         //自定义对比时间
         String s ="2050-12-12 00:00:00";
         Long eid=0L;
         Integer sign=-1;
         try {
             SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
             Date date = simpleDateFormat.parse(s);
             for(int i=0;i<exercises.size();i++){
                 if(exercises.get(i).getFirstPastTime().before(date)){
                     date=exercises.get(i).getFirstPastTime();
                     sign=i;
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
     * @return
     */

     private double codeComparision(String fpc1,String fpc2 ){
         double similarity=0.0d;
         try {
             String answer1 = DocumentHelper.parseText(fpc1).getRootElement().getText();
             String answer2=DocumentHelper.parseText(fpc2).getRootElement().getText();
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
         return  similarity;
     }




    @Override
    protected void setBaseDao() {
        this.baseDao= codeBaseDao;
    }
}
