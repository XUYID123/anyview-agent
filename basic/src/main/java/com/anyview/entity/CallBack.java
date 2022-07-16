package com.anyview.entity;

import java.util.List;

/**
 * 回调接口，生成完报告时调用
 * @Author hwy
 * @Date 2021/4/8
 */

public interface CallBack {

    void endCalculater(List<BatchDetectionResult> batchDetectionResults,
                       List<DetectionResult> drs);

    void endReport();

}
