package com.anyview.user.service.impl;

import com.anyview.dao.ClassDao;
import com.anyview.dao.MajorDao;
import com.anyview.dao.StudentDao;
import com.anyview.dao.TouristCodeDao;
import com.anyview.entity.*;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.global.constant.UserConstants;
import com.anyview.user.service.ClassAndStudentService;
import com.anyview.user.service.TouristService;
import com.anyview.user.utils.MD5Util;
import com.anyview.user.utils.RedisStrongUtil;
import com.anyview.utils.AnyviewSystemUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.IterableUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.ObjectUtils;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.anyview.constants.UserEnum.StateEnum.NORMAL;
import static com.anyview.user.provider.BeanProvider.managerService;
import static com.anyview.user.provider.BeanProvider.studentService;

/**
 * @author ou`zi`ming
 * @date 2024年06月03日18时
 * discription
 */
@Service
@Slf4j
@Transactional
public class TouristServiceImpl extends BaseServiceImpl<Integer, TouristCode> implements TouristService {

    @Resource
    private TouristCodeDao touristCodeDao;

    @Resource
    private ClassDao classDao;

    @Resource
    private MajorDao majorDao;

    @Resource
    private StudentDao studentDao;

    @Resource
    private ClassAndStudentService classAndStudentService;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = touristCodeDao;
    }

    @Override
    public long addTouristCode(int num, int numOfaClass, int pressId, long bid, long userId, int lifespan) {
        List<TouristCode> list = new ArrayList<>();
        List<ClassEntity> allClass = new ArrayList<>();
        Major book = majorDao.find(bid);
        //向上取整
        int numOfClass = (num + numOfaClass - 1) / numOfaClass;
        Calendar calendar = Calendar.getInstance();
        for (int k = 0; k < numOfClass; k++) {
            ClassEntity classEntity = new ClassEntity();
            classEntity.setName(book.getName() + System.nanoTime());
            classEntity.setMajorId(bid);
            classEntity.setYear(calendar.get(Calendar.YEAR));
            classEntity.setEnabled(true);
            classEntity.setCreatedDate(new Date(System.currentTimeMillis()));
            classEntity.setUpdatedDate(new Date(System.currentTimeMillis()));
            classEntity.setIdOfCreatedBy(userId);
            classEntity.setIdOfUpdatedBy(userId);
            allClass.add(classEntity);
        }
        System.out.println(allClass);
        if (IterableUtils.isEmpty(allClass)) {
            log.info("添加的班级为空");
        }
        classDao.insertAll(allClass);
        System.out.println(allClass);
        for (int l = 0; l < numOfClass; l++) {
            ClassEntity classEntity = allClass.get(l);
            for (int i = 0; i < numOfaClass; i++) {
                TouristCode touristCode = new TouristCode();
                //通过时间戳来构建唯一的算法序列
                long time = System.nanoTime();
                String str = String.valueOf(time);
                //System.out.println(str);
                for (int j = 0; j < 6; j++) {
                    Random random = new Random();
                    //随机字符
                    char randomChar;
                    if (random.nextBoolean()) {
                        // 如果随机生成的布尔值为true，生成一个小写字母
                        randomChar = (char) (random.nextInt(26) + 'a');
                    } else {
                        // 如果随机生成的布尔值为false，生成一个大写字母
                        randomChar = (char) (random.nextInt(26) + 'A');
                    }
                    int randomPosition = random.nextInt(str.length() + 1);
                    str = str.substring(0, randomPosition) + randomChar + str.substring(randomPosition);
                }
                str = MD5Util.md5(str);
                touristCode.setCode(str);
                touristCode.setCreateTime(new Date(System.currentTimeMillis()));
                touristCode.setPressId(pressId);
                touristCode.setCid(classEntity.getId().intValue());
                touristCode.setEnabled(1);
                touristCode.setLifespan(lifespan);
                list.add(touristCode);
            }
        }

        return touristCodeDao.insertAll(list);
    }

    @Override
    public boolean checkTouristCode(String str) {
        TouristCode touristCode = touristCodeDao.findByCode(str);
        if (ObjectUtils.isEmpty(touristCode)) {
            return false;
        }
        if (touristCode.getExpireTime().before(new Date(System.currentTimeMillis())) || touristCode.getEnabled() != 1 || touristCode.getStatus() != 0) {
            return false;
        }
        return true;
    }

    @Override
    @Transactional
    public int touristRegister(String username, String name, String password, String checkPassword, String email, String sex, String authCode, String touristCode) {
        // 验证码校验
        if (!authCode.equals(RedisStrongUtil.get(UserConstants.AUTH_CODE + email))) {
            throw new RuntimeException("验证码错误或已过期");
        }
        // 参数校验
        if (StringUtils.isAnyBlank(username, name, password, checkPassword, email, sex, authCode)) {
            throw new RuntimeException("请将信息填写完毕再提交");
        }
        if (username.length() < 4 || username.length() > 20) {
            throw new RuntimeException("用户名应在4到20位之间");
        }
        if (name.length() < 2 || name.length() > 30) {
            throw new RuntimeException("昵称应在2到30位之间");
        }
        if (password.length() < 6 || checkPassword.length() < 6) {
            throw new RuntimeException("用户密码过短，需在6位及以上");
        }
        // 账户是否包含特殊字符
        String validPattern = "[`~!@#$%^&*()+=|{}':;',\\\\[\\\\].<>/?~！@#￥%……&*（）——+|{}【】‘；：”“’。，、？]";
        Matcher matcher = Pattern.compile(validPattern).matcher(username);
        if (matcher.find()) {
            throw new RuntimeException("用户名不允许存在特殊字符");
        }
        // 两次输入密码相同
        if (!password.equals(checkPassword)) {
            throw new RuntimeException("两次输入的密码不相同");
        }
        // 校验邮箱是否可用
        String EMAIL_PATTERN =
                "^[_A-Za-z0-9-\\+]+(\\.[_A-Za-z0-9-]+)*@"
                        + "[A-Za-z0-9-]+(\\.[A-Za-z0-9]+)*(\\.[A-Za-z]{2,})$";

        Pattern pattern = Pattern.compile(EMAIL_PATTERN);
        Matcher matcher1 = pattern.matcher(email);
        if (!matcher1.matches()) {
            throw new RuntimeException("邮箱格式不正确");
        }
        // 校验用户名是否重复
        Long studentId = studentDao.findByUsername(username);
        if (studentId != null) {
            throw new RuntimeException("该用户名已存在，请重新填写");
        }
        // 校验散客码是否有效
        // 散客码是加密存储在数据库的,需要解密才能比对
        TouristCode byCode = touristCodeDao.findByCode(touristCode);
        // 校验码的状态是否有效
        if (byCode.getStatus() != 0) {
            throw new RuntimeException("该二维码已被使用或已过期");
        }
        if (!touristCode.equals(byCode.getCode())) {
            throw new RuntimeException("此二维码无效");
        }
        // 有效，把散客数据插入学生表
        Manager superManager = managerService.find("username", "admin");
        Student student = new Student(name, username, null, email, sex, NORMAL.getValue(), (long) byCode.getPressId());
        student.setCreatedDate(new Date());
        student.setUpdatedDate(new Date());
        student.setIdOfCreatedBy(superManager.getId());
        student.setIdOfUpdatedBy(superManager.getId());
        student.setRoleIdOfCreatedBy(superManager.getRoleId());
        student.setRoleIdOfUpdatedBy(superManager.getRoleId());

        studentService.insert(student, Arrays.asList((long) byCode.getCid()));
        // 加密存储密码
        student.setPassword(AnyviewSystemUtil.hashPassword(Objects.requireNonNull(student.getId()) + password));
        studentService.update(student);

        // 插入学生班级关系
        List<Long> classIdList = Arrays.asList((long) byCode.getCid());
        classAndStudentService.insert(student, classIdList);

        // 修改码状态为已激活，更新激活时间和过期时间
        byCode.setStatus(1);
        Date date = new Date();
        byCode.setActivateTime(date);
        long currentTime = date.getTime();
        // 计算过期时间戳
        long activeTime = currentTime + (long) byCode.getLifespan() * 24 * 60 * 60 * 1000;
        Date date1 = new Date(activeTime);
        System.out.println(date1);
        byCode.setExpireTime(new Date(activeTime));
        touristCodeDao.update(byCode);
        return 1;
    }

}
