package com.anyview.scheme.util;

import com.anyview.constants.EnumConstants;
import com.anyview.dao.SchoolDao;
import com.anyview.dto.UserInfo;
import com.anyview.entity.base.MultiRoleControllable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;

/**
 * 公开级别工具
 * 练习题，练习题库，题，题库会用到的方法
 * @author fzw
 * @date 2021-11-16 19:24
 */
@Component
public class PublicUtil {


    @Resource
    private SchoolDao schoolDao;

    /**
     * 处理传入的题库的公开程度于其传入的学校id冲突的情况(批量操作的时候是不需要该操作的，因为为题库添加时已经检测了一次，题目会继承其内容)
     * 传入id数组长度为0时，默认设置为完全不公开
     * 长度不为0时，若全选则认为是完全公开，否则就为部分公开
     * @param publicLevel 题目公开程度
     * @param schoolIds 部分公开的大学id列表
     */
    public Integer getRealPublicLevel(Integer publicLevel, List<Long> schoolIds) {
        if (EnumConstants.publiclevelEnum.openAll.getValue() == publicLevel) {
            return publicLevel;
        }
        if (EnumConstants.publiclevelEnum.schoolOpen.getValue() == publicLevel) {
            //获取所有大学的数量
            Integer allSchools = schoolDao.countAllSchools();
            //如果传入大学id列表长度为所有学校的数量 就改成全部公开
            if (allSchools.equals(schoolIds.size())) {
                //全部公开不需要存对应关系 所以清空内容
                return EnumConstants.publiclevelEnum.openAll.getValue();
            } else if (schoolIds.size() == 0) {
                //传入的学校id列表长度为0则返回完全保密对应值
                return EnumConstants.publiclevelEnum.secrecy.getValue();
            } else {
                //否则设为部分公开
                return EnumConstants.publiclevelEnum.schoolOpen.getValue();
            }
        } else {
            //其他情况一律清空schoolIds
            return publicLevel;
        }
    }

    /**
     * 检验该线程用户是否可以写该权限控制的对象
     * @param object ：
     * @param schoolId : 该object所属学校id
     */
    public boolean canWriter(MultiRoleControllable object, Long schoolId) {
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        //如果是超级管理员，必然可以写
        if (userInfo.isSuperManager()) {
            return true;
        }
        //如果是学校管理员，判断是否是本校老师创建。或者是学校管理员自己创建的，则可写
        if (userInfo.isSchoolManager()) {
            return (object.createPersonIsTeacher() && schoolId.equals(userInfo.getSchoolId()))
                    || object.getIdOfCreatedBy().equals(userInfo.getId());
        }
        //如果是老师，则判断这个题库是否是它自己创建的
        if (userInfo.isTeacher()) {
            return object.getIdOfCreatedBy().equals(userInfo.getId()) && object.createPersonIsTeacher();
        }
        return false;
    }


}
