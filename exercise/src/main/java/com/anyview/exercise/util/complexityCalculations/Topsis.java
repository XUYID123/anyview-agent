package com.anyview.exercise.util.complexityCalculations;

import java.util.Arrays;

public class Topsis {

    private int stuNum, comNum;

    private double[][] data;

    public Topsis(int stuNum, int comNum, double[][] data) {
        this.stuNum = stuNum;
        this.comNum = comNum;
        this.data = data;
    }

    public double[] getScore() {
        //通过topsis获取成绩
        return topsis();

    }

    private double[] topsis() {
        double[][] fArray = new double[comNum][stuNum];
        double[][] sfArray = new double[comNum][stuNum];
        //正向化
        for (int i = 0; i < comNum; i++) {
            for (int j = 0; j < stuNum; j++) {
                fArray[i][j] = 1.0 / (1 + data[i][j]);
            }
        }
        //标准化
        for (int i = 0; i < comNum; i++) {
            for (int j = 0; j < stuNum; j++) {
                sfArray[i][j] = 1 / (1 + Math.pow(Math.E, -1 * fArray[i][j]));
            }
        }

        //获取理想解和负理想解
        double[] zMax = new double[comNum];
        double[] zMin = new double[comNum];

        for (int i = 0; i < comNum; i++) {
            zMax[i] = max(sfArray[i]);
            zMin[i] = min(sfArray[i]);
        }

        //确定评价对象与正负理想解的距离
        double[] c = new double[stuNum];

        for (int i = 0; i < stuNum; i++) {
            double tmpsz = 0;
            double tmpsf = 0;
            for (int j = 0; j < comNum; j++) {
                tmpsz += (zMax[j] - sfArray[j][i]) * (zMax[j] - sfArray[j][i]);
                tmpsf += (zMin[j] - sfArray[j][i]) * (zMin[j] - sfArray[j][i]);
            }
            tmpsz = Math.sqrt(tmpsz);
            tmpsf = Math.sqrt(tmpsf);
            c[i] =(tmpsz + tmpsf)==0? 1 : tmpsf / (tmpsz + tmpsf);
        }
        return c;

    }

    private double max(double[] array) {
        double max = array[0];
        for (double i :
                array) {
            if (i > max) {
                max = i;
            }
        }
        return max;
    }

    private double min(double[] array) {
        double min = array[0];
        for (double i :
                array) {
            if (i < min) {
                min = i;
            }
        }
        return min;
    }

}
