package com.anyview.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 综合评分
 */
@Data
@NoArgsConstructor
public class ScoreTable implements AnyviewEntity {

	private static final long serialVersionUID = 1L;

	/** 综合评分表ID */
	private Long id;

	/** 学生ID */
	private Long sid;

	/** 作业计划表ID */
	private Long vid;

	/** 班级ID */
	private Long cid;

	/** 综合分 */
	private Float score;

	/** 卷面分 */
	private Float paperScore;

	/** 态度分 */
	private Float attitudeScore;

	/** 态度分比例 */
	private Integer proportion = 30;

	/** 排名 */
	private Integer rank = 0;

	/** 通过题数 */
	private Integer passNum;

	/** 总用时（秒） */
	private Long totalTime;

	/** 批改标志 0未批改1已批改 */
	private Integer correctFlag;

	/** 是否提交 0-未提交 1-手动提交(提前交卷) 2-自动提交 */
	private Integer isCommitted = 0;

	/** 更新者 */
	private String updater;

	/** 记录更新时间 */
	private Date updateTime;

	/** 创建者 */
	private String creater;

	/** 创建时间 */
	private Date createTime;

	/** 是否删除 */
	@JsonIgnore
	private Boolean enabled;

	private Integer manualPaperScore;

	private Integer manualAttitudeScore;


	public ScoreTable(Long sid, Long vid, Long cid) {
		this.sid = sid;
		this.vid = vid;
		this.cid = cid;
		this.isCommitted = 0;
	}

	public ScoreTable(Long sid, Long vid, Long cid, float score, float paperScore, float attitudeScore,
					  int rank, int passNum, Long totalTime, int correctFlag, String updater, Date updateTime,
					  String creater, Date createTime, boolean enabled) {
		this.sid = sid;
		this.vid = vid;
		this.cid = cid;
		this.score = score;
		this.paperScore = paperScore;
		this.attitudeScore = attitudeScore;
		this.rank = rank;
		this.passNum = passNum;
		this.totalTime = totalTime;
		this.correctFlag = correctFlag;
		this.updater = updater;
		this.updateTime = updateTime;
		this.creater = creater;
		this.createTime = createTime;
		this.enabled = enabled;
		this.isCommitted = 0;
	}

}
