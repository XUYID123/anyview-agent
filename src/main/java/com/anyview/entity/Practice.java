package com.anyview.entity;

import com.anyview.entity.base.MultiRoleControllable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 教师练习
 * @author fzw
 * @date 2021-11-13 12:01
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Practice extends MultiRoleControllable {

    private Long id;

    private String name;

    private Date beginTime;

    private Date finishTime;

    private int status;

}
