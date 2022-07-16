package com.anyview.exercise.service.score.grader;

import com.anyview.entity.Exercise;

public abstract class QualityGrader extends BaseGrader {

    public static QualityGrader setupPass() {
        return new AutoQualityPass();
    }

    public static QualityGrader setupNoPass() {
        return new AutoQualityNoPass();
    }

    private static class AutoQualityPass extends QualityGrader {
        /**
         * TODO: 改写成质量分的评分标准
         * @param exercise 待评分做题
         * @return 质量分
         */
        @Override
        public float score(Exercise exercise) {
            return 0;
        }

        // TODO 以下方法需要被填充，或者改写成类

        /**
         * TODO: 代码可读性
         * <br/> <a href="https://www.freesion.com/article/9744817071/">认知复杂度</a>> <br/>
         * <a href="https://docs.codeclimate.com/docs/cognitive-complexity">code-climate</a>>
         * @param code 代码
         * @return 分数[0,100]
         */
        private Float readabilityAlgorithm(String code) {
            return 0f;
        }

        /**
         * TODO: 软件复杂度算法
         * @param code 代码
         * @return 分数[0,100]
         */
        private Float softwareComplexityAlgorithm(String code) {
            // TODO 程序长度复杂度、圈复杂度、嵌套复杂度、扇入（待定）/扇出复杂度、数据流复杂度、数据结构复杂度、面向对象复杂度（待定）
            return 0f;
        }

        /**
         * TODO: 时间复杂度算法
         * @param code 代码
         * @return 分数[0,100]
         */
        private Float timeComplexityAlgorithm(String code) {
            return 0f;
        }

        /**
         * TODO: 空间复杂度算法
         * @param code 代码
         * @return 分数[0,100]
         */
        private Float spatialComplexityAlgorithm(String code) {
            return 0f;
        }
    }

    private static class AutoQualityNoPass extends QualityGrader {
        @Override
        public float score(Exercise exercise) {
            // 暂定未通过的质量分为0
            return 0;
        }
    }
}
