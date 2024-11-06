package com.anyview.test.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * @author 郭程朗
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("exercisetable")
public class Exercise {
    /*
    * EID
bigint

作业答案ID
SID
int

学生ID
VID
int

作业表ID
PID
int

题目ID
CID
int

班级ID
Kind
int

是否通过（1：是，2：否）
EContent
longtext


答案内容,采用XML格式

firstPastCode
text

首次通过时的学生答案代码，采用XML格式
EComment

text

教师批注，采用XML格式
AccumTime
int

完成该题所用的所有时间，以秒为单位
Score
float
0.00
得分
RunErrCount
int

运行错误次数
RunRightCount
int

运行正确次数
CmpCount
int

编译次数
CmpRightCount
int

编译正确次数
CmpErrorCount
int

编译错误次数
FirstPastTime
datetime

首次通过时间
LastTime
datetime

最后提交时间
CreateTime
datetime

创建时间
Enabled

int
1

是否删除（0：是，1：否）
qualityScore
float

质量分
processScore
float

过程分
lastPastCode
longtext

上一次（最近一次）通过的学生答案代码，采用XML格式
RightDataCount
int

正确数据组数
ErrorDataCount
int

错误数据组数
errorOrder

json


未通过的测试数据集合
breakpoints
json

断点信息
watchpoints
json

观察点信息
ExceptionCount
int

出现程序运行时异常的次数
ManualQualityScore
tinyint

该题目的质量分：1:表示结果为手动输入；0：表示结果为自动计算；
2：表示分数被固定，无法修改（当对应学生的scoretable的programScore被评分时）
ManualProcessScore

tinyint

该题目的过程分：1:表示结果为手动输入；0：表示结果为自动计算；
2：表示分数被固定，无法修改（当对应学生的scoretable的programScore被评分时）
randomUpdateTime
datetime

随机值的更新时间
random

bigint

产生某道题目的随机数时，所采用的随机数种子
ExerciseStatus
tinyint

0

习题的状态：0:表示未完成（未开始做题）；1：表示进行中2：表示已完成
examCode
text

作业计划类型：0：作业；1：强制测验；2：非强制测验
commentStatus
tinyint

评语状态，0-新评语 1-已读评语 NULL-没有评语（？）
maximum_similarity
init
-1
最大相似度
most_similar_version
bigint

最高相似度版本
    * */
    @TableId(value = "EID", type = IdType.AUTO)
    private Long eid;
    @TableField("SID")
    private Integer sid;
    @TableField("CID")
    private Integer cid;
    @TableField("VID")
    private Integer vid;
    @TableField("PID")
    private Integer pid;
    @TableField("Kind")
    private Integer kind;
    @TableField("EContent")
    private String eContent;
    @TableField("firstPastCode")
    private String firstPastCode;
    @TableField("EComment")
    private String eComment;
    @TableField("AccumTime")
    private Integer accumTime;
    @TableField("Score")
    private Double score;
    @TableField("RunErrCount")
    private Integer runErrCount;
    @TableField("RunRightCount")
    private Integer runRightCount;
    @TableField("CmpCount")
    private Integer cmpCount;
    @TableField("CmpRightCount")
    private Integer cmpRightCount;
    @TableField("CmpErrorCount")
    private Integer cmpErrorCount;
    @TableField("FirstPastTime")
    private Date firstPassTime;
    @TableField("LastTime")
    private Date lastTime;
    @TableField("CreatTime")
    private Date createTime;
    @TableLogic
    @TableField("Enabled")
    private Integer enabled;
    @TableField("qualityScore")
    private Double qualityScore;
    @TableField("processScore")
    private Double processScore;
    @TableField("lastPastCode")
    private String lastPastCode;
    @TableField("RightDataCount")
    private Integer rightDataCount;
    @TableField("ErrorDataCount")
    private Integer errorDataCount;
    @TableField("errorOrder")
    private String errorOrder;
    @TableField("breakpoints")
    private String breakPoints;
    @TableField("watchpoints")
    private String watchPoints;
    @TableField("ExceptionCount")
    private Integer exceptionCounts;
    @TableField("ManualQualityScore")
    private Byte manualQualityScore;
    @TableField("ManualProcessScore")
    private Byte manualProcessScore;
    @TableField("randomUpdateTime")
    private Date randomUpdateTime;
    private Long random;
    @TableField("ExerciseStatus")
    private Byte exerciseStatus;
    @TableField("examCode")
    private String examCode;
    @TableField("commentStatus")
    private Byte commentStatus;
    private Integer maximumSimilarity;
    private Long mostSimilarVersion;
}
