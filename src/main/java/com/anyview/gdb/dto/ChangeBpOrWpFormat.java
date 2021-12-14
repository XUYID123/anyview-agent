package com.anyview.gdb.dto;

        import lombok.AllArgsConstructor;
        import lombok.Data;
        import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChangeBpOrWpFormat {
    //多个断点、观察点以英文逗号分隔
    private String addPoints; //增加的断点或观察点
    private String delPoints; //删除的断点或观察点
    private Integer eID;
    private Boolean isTeacher;
}
