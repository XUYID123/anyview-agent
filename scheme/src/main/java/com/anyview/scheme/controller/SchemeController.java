package com.anyview.scheme.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.scheme.service.*;
import com.anyview.scheme.util.SchemeApplicationHelper;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.*;


/**
 * 作业表的controller
 *
 * @author 哇卡哇卡 fzw
 */
@RestController
@RequestMapping("/scheme")
public class SchemeController {

    @Resource
    private SchemeService schemeService;

    /**
     * 列表查询
     */
    @GetMapping("/list/teacher")
    public ResultDto<?> list(
            Integer pageNumber,
            Integer pageSize,
            Integer questionType,
            String sortPropertyName,
            String sortRule,
            @RequestParam(required = false) String schoolName,
            @RequestParam(required = false) String schoolId,
            @RequestParam(required = false) String collegeName,
            @RequestParam(required = false) String collegeId,
            @RequestParam(required = false) String courseName,
            @RequestParam(required = false) String name,
            Long courseId
    ) {
        Map<String, Object> params = new HashMap<>();
        // 排序参数
        params.put("sortPropertyName", sortPropertyName);
        params.put("sortRule", sortRule);
        // 搜索框参数
        params.put("questionType", questionType);
        params.put("schoolName", schoolName);
        params.put("searchSchoolId", schoolId);
        params.put("collegeName", collegeName);
        params.put("collegeId", collegeId);
        params.put("courseName", courseName);
        params.put("name", name);
        params.put("courseId", courseId);
        // 获取当前用户信息
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        params.put("roleId", userInfo.getRoleId());
        params.put("schoolId", userInfo.getSchoolId());
        params.put("userId", userInfo.getId());
        return ResultDto.buildSuccessData(schemeService.findByPage(pageNumber, pageSize, params));
    }

    /**
     * 添加作业表
     */
    @PostMapping(CommonOperation.OPERATE + "/teacher")
    public ResultDto<?> postInsert(
            Scheme scheme,
            Long[] schoolIds
    ) throws Exception {
        // 获取当前用户信息
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        scheme.setCreatedUserData(userInfo);
        scheme.setUpdatedUserData(userInfo);
        scheme.setType(0);
        scheme.setSchoolId(userInfo.getSchoolId());
        List<Long> schoolIdList = new LinkedList<>();
        if (schoolIds != null) {
            schoolIdList = Arrays.asList(schoolIds);
        }
        return schemeService.insertScheme(scheme, schoolIdList) > 0 ? ResultDto.buildSuccessMessage("添加成功") : ResultDto.buildSimpleErrorMessage("添加失败");
    }


    /**
     * 修改作业表
     */
    @PutMapping(CommonOperation.OPERATE + "/teacher")
    public ResultDto<?> putUpdate(
            Scheme scheme,
            Long[] schoolIds
    ) throws Exception {
        // 获取当前用户信息
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        scheme.setUpdatedUserData(userInfo);
        scheme.setNewestInfo();
        scheme.setSchoolId(userInfo.getSchoolId());
        List<Long> schoolIdList = new LinkedList<>();
        if (schoolIds != null) {
            schoolIdList = Arrays.asList(schoolIds);
        }

        return schemeService.updateScheme(scheme, schoolIdList) > 0 ? ResultDto.buildSuccessMessage("修改成功") : ResultDto.buildSimpleErrorMessage("修改失败");
    }

    /**
     * 批量删除作业表
     */
    @DeleteMapping(CommonOperation.OPERATE + "/teacher")
    public ResultDto<?> delete(
            @RequestParam List<Long> schemeIds
    ) {
        if (schemeService.deleteAll(schemeIds) > 0) {
            return ResultDto.buildSuccessMessage("删除成功");
        } else {
            return ResultDto.buildErrorMessage("删除失败", false);
        }
    }

    /**
     * 查询某张作业表详细信息
     */
    @GetMapping(CommonOperation.LIST + "/teacher/{id}")
    public ResultDto<?> get(@PathVariable Long id) {
        return ResultDto.buildSuccessData(schemeService.find(id));
    }

    /**
     * 查询是否存在重名作业表
     */
    @GetMapping(CommonOperation.CHECK + "/teacher")
    public ResultDto<?> check(
            Long id,
            @RequestParam String schemeName,
            @RequestParam Long schoolId

    ) {
        //查询条件
        HashMap<String, Object> params = new HashMap<>();
        params.put("name", schemeName);
        params.put("schoolId", schoolId);

        //开始查询
        List<Scheme> schemeList = schemeService.findByParams(params);

        //如果id不为空，去掉自己
        schemeList.removeIf(e -> Objects.equals(e.getId(), id));

        // list的大小是否为0 , 大于0则表示已存在 , 否则 , 不存在
        return ResultDto.success()
                .data(schemeList.size() > 0)
                .build();
    }


}

