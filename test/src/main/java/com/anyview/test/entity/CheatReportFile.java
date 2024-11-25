package com.anyview.test.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("test_cheat_report_file")
public class CheatReportFile {
    private Integer id;
    private Integer reportId;
    private String filekey;
    private String type;
}