package com.anyview.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Makonike
 * @date 2022-08-30 16:59
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("practice_qrcode")
public class PracticeQrCode {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField(value = "practice_id")
    private Long practiceId;

    @TableField(value = "reality_name")
    private String realityName;

    @TableField(value = "prefix_url_name")
    private String prefixUrlName;

    @TableField(value = "content")
    private String content;
}
