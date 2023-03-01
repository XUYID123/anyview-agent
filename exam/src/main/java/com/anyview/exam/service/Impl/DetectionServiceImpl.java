package com.anyview.exam.service.Impl;

import com.anyview.dao.PracticeQuestionDao;
import com.anyview.dao.PracticeQuestionDetectionDao;
import com.anyview.entity.*;
import com.anyview.exam.service.DetectionService;
import com.anyview.utils.similarCalculations.AnyviewC;
import com.anyview.utils.similarCalculations.GSTGeneral;
import com.anyview.utils.similarCalculations.RowSelected;
import lombok.extern.slf4j.Slf4j;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;

/**
 * @author HONOR
 * @date 2023/2/9 20:39
 */
@Service
@Slf4j
public class DetectionServiceImpl implements DetectionService {
    @Resource
    private PracticeQuestionDetectionDao practiceQuestionDetectionDao;

    @Resource
    private PracticeQuestionDao practiceQuestionDao;

    @Override
    public Boolean isValidDetection(PracticeQuestionExercise pqe) {
        //题目函数头
        String right = "";
        //学生答案
        String detection = "";
        Element element1 ;
        Element element2 ;

        String temp = practiceQuestionDao.find(pqe.getPracticeQuestionId()).getQuestionStem();
        element1 = Jsoup.parse(temp).getAllElements().first();
        element2 = Jsoup.parse(pqe.getExerciseContent()).getAllElements().first();
        //获取题目函数头和学生答案
        if (element1 != null && element2 != null) {
            String text = element1.text();
            detection = element2.text();
            char[] chars = text.toCharArray();
            int i = chars.length - 1;
            for (; i >= 0; i--) {
                // 是中文字符或句号就停止
                if (String.valueOf(chars[i]).matches("[\u4e00-\u9fa5|。]")) {
                    break;
                }
            }
            for (; i < chars.length; i++) {
                if (String.valueOf(chars[i]).matches("[a-zA-Z]")) {
                    break;
                }
            }
            right = text.substring(i);
        }
        if ("".equals(right)) {
            return false;
        }
        return detection.contains(right);
    }

    @Override
    public void detectPracticeQuestion(PracticeQuestionExercise pqe, Long id) {
        HashMap<String, Object> map = new HashMap<>();
        long maxSimilarity = 0L;
        int mostSimilarDetection = 0;
        boolean tag = false;
        PracticeQuestionDetection questionDetection = new PracticeQuestionDetection(null, pqe.getPracticeQuestionId(), id, pqe.getExerciseContent(), 0L, 1, 0L, 0L, 1);
        map.put("practiceQuestionId", pqe.getPracticeQuestionId());
        map.put("enable", 1);
        map.put("sample", 1);
        map.put("sortRule", "DESC");
        map.put("sortRuleName", "weight");
        List<PracticeQuestionDetection> detections = practiceQuestionDetectionDao.findByParams(map);
        if (detections.size() <= 0) {
            practiceQuestionDetectionDao.insert(questionDetection);
            log.info("PracticeQuestionExerciseId为{}代码检测完毕!", id);
        } else {
            try {
                for (int i = 0; i < detections.size() && !tag; i++) {
                    double similarity = codeComparision(pqe.getExerciseContent(), detections.get(i).getExerciseContent());
                    //相似度为100时
                    if (Math.abs(1.000000d - similarity) < 0.01d) {
                        tag = true;
                        maxSimilarity = 100L;
                        mostSimilarDetection = i;
                        detections.get(i).setWeight(detections.get(i).getWeight() + 1);
                    } else {
                        //获取最大相似度的对应的版本
                        if (maxSimilarity < new Double(similarity * 100).longValue()) {
                            //取较大的相似度
                            maxSimilarity = new Double(similarity * 100).longValue();
                            mostSimilarDetection = i;
                        }
                    }
                }
                if (!tag) {
                    //不存在相似度100%
                    questionDetection.setMostSimilarity(maxSimilarity);
                    questionDetection.setMostSimilarityVersion(detections.get(mostSimilarDetection).getVersion());
                    practiceQuestionDetectionDao.insert(questionDetection);
                } else {
                    //增加 sample为0的数据
                    questionDetection.setSample(0);
                    questionDetection.setMostSimilarity(maxSimilarity);
                    questionDetection.setMostSimilarityVersion(detections.get(mostSimilarDetection).getVersion());
                    practiceQuestionDetectionDao.insert(questionDetection);
                    //修改权重
                    practiceQuestionDetectionDao.update(detections.get(mostSimilarDetection));
                }
                log.info("PracticeQuestionExerciseId为{}代码检测完毕!", id);
            } catch (Exception exception) {
                log.error("PracticeQuestionExerciseId为{}代码检测失败!", id);
            }
        }
    }

    /**
     * 一对一代码相似度比对获取值
     *
     * @return
     */
    private double codeComparision(String fpc1, String fpc2) {
        double similarity = 0.0d;
        try {
            Element element1 = Jsoup.parse(fpc1).getAllElements().first();
            Element element2 = Jsoup.parse(fpc2).getAllElements().first();
            if (element1 != null && element2 != null) {
                String answer1 = element1.text();
                String answer2 = element2.text();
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
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return similarity;
    }
}
