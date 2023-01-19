package com.anyview.exercise.service.score.grader;

import com.anyview.exercise.entity.ExerciseScoringCriteria;
import com.anyview.exercise.util.complexityCalculations.Topsis;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class QualityGrader2 {

    private List<ExerciseScoringCriteria> list;

    private float highScore;

    private float lowScore;

    public static QualityGrader2 setupPass(List<ExerciseScoringCriteria> list, float highScore, float lowScore) {
        QualityGrader2 qualityGrader2 = new QualityGrader2();
        qualityGrader2.list = list;
        qualityGrader2.highScore = highScore;
        qualityGrader2.lowScore = lowScore;
        return qualityGrader2;
    }


    public Map<Long,Float> score(Set<Long> eids) {
        if (list == null || list.isEmpty()) {
            return null;
        }
        Map<Long,Float> map = new HashMap<>();
        double[] qualityScore = new Topsis(list.size(), 7, asArray(list)).getScore();
        float dif = highScore - lowScore;
        for (int i = 0; i < list.size(); i++) {
            if (eids.contains(list.get(i).getEid())){
                double d = qualityScore[i]*dif+lowScore;
                map.put(list.get(i).getEid(), (float) d);
            }
        }
        return map;
    }

    private double[][] asArray(List<ExerciseScoringCriteria> list) {
        double[][] array = new double[7][list.size()];
        for (int i = 0; i < list.size(); i++) {
            ExerciseScoringCriteria e = list.get(i);
            array[0][i] = e.getCyclomaticComplexity();
            array[1][i] = e.getDataStructureComplexity();
            array[2][i] = e.getFaninFanoutComplexity();
            array[3][i] = e.getHalsteadComplexity();
            array[4][i] = e.getNestedComplexity();
            array[5][i] = e.getTimeComplexity();
            array[6][i] = e.getSpaceComplexity();
        }
        return array;
    }


}
