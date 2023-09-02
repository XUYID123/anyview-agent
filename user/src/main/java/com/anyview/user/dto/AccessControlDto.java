package com.anyview.user.dto;

import lombok.Data;

@Data
public class AccessControlDto {
    private Long accessId;

    private Long accessControlRoleId;

    private String url;

    private String description;

    private Long roleId;
}
