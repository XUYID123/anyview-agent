package com.anyview.test.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("test_cheat_report")
public class CheatReport {
    private Integer id;
    private Integer sid;
    private Integer cid;
    private Integer pid;
    private Integer testId;
    private String type;
    private Long createdTime;

}