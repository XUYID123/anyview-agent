package com.anyview.entity;

import com.anyview.constants.QuestionEnum;
import com.anyview.constants.SchemeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 学生答案
 * @author fzw
 * @date 2021-11-03 20:26
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PracticeQuestionExercise implements AnyviewEntity {

    private Long id;

    private Long studentId;

    /** 练习内容id, 希望用 practiceQuestionId 代替 */
    @Deprecated
    private Long practiceContentId;

    /** 练习题id **/
    private Long practiceQuestionId;

    /** 答案 - 使用json传递 */
    private String exerciseContent;

    /** 该题得分 */
    private Integer score;

    /** 提交时间 */
    private Date submitTime;

    /** 标记是否已批改: 0-未批改 1-已批改 **/
    private Integer isCorrect;

    /** 批改时间 **/
    private Date correctTime;

    private Boolean enabled = true;

    /* =========== 以下为非数据库字段 ============ */

    /** 是否暂存: 暂存后可以继续提交，否则表示正式提交，只能提交一次，并且立即给出正确答案 **/
    private Boolean isTempSaved = false;

    /**
     * 练习内容
     * 具体包括：所属练习id、所属练习题id、该题最大分值
     */
    private PracticeContent practiceContent;

    /** 选择题选项 TODO: usage **/
    private List<OptionSelect> optionSelects;

    /** 该练习题携带的附件，一个练习题可以携带多个附件 **/
    private List<FileWithExerciseAttachment> fileWithExerciseAttachments;

    private PracticeQuestionSolution practiceQuestionSolution;

    public Boolean isSelect(Integer value) {
        return QuestionEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue().equals(value) || QuestionEnum.practiceQuestionTypeEnum.MULTIPLE_CHOICE.getValue().equals(value);
    }

    public static Integer  calculateScore(List<Boolean> stuContent , List<Boolean> standardAnswers,Integer totalScore){
        if(stuContent.isEmpty()) {
            return 0;
        }
        int right=0,error=0,totalTrue=0;
        for (int i = 0; i < standardAnswers.size(); i++) {
            if(standardAnswers.get(i).equals(true)) {
                totalTrue++;
            }
            if(standardAnswers.get(i).equals(true) && stuContent.get(i).equals(standardAnswers.get(i))) {
                right++;
            }else if(stuContent.get(i).equals(true)){
                error++;
            }
        }
        int k1,k2=0,k3,k;
        k1=right*totalScore/totalTrue;
        if(standardAnswers.size()-totalTrue!=0) {
            k2=error*totalScore/(standardAnswers.size()-totalTrue);
        }
        k3=(totalTrue-right)*totalScore/totalTrue;
        k=k1-k2-k3;
        return Math.max(k, 0);
    }
}
