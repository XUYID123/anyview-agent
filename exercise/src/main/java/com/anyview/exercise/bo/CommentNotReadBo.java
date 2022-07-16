package com.anyview.exercise.bo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * @author wjh
 * @date 2021/11/21 15:55
 * @Package com.anyview.exercise.bo
 */
@Data
@AllArgsConstructor
public class CommentNotReadBo {
    private Integer cId;
    private Integer sId;
    private List<Integer> vIds;
}
