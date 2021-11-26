package com.anyview.user.controller;

import com.alibaba.fastjson.JSONObject;
import com.anyview.dao.SystemModuleDao;
import com.anyview.dto.ResultDto;
import com.anyview.dto.User;
import com.anyview.entity.Manager;
import com.anyview.entity.Student;
import com.anyview.entity.SystemModule;
import com.anyview.user.service.*;
import com.anyview.user.utils.AnyviewSecurityUtil;
import com.anyview.user.utils.ApplicationHelper;
import com.anyview.user.utils.RedisStrongUtil;
import com.anyview.user.utils.RedisUtil;
import com.anyview.utils.AnyviewSystemUtil;
import com.anyview.utils.JwtUtil;
import org.apache.ibatis.annotations.Param;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.mail.MessagingException;
import javax.servlet.http.HttpServletRequest;
import java.util.*;
import java.util.concurrent.TimeUnit;

import static com.anyview.user.global.constant.UserConstants.FORGET_PWD_CHECK_CODE;
import static com.anyview.user.global.constant.UserConstants.UPDATE_PWD_CHECK_CODE;

/**
 * login module
 *
 * @author pyc
 */
@RestController
public class UserController {

    @Autowired
    private SystemModuleDao systemModuleDao;

    @Autowired
    private UserService userService;

    @Autowired
    private StudentService studentService;

    @Autowired
    private ClassService classService;

    @Autowired
    private ManagerService managerService;

    @Autowired
    private AutoClassHandler autoClassHandler;

    @Autowired
    private SchoolService schoolService;

    /**
     * 在请求头中 , 通过这个属性 , 可以获取到请求到网关的用户的ip地址
     */
    private static final String X_FORWARDED_FOR = "x-forwarded-for";

    /**
     * ip unknown标识
     */
    private static final String UNKNOWN = "unknown";

    /**
     * 英文逗号
     */
    private static final String SEPARATOR = ",";

    /**
     * 数据库中ip最大长度
     */
    private static final int MAX_LEN_IP = 20;

    /**
     * 获取邮箱
     */
    @GetMapping("email")
    public ResultDto<?> checkEmail(){
        User currentUser = ApplicationHelper.getCurrentUserEntity();
        String email = userService.getEmailIfAbsent(currentUser);
        if(email == null || "".equals(email)){
            return ResultDto.buildSimpleErrorMessage("未设置邮箱");
        }
        return ResultDto.buildSuccessData(email);
    }

    /**
     * 注册时，根据发送验证码给用户
     */
    @GetMapping("sendAuthCode")
    public ResultDto<?> send(String email) throws MessagingException {
        ApplicationHelper.sendAuthCode(email);
        return ResultDto.buildSuccessMessage("验证码将在一分钟内发送到你所注册的邮箱，请到你所注册的邮箱查收验证码！");
    }

    /**
     * 用户修改密码，发送邮箱验证码给用户
     * @return 成功结果
     * @throws MessagingException 邮箱服务异常
     */
    @GetMapping("sendForUpdateAuthPwd")
    public ResultDto<?> sendForUpdateAuthPwd() throws MessagingException {
        // 从数据库中获取当前请求的用户对象
        User currentUser = ApplicationHelper.getCurrentUserEntity();
        if(currentUser.getEmail() == null){
            return ResultDto.buildSuccessData("用户未绑定邮箱");
        }
        // 如果已经发送过了验证码
        if(RedisStrongUtil.get(currentUser.getEmail() + UPDATE_PWD_CHECK_CODE) != null){
            return ResultDto.buildSimpleErrorMessage("已经发送验证码到绑定邮箱！请接收");
        }
        ApplicationHelper.sendForUpdateAuthPwd(currentUser.getEmail());
        return ResultDto.buildSuccessMessage("验证码将在一分钟内发送至绑定邮箱！请接收");
    }


    /**
     * 发送忘记密码邮箱验证码给用户
     * @param roleId 角色id
     * @param schoolId 学校id
     * @param username 用户名
     * @param email 邮箱
     * @return 统一返回结果
     * @throws MessagingException 邮箱服务异常
     */
    @GetMapping("sendForForgetAuthPwd")
    public ResultDto<?> sendForForgetAuthPwd(
            @RequestParam Long roleId,
            @RequestParam Long schoolId,
            @RequestParam String username,
            @RequestParam String email
    ) throws MessagingException {
        Map<String, Object> params = new HashMap<>(8);
        params.put("roleId", roleId);
        params.put("schoolId", schoolId);
        params.put("username", username);
        // 判断roleId , 确定要去哪张表查 , 获取User对象
        User user = ApplicationHelper.findByRoleIdAndParams(roleId, params);
        // 校验用户和邮箱
        ResultDto<?> checkResult = checkUserAndEmail(user,email);
        if(checkResult.isErrorResult()){
            return checkResult;
        }
        // 发送验证码
        // 如果已经发送过了验证码
        if(RedisStrongUtil.get(email + FORGET_PWD_CHECK_CODE) != null){
            return ResultDto.buildSimpleErrorMessage("已经发送验证码到绑定邮箱！请接收");
        }
        ApplicationHelper.sendForForgetAuthPwd(email);
        return ResultDto.buildSuccessMessage("验证码将在一分钟内发送至绑定邮箱！请接收");
    }


    /**
     * 判断该邮箱是否已经被注册
     * @param email
     * @return
     */
    @GetMapping("isRegistered")
    public ResultDto<?> isRegistered(String email){
        return ResultDto.buildSuccessData(studentService.find("username",email)==null?false:true);
    }

    /**
     * 游客注册
     */
    @PostMapping("/register")
    public ResultDto<?> register(String password, String email, String name, String sex,String authCode) throws Exception{
        //如果验证码错误
        if(!authCode.equals(RedisStrongUtil.get(email))){
            return ResultDto.buildSimpleErrorMessage("验证码错误！");
        }
        Manager superManager=managerService.find("username","admin");
        //解密
        password = AnyviewSecurityUtil.decrypt(password);
        Student student = new Student(name, email, null, email, sex, "正常",schoolService.find("name","游客大学").getId());
        student.setCreatedDate(new Date());
        student.setUpdatedDate(new Date());
        student.setIdOfCreatedBy(superManager.getId());
        student.setIdOfUpdatedBy(superManager.getId());
        student.setRoleIdOfCreatedBy(superManager.getRoleId());
        student.setRoleIdOfUpdatedBy(superManager.getRoleId());
        String courseName="体验课程";
		Long classId = autoClassHandler.getClassId(courseName);

		studentService.insert(student,Arrays.asList(classId));
		student.setPassword(AnyviewSystemUtil.encodePassword(Objects.requireNonNull(student.getId())+password));
		studentService.update(student);
		return ResultDto.buildSuccessData("注册成功");
    }

    /**
     * 登录模块
     *
     * @param request
     * @param roleId
     * @param schoolId
     * @param username
     * @param password 加密后的密码
     * @param debug    测试的时候用
     * @return
     */
    @PostMapping("/login")
    public ResultDto<?> anyviewLogin(
            HttpServletRequest request,
            Long roleId,
            Long schoolId,
            String username,
            String password,
            String debug
    ) throws Exception {
        if (debug == null) {
            // 先把密码解密
            password = AnyviewSecurityUtil.decrypt(password);
        }

        Map<String, Object> params = new HashMap<>();
        params.put("roleId", roleId);
        params.put("schoolId", schoolId);
        params.put("username", username);

        // 判断roleId , 确定要去哪张表查 , 获取User对象
        User user = ApplicationHelper.findByRoleIdAndParams(roleId, params);

        // 密码校验成功 , 进入if块进行下一步
        if (user != null && user.compareInputPassword(password)) {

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
        return ResultDto.buildSimpleErrorMessage("用户名或密码错误");
    }

    /**
     * 用户退出/注销
     *
     * @return
     */
    @RequestMapping("/logout")
    public ResultDto<?> anyviewLogout() {
        userService.logout();

        return ResultDto.buildSuccessMessage("已退出");
    }

    /**
     * 获取rsa密钥
     *
     * @return
     */
    @GetMapping("/rsa")
    public ResultDto<?> getRsaKey() {
        return ResultDto.buildSuccessData(AnyviewSecurityUtil.PUBLIC_KEY);
    }

    /**
     * 获取系统当前学期
     *
     * @return
     */
    @GetMapping("/term")
    public ResultDto<?> getThisTerm() {
        return ResultDto.buildSuccessData(AnyviewSystemUtil.getThisTerm());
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

    /**
     * 获取请求ip
     * @author oujiajun
     * @param request http请求
     * @return ip字符串
     */
    private static String getIpAddress(HttpServletRequest request){
        String ipAddress = "";
        try {
            ipAddress = request.getHeader(X_FORWARDED_FOR);
            // 堡垒机存在多层代理，所以只要第一节ip即可（真实ip），XFF获得的字段以逗号分隔
            if (ipAddress != null && ipAddress.length() > 15 && ipAddress.contains(SEPARATOR)) {
                if (ipAddress.indexOf(SEPARATOR) > 0) {
                    ipAddress = ipAddress.substring(0, ipAddress.indexOf(SEPARATOR));
                }
            }
            // 简单处理获取ip过长的问题
            if (ipAddress != null && ipAddress.length() > MAX_LEN_IP) {
                ipAddress = ipAddress.substring(0, MAX_LEN_IP);
            }
        } catch (Exception e) {
            e.printStackTrace();
            ipAddress = "";
        }
        return ipAddress;
    }

    /**
     * 校验用户和邮箱
     * @param user 用户信息
     * @param email 邮箱
     * @return 统一返回结果
     */
    protected static ResultDto<?> checkUserAndEmail(User user,String email){
        if(user == null){
            return ResultDto.buildSimpleErrorMessage("不存在该用户");
        }
        // 未绑定邮箱 返回
        if(user.getEmail() == null || "".equals(user.getEmail())){
            return ResultDto.buildSimpleErrorMessage("用户未绑定邮箱");
        }
        // 输入邮箱非用户绑定邮箱 返回
        if(!email.equals(user.getEmail())){
            return ResultDto.buildSimpleErrorMessage("输入邮箱非用户绑定邮箱");
        }
        return ResultDto.buildSuccessResult();
    }
}
