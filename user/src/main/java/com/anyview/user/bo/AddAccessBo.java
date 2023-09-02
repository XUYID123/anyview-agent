package com.anyview.user.bo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author wjh
 * @date 2021/11/22 23:31
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AddAccessBo {

    /**
     * 接口权限id
     */
    private Long accessId;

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

    public AddAccessBo(String url, String description, List<Long> roleIds) {
        this.url = url;
        this.description = description;
        this.roleIds = roleIds;
    }
}
