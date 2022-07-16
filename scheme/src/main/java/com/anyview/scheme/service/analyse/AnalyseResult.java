package com.anyview.scheme.service.analyse;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author dada
 * @date 2022/3/3-14:14
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnalyseResult {
    /** 解析是否完成 */
    private boolean finished;

    /** 解析是否成功 */
    private boolean succeed;

    /** 解析任务名 */
    private String analyseName;

    /** 使用时间 */
    private long useSeconds;

    /** 任务id 其实也是开始时间的时间戳 */
    private Long taskId;

    /** 任务信息 */
    private String message;

    /** 任务类型id */
    private Integer analyseTypeId;
}
