package com.anyview.entity;

import com.anyview.dto.FileDto;
import com.anyview.entity.base.MultiRoleControllable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author Makonike
 * @date 2022-05-01 19:37
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LabQuestion extends MultiRoleControllable {

    private static final long serialVersionUID = -3315407843643487283L;

    /** ID */
    private Long id;

    /** 题目名称 */
    private String name;

    /** 章节 */
    private Integer chapter;

    /** 公开级别 */
    private Integer publicLevel;

    /** 难度 */
    private Integer difficulty;

    /** 题目类型 */
    private Integer type;

    /** 编程语言类型 */
    private Integer language;

    /** 备注 */
    private String remark;

    /** 是否递归 */
    private Integer isRecursion;

    /** 题库ID */
    private Long bankId;

    /** 题目内容 */
    private String content;

    /** 题目描述 , 对应Excel文件中Sheet: subject的内容 , 不再通过解析content属性获取 */
    private String subject;

    /** 题目的学生答案模板 , 对应Excel文件中Sheet: head的内容 , 不再通过解析content属性获取 */
    private String stuAnswer;

    /** 所属题库的名字 **/
    private String questionBankName;

    /** 使用GROUP_CONCAT()函数将题目关联的作业表的名字放入该成员变量(以逗号隔开) **/
    private String schemeNames;

    /**
     * 使用GROUP_CONCAT()函数将题目关联的知识点的名字放入该成员变量(以分号隔开)
     */
    private String knowledgePointNames;

    private List<KnowledgePoint> knowledgePointList;

    /** 使用GROUP_CONCAT()函数将题目关联的知识点的名字放入该成员变量(以分号隔开) **/
    private String specificSchools;

    /** 文件内容 **/
    private List<FileDto> files;

    /** 接收知识点的名字和编号 用于写入excel **/
    private String numberAndNameOfKnowledgePoints;

    /** 分数 **/
    private Float score;

    /** 是否被选中 */
    private Boolean selected;

    /** 题目公开学校的id字符串，逗号“,”做分割符*/
    private String schoolIdsString;

    /** 题目公开学校的id字符串，逗号“,”做分割符*/
    private List<String> schoolIds;

    @Override
    public String toString() {
        return "LabQuestion{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", chapter=" + chapter +
                ", publicLevel=" + publicLevel +
                ", difficulty=" + difficulty +
                ", type=" + type +
                ", language=" + language +
                ", remark='" + remark + '\'' +
                ", isRecursion=" + isRecursion +
                ", bankId=" + bankId +
                ", content='" + content + '\'' +
                ", subject='" + subject + '\'' +
                ", stuAnswer='" + stuAnswer + '\'' +
                ", questionBankName='" + questionBankName + '\'' +
                ", schemeNames='" + schemeNames + '\'' +
                ", knowledgePointNames='" + knowledgePointNames + '\'' +
                ", knowledgePointList=" + knowledgePointList +
                ", specificSchools='" + specificSchools + '\'' +
                ", files=" + files +
                ", numberAndNameOfKnowledgePoints='" + numberAndNameOfKnowledgePoints + '\'' +
                ", score=" + score +
                ", selected=" + selected +
                ", schoolIdsString='" + schoolIdsString + '\'' +
                ", schoolIds=" + schoolIds +
                '}';
    }
}
