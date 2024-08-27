package com.anyview.user.controller;

import com.anyview.constants.QuestionRedisConstants;
import com.anyview.dto.*;
import com.anyview.entity.Manager;
import com.anyview.entity.Student;
import com.anyview.user.global.constant.UserConstants;
import com.anyview.user.service.*;
import com.anyview.user.utils.AnyviewSecurityUtil;
import com.anyview.user.utils.ApplicationHelper;
import com.anyview.user.utils.RedisStrongUtil;
import com.anyview.utils.AnyviewSystemUtil;
import com.mysql.cj.util.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.mail.MessagingException;
import javax.servlet.http.HttpServletRequest;
import java.util.*;

import static com.anyview.constants.UserEnum.StateEnum.NORMAL;
import static com.anyview.user.global.constant.UserConstants.UPDATE_PWD_CHECK_CODE;

/**
 * login module
 *
 * @author pyc
 */
@RestController
public class UserController {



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

    @Autowired
    private TouristService touristService;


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
     * 发送验证码给用户
     */
    @GetMapping("sendAuthCode")
    public ResultDto<?> send(String email) throws MessagingException {
        if(StringUtils.isNullOrEmpty(email)){
            return ResultDto.buildSimpleErrorMessage("请输入邮箱");
        }
        ApplicationHelper.sendAuthCode(email);
        return ResultDto.buildSuccessMessage("验证码将在一分钟内发送到你的邮箱，请到邮箱查收验证码！");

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
        if(!authCode.equals(RedisStrongUtil.get(UserConstants.AUTH_CODE +email))){
            return ResultDto.buildSimpleErrorMessage("验证码错误！");
        }
        Manager superManager=managerService.find("username","admin");
        //解密
        password = AnyviewSecurityUtil.decrypt(password);
        Student student = new Student(name, email, null, email, sex, NORMAL.getValue(),schoolService.find("name","游客大学").getId());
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
        return userService.login(roleId,schoolId,username,password,request);
    }


    @PostMapping("getStudentIP")
    public ResultDto getStudentIP(@RequestParam("studentIdList") ArrayList<Integer> list){
      return ResultDto.buildSuccessData(userService.getTargetStudentIP(list));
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


    @GetMapping("getTargetStudentIP")
    public ResultDto getIP(List<Integer> list){
        return userService.getTargetStudentIP(list);
    }

    /**
     * 添加散客算法序号
     * @param num 添加的数量
     * @param numOfaClass 一个班级的数量
     * @param pressId 专业id
     * @param bid 书本id
     * @param userId 用户id
     * @param lifespan 有效天数
     * @return
     */
    @PostMapping("addUserCode")
    public ResultDto addUserCode(@RequestParam int num,
                                 @RequestParam int numOfaClass,
                                 @RequestParam int pressId,
                                 @RequestParam long bid,
                                 @RequestParam long userId,
                                 @RequestParam int lifespan)
    {
        UserInfo currentUser = CurrentUserInfo.get();
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        if (!role.isTeacher() && !role.isManager()) {
            throw new RuntimeException("权限不足");
        }
        try {
            touristService.addTouristCode(num, numOfaClass, pressId, bid, userId, lifespan);
        } catch (RuntimeException e) {
            return ResultDto.buildImportantErrorMessage(e.getMessage());
        }

        return ResultDto.buildSuccessData("添加完毕");
    }

    @PostMapping("checkUserCode")
    public ResultDto checkUserCode(@RequestParam String str){
        if (touristService.checkTouristCode(str)){
            return ResultDto.buildSuccessMessage("二维码有效");
        }
        return ResultDto.buildSimpleErrorMessage("二维码无效");
    }

}
