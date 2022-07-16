package com.anyview.user.bo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * @author wjh
 * @date 2021/11/22 23:31
 * @Package com.anyview.user.bo
 */
@Data
@AllArgsConstructor
public class AddAccessBo {
    /**
     * 权限
     */
    private String url;
    /**
     * 权限描述
     */
    private String description;
    /**
     * 该权限的拥有者
     */
    private List<Long> roleIds;
}
