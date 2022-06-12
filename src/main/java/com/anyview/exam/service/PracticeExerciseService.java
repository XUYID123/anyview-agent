package com.anyview.exam.service;

import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Practice;
import com.anyview.entity.PracticeExerciseScore;
import com.anyview.entity.PracticeQuestionExercise;
import com.anyview.service.BaseService;
import com.github.pagehelper.PageInfo;
import org.springframework.web.multipart.MultipartFile;

import java.io.OutputStream;
import java.util.List;

/**
 * @author Makonike
 * @date 2021-11-21 11:16
 **/
public interface PracticeExerciseService extends BaseService<Long, Practice> {

    /**
     * 提交练习 提交的时候直接覆盖上一次的提交
     * @param practiceId 练习id
     * @param practiceQuestionExercises 学生答案
     * @param studentId 学生id
     * @return resultDto
     */
    ResultDto<?> submit(Long practiceId, List<PracticeQuestionExercise> practiceQuestionExercises, Long studentId);

    /**
     * 封装分页查询结果列表
     * @param pageable 分页数据
     * @return 查询结果列表
     */
    PageInfo<?> findStudentPracticeList(AnyviewPageable pageable);

    /**
     * 获取学生练习的答案
     * @param practiceId 练习id
     * @param studentId 学生id
     * @return 获取学生练习的答案
     */
    List<PracticeQuestionExercise> getList(Long practiceId, Long studentId);

    /**
     * 获取自己的分数表
     * @param practiceId 练习id
     * @return 分数表
     */
    ResultDto<PracticeExerciseScore> getScoreInfo(Long practiceId);

    /**
     * 获取练习状态
     * @param practiceId 练习id
     * @return 状态码
     */
    ResultDto<?> getPracticeStatus(Long practiceId);

    /**
     * 为解答题添加附件
     * 只能加压缩包 2022年5月23日22:26:15
     * @param exerciseId 练习题答案id
     * @param file       附件
     * @param user       操作用户
     * @return 结果
     */
    ResultDto<?> saveAttachmentForContent(Long exerciseId, MultipartFile file, UserInfo user);

    /**
     * 读取附件内容并校验
     * @param time          当前时间
     * @param fileName      文件名
     * @param outputStream  输出流
     */
    void readFile(String time, String fileName, OutputStream outputStream);

    /**
     * 获取一个练习的附件信息
     * @param practiceId 练习id
     * @param userInfo   操作用户
     * @return 附件信息
     */
    ResultDto<?> getArchiveForPractice(Long practiceId, UserInfo userInfo);

    /**
     * 获取一道解答题的附件信息
     * @param exerciseId 练习答案id
     * @param userInfo  用户
     * @return 附件信息
     */
    ResultDto<?> getArchiveForExercise(Long exerciseId, UserInfo userInfo);

    /**
     * 删除附件
     * @param time      时间
     * @param fileName  附件名
     * @return 响应结果
     */
    ResultDto<?> deleteArchive(String time, String fileName);
}
