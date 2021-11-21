package com.anyview.exam.controller;

import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Practice;
import com.anyview.exam.service.PracticeExerciseService;
import com.anyview.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * @author Makonike
 * @date 2021-11-21 12:19
 **/
@RestController
@RequestMapping("/practiceExercise")
public class PracticeExerciseController {

    @Autowired
    private PracticeExerciseService practiceExerciseService;

    /**
     * 学生查询自己的练习（可根据课程筛选）
     * @param pageable 分页包装数据
     * @param courseArrangeId 课程编排id
     * @param token token
     * @param sortPropertyName 排序字段
     * @param sortRule 排序规则
     * @return 学生自己的练习
     */
    @GetMapping("/list")
    public ResultDto<AnyviewPageInfo<Practice>> list(AnyviewPageable pageable, @RequestParam(required = false) Integer courseArrangeId,
                                          @RequestHeader("token") String token,
                                          String sortPropertyName, String sortRule){
        UserInfo user = JwtUtil.getCurrentUser(token);
        Map<String, Object> map = new HashMap<>(4);

        map.put("sortPropertyName", sortPropertyName);
        map.put("sortRule", sortRule);
        map.put("courseArrangeId", courseArrangeId);
        map.put("studentId", user.getId());
        pageable.setParams(map);
        return ResultDto.buildSuccessData(new AnyviewPageInfo<>(practiceExerciseService.findByPage(pageable).getList()));
    }


}
