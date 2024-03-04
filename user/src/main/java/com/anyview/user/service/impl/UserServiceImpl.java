package com.anyview.user.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.anyview.dao.SystemModuleDao;
import com.anyview.dto.ResultDto;
import com.anyview.dto.User;
import com.anyview.entity.Student;
import com.anyview.entity.SystemModule;
import com.anyview.user.service.ManagerService;
import com.anyview.user.service.StudentService;
import com.anyview.user.service.TeacherService;
import com.anyview.user.service.UserService;
import com.anyview.user.utils.ApplicationHelper;

import com.anyview.user.utils.IpUtils;
import com.anyview.user.utils.RedisUtil;
import com.anyview.utils.AnyviewSystemUtil;
import com.anyview.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

import java.util.*;
import java.util.concurrent.TimeUnit;

import static com.anyview.constants.UserEnum.StateEnum.DISABLE;
import static com.anyview.user.utils.IpUtils.getIpAddress;
import static com.anyview.user.utils.RedisUtil.setLoginStatus;

/**
 * @author dada
 * @date 2021/4/9-11:51
 */
@Service
public class UserServiceImpl implements UserService {

    @Resource
    private RedisTemplate redisTemplate;


    @Resource
    private SystemModuleDao systemModuleDao;

    @Autowired
    private StudentService studentService;

    @Resource
    private TeacherService teacherService;

    @Resource
    private ManagerService managerService;

    @Override
    public void logout() {
        User user = ApplicationHelper.getCurrentUserEntity();

        // 设置为下线(超级管理员就没有必要整redis的了)
        if(!user.isSuperManager()){
            setLoginStatus(user, false);
        }
    }

    @Override
    public String getEmailIfAbsent(User user) {
        String email = null;
        if(user.isStudent()){
            email = studentService.find(user.getId()).getEmail();
        }
        if(user.isTeacher()){
            email = teacherService.find(user.getId()).getEmail();
        }
        if(user.isManager()){
            email = managerService.find(user.getId()).getEmail();
        }
        return email;
    }

    @Override
    public ResultDto<?> login(Long roleId, Long schoolId, String username, String password, HttpServletRequest request) {
        Map<String, Object> params = new HashMap<>();
        params.put("roleId", roleId);
        params.put("schoolId", schoolId);
        params.put("username", username);

        // 判断roleId , 确定要去哪张表查 , 获取User对象
        User user = ApplicationHelper.findByRoleIdAndParams(roleId, params);




        // 密码校验失败
        if (user == null || !user.compareInputPassword(password)) {
            return ResultDto.buildSimpleErrorMessage("用户名或密码错误");
        }

        //这里加入用户的ip地址  放到redis 过期时间为一天
        redisTemplate.opsForValue().set(user.getId().toString(), IpUtils.getIpAddress(request),1,TimeUnit.DAYS);


        // 密码校验成功
        // 如果用户为学生 判断用户状态 如果为禁用则禁止登陆
        if (user.isStudent()) {
            params.remove("roleId");
            Student student = studentService.find(params);
            if (DISABLE.getValue().equals(student.getState())) {
                return ResultDto.buildSimpleErrorMessage("该用户已被禁用");
            }
        }
        // 设置用户的登录信息(最后一次登录的时间/ip地址等)
        user.setLastLoginDate(new Date());
        // 设置用户登陆ip
        user.setLastLoginIp(getIpAddress(request));
        // 超级管理员就没有必要整redis的了
        if (!user.isSuperManager()) {
            // 更新用户的在线状态(数据库和redis)
            updateLoginStatus(user);
        }

        // 构造返回数据
        return buildLoginSuccessDataByUser(user);
    }

    @Override
    public ResultDto getTargetStudentIP(List<Integer> list) {
        Map<Integer,String> map = new HashMap<>();
        for (int i = 0; i < list.size(); i++) {
            map.put(list.get(i),(String)redisTemplate.opsForValue().get(list.get(i).toString()));
        }
        return ResultDto.buildSuccessData(map);

    }

    /**
     * 根据User对象构造响应数据
     *
     * @param user
     * @return
     */
    private ResultDto<?> buildLoginSuccessDataByUser(User user) {
        // 开始构造数据
        Map<String, Object> data = new HashMap<>();

        String token = JwtUtil.buildTokenByUser(user);


        // 侧边栏数据
        data.put("sidebarList", getSidebarListByUser(user));

        // token令牌

        data.put("token", token);

        // 姓名
        data.put("name", user.getName());

        // 学生登录成功之后(即学生端)需要的数据
        // 这是什么意思? 教师不用放 放了学生  两个user？ 这样子干嘛不搞一个isteacher
        if (user.isStudent()) {
            data.put("student", user);
        }

        data.put("user", user);

        data.put("term", AnyviewSystemUtil.getThisTerm());

        // 构建
        return ResultDto.buildSuccessData(data);
    }

    /**
     * 获取侧边栏数据
     *
     * @param user
     * @return
     */
    private List<JSONObject> getSidebarListByUser(User user) {
        List<JSONObject> jsonList = new ArrayList<>();
        List<SystemModule> moduleList = systemModuleDao.findByRoleId(user.getRoleId());
        moduleList.forEach(module -> {
            JSONObject json = new JSONObject();
            json.put("title", module.getName());
            json.put("index", module.getIndex());
            jsonList.add(json);
        });
        return jsonList;
    }

    /**
     * 更新用户的在线状态(数据库和redis)
     *
     * @param user
     */
    private static void updateLoginStatus(User user) {
        // 设置用户为在线状态(同时更新数据库和redis)
        setOnline(user);

        // 指定时间后执行
        ApplicationHelper.SCHEDULED_THREAD_POOL.schedule(() -> {

            // 如果直到token过期时, 用户没有再次进行登录(从redis中获取的Date没有发生变化), 那么就设置为下线
            if (Objects.equals(RedisUtil.getLastLoginTimeInRedis(user), user.getLastLoginTime())) {

                // 设置为null , 防止数据库修改
                user.setLastLoginIp(null);
                user.setLastLoginDate(null);

                // 设置用户为下线状态(同时更新数据库和redis)
                setOffline(user);
            }

        }, JwtUtil.EXPIRED_TIME, TimeUnit.MILLISECONDS);
    }

    /**
     * 设置为在线(同时更新数据库和redis)
     *
     * @param user
     */
    private static void setOnline(User user) {
        setLoginStatus(user, true);
    }

    /**
     * 设置为下线(同时更新数据库和redis)
     *
     * @param user
     */
    private static void setOffline(User user) {
        setLoginStatus(user, false);
    }

    /**
     * 设置这个用户的在线状态(同时更新数据库和redis)
     *
     * @param user
     * @param isSetOnline 是否在线
     * @return
     */
    private static void setLoginStatus(
            User user,
            boolean isSetOnline
    ) {
        // 1. 在redis中更新用户的状态
        RedisUtil.setLoginStatus(user, isSetOnline);

        // 2. 如果是学生 , 还需要更新在数据库中的登录状态
        if (user instanceof Student) {
            ((Student) user).setLoginStatus(isSetOnline ? 1 : 0);
            ApplicationHelper.update(user);
        }
    }
}
