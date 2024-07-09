package com.anyview.gdb.service.impl;

import com.alibaba.fastjson.JSON;
import com.anyview.dao.*;
import com.anyview.dto.ResultDto;
import com.anyview.entity.CourseDesignCodeContent;
import com.anyview.entity.CourseDesignExercise;
import com.anyview.gdb.dto.CourseDesignCodeInfo;
import com.anyview.gdb.service.CourseDesignExerciseService;
import com.anyview.gdb.utils.XMLUtil;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfoNew;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.annotations.Param;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;
import java.util.List;
import java.util.Optional;

import static com.anyview.gdb.constant.DebugConstants.COMMA;
import static com.anyview.gdb.constant.DebugConstants.DelConstants.CANNOT_DEL;

/**
 * @author 王子晴
 * @create 2023-10-23-13:11
 */
@Service
@Slf4j
public class CourseDesignExerciseServiceImpl implements CourseDesignExerciseService {

    @Resource
    private CourseDesignQuestionDao courseDesignQuestionDao;

    @Resource
    private CourseDesignExerciseDao courseDesignExerciseDao;

    @Resource
    private CourseDesignCodeContentDao courseDesignCodeContentDao;

    @Resource
    private RabbitTemplate rabbitTemplate;


    @Override
    public ResultDto<?> saveRunResult(Data data, CourseDesignExercise courseDesignExercise) {
        return null;
    }

    @Override
    public ResultDto<List<CourseDesignCodeContent>> getCode(Long courseDesignExerciseId) {
        return ResultDto.buildSuccessData(courseDesignCodeContentDao.queryAllCourseDesignExerciseByCourseDesignExerciseId(courseDesignExerciseId));

    }

    @Override
    public ResultDto<?> deleteExerciseAllCodeContent(Long courseDesignExerciseId) {
        if (courseDesignCodeContentDao.deleteAllCourseDesignCodeContentByExerciseId(courseDesignExerciseId) < 0) {
            return ResultDto.buildSimpleErrorMessage("删除代码信息失败 courseDesignExerciseId: " + courseDesignExerciseId);
        }
        return ResultDto.buildSuccessResult();
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public ResultDto<?> saveCode(Long courseDesignExerciseId, List<CodingFileInfoNew> codeInfo, Boolean isTeacher) {

        if (isTeacher) {
            return ResultDto.buildSimpleErrorMessage("保存失败，您没有权限修改并保存代码");
        }

        List<CourseDesignCodeContent> codeContentList = courseDesignCodeContentDao.queryAllCourseDesignExerciseByCourseDesignExerciseId(courseDesignExerciseId);

        for (CodingFileInfoNew info : codeInfo) {
            // 修改代码的逻辑
            // 寻找数据库中与info.path相同的数据
            Optional<CourseDesignCodeContent> codeContentOptional = codeContentList.stream().filter(codeContent -> codeContent.getPath().equals(info.getPath())).findAny();
            if (codeContentOptional.isPresent()) {
                CourseDesignCodeContent content = codeContentOptional.get();
                // 匹配到数据库中有相同的文件名数据 从codeContentList删除，之后要从数据库中删除codeContentList多出来的数据
                codeContentList.remove(content);
                // 断点或者代码信息不相同才更新
                try {
                    if (JSON.toJSONString(info.getBreakPoints().split(COMMA)).equals(content.getBreakpoint()) && new XMLUtil().stringToXML_String(info.getCodeContent()).equals(content.getEContent())) {
                        continue;
                    }
                } catch (TransformerConfigurationException e) {
                    e.printStackTrace();
                    // 回滚
                    TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                    return ResultDto.buildSimpleErrorMessage("保存代码失败");
                }
                // 格式转换 info 2 content
                ResultDto<?> result = codingFileInfo2CodeContent(courseDesignExerciseId, info, content);
                // 判断转换结果
                if (result.isErrorResult()) {
                    return result;
                }
                // 更新
                if (courseDesignCodeContentDao.updateCourseDesignCodeContent(content) <= 0) {
                    // 更新失败
                    // 回滚
                    TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                    return ResultDto.buildSimpleErrorMessage("保存代码失败");
                }
            }
            // 插入逻辑
            else {
                CourseDesignCodeContent codeContent = new CourseDesignCodeContent();
                //查找是否有同名文件
                CourseDesignCodeContent selectedCodeContent =  courseDesignCodeContentDao.queryCourseDesignExerciseByCourseDesignExerciseIdAndPath(courseDesignExerciseId, info.getPath());
                if(selectedCodeContent != null){
                    return ResultDto.buildSimpleErrorMessage("已存在同名文件");
                }
                // 格式转换 info 2 content
                ResultDto<?> result = codingFileInfo2CodeContent(courseDesignExerciseId, info, codeContent);
                //文件名格式校验
                String newPath = validateStringFormat(codeContent.getPath());
                if(!newPath.equals(codeContent.getPath())){
                    codeContent.setPath(newPath);
                }
                // 判断转换结果
                if (result.isErrorResult()) {
                    return result;
                }
                if (courseDesignCodeContentDao.insertCourseDesignCodeContent(codeContent) <= 0) {
                    // 回滚
                    TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                    return ResultDto.buildSimpleErrorMessage("保存代码失败");
                }
                System.out.println("  codeContent1 = " + codeContent.getPath() + "   " + codeContent.getCanDel());
            }
        }
        // 删除逻辑
        for (CourseDesignCodeContent codeContent : codeContentList) {
            if(codeContent.getCanDel().equals(0)){
                return ResultDto.buildSimpleErrorMessage("不能删除文件"+codeContent.getPath());
            }
            courseDesignCodeContentDao.deleteByCourseDesignCodeContentId(codeContent.getCodeContentId());
        }
        return ResultDto.buildSuccessResult();
    }

    public static String validateStringFormat(String str) {
        int firstIndex = str.indexOf(".");
        int secondIndex = str.indexOf(".", firstIndex + 1);

        if (secondIndex != -1) {
            return str.substring(0, firstIndex) + str.substring(secondIndex);
        } else {
            return str;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseDesignExercise getExercise(Long courseDesignExerciseId) {
        CourseDesignExercise courseDesignExercise = courseDesignExerciseDao.getExerciseByEid(courseDesignExerciseId);
        courseDesignExercise.setCodeContentList(courseDesignCodeContentDao.queryAllCourseDesignExerciseByCourseDesignExerciseId(courseDesignExerciseId));
        return courseDesignExercise;
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public CourseDesignExercise getDetailCourseDesignExercise(Long courseDesignExerciseId) {
        List<CourseDesignCodeContent> codeContentList = courseDesignCodeContentDao.queryAllCourseDesignExerciseByCourseDesignExerciseId(courseDesignExerciseId);
        CourseDesignExercise courseDesignExercise = courseDesignExerciseDao.getExerciseByEid(courseDesignExerciseId);
        courseDesignExercise.setCodeContentList(codeContentList);
        return courseDesignExercise;
    }

    @Override
    public ResultDto<?> updateDetailCourseDesignExercise(CourseDesignExercise courseDesignExercise) {
        return null;
    }

    @Override
    public ResultDto<Void> saveWatchPoint(CourseDesignExercise courseDesignExercise) {
        courseDesignExerciseDao.saveWatchPoints(courseDesignExercise);
        return ResultDto.buildSuccessResult();
    }

    @Override
    public int getQuestionLanguageByExerciseId(@Param("exerciseId") long courseDesignExerciseId) {
        return courseDesignQuestionDao.findLanguageByExerciseId(courseDesignExerciseId);
    }

    private ResultDto<?> codingFileInfo2CodeContent(Long labExerciseId, CodingFileInfoNew info, CourseDesignCodeContent content) {
        content.setCourseDesignExerciseId(labExerciseId);
        try {
            content.setEContent(new XMLUtil().stringToXML_String(info.getCodeContent()));
        } catch (TransformerConfigurationException e) {
            e.printStackTrace();
            // 回滚
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return ResultDto.buildSimpleErrorMessage("保存代码失败");
        }
        Optional.ofNullable(info.getBreakPoints())
                .ifPresent(
                        breakPoints -> content.setBreakpoint(JSON.toJSONString(breakPoints.split(COMMA)))
                );
        content.setPath(info.getPath());
        content.setCanDel(info.getCanDel());
        return ResultDto.buildSuccessResult();
    }


    /**
     * 删除学生自己创建的文件
     *
     * @param courseDesignExerciseCodeInfo 文件信息
     * @return 统一返回
     */
    public ResultDto<?> delFileCreatedByStu(CourseDesignCodeInfo courseDesignExerciseCodeInfo) {

        List<CodingFileInfoNew> codingFileInfoNewList = courseDesignExerciseCodeInfo.getCodeInfo();

        //一次只能删除一条记录
        if (codingFileInfoNewList.size() > 1) {
            return ResultDto.buildImportantErrorMessage("一次只能删除一条记录");
        }

        //根据做题id和文件名查找该文件数据
        CodingFileInfoNew codingFileInfoNew = codingFileInfoNewList.get(0);
        CourseDesignCodeContent courseDesignCodeContent = courseDesignCodeContentDao.queryCourseDesignExerciseByCourseDesignExerciseIdAndPath(courseDesignExerciseCodeInfo.getCourseDesignExerciseId(), codingFileInfoNew.getPath());

        if (courseDesignCodeContent == null) {
            return ResultDto.buildSimpleErrorMessage("没有该文件，请刷新后重试");
        }

        if (courseDesignCodeContent.getCanDel().equals(CANNOT_DEL)) {
            return ResultDto.buildImportantErrorMessage("该文件不可删除");
        } else {
            if (courseDesignCodeContentDao.deleteByCourseDesignCodeContentId(courseDesignCodeContent.getCodeContentId()) <= 0) {
                return ResultDto.buildSimpleErrorMessage("删除失败，请重试");
            }
        }

        return ResultDto.buildSuccessResult();
    }

}
