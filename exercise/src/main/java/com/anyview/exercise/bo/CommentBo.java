package com.anyview.exercise.bo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * @author wjh
 * @date 2021/11/18 22:45
 * @Package com.anyview.exercise.bo
 */
@Data
@AllArgsConstructor
public class CommentBo {
    /**
     * 作业答案id，exercise表主键
     */
    private Long eId;
    /**
     * 该条答案的教师批注
     */
    private String comment;
}
