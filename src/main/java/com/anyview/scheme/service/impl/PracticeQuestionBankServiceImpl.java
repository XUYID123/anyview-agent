package com.anyview.scheme.service.impl;

import com.anyview.constants.EnumConstants;
import com.anyview.dao.PracticeQuestionBankAndSchoolDao;
import com.anyview.dao.PracticeQuestionBankDao;
import com.anyview.dao.PracticeQuestionDao;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.UserInfo;
import com.anyview.entity.PracticeQuestion;
import com.anyview.entity.PracticeQuestionBank;
import com.anyview.scheme.model.ListPracticeQuestionBankDto;
import com.anyview.scheme.model.PracticeQuestionBankDto;
import com.anyview.scheme.model.PracticeQuestionDto;
import com.anyview.scheme.service.PracticeQuestionBankService;
import com.anyview.scheme.service.PracticeQuestionService;
import com.anyview.scheme.util.PublicUtil;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.service.impl.BaseServiceImpl;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

/**
 * 练习题库的service
 * @author fzw
 * @date 2021-11-16 16:38
 */
@Slf4j
@Transactional
@Service
public class PracticeQuestionBankServiceImpl extends BaseServiceImpl<Long, PracticeQuestionBank> implements PracticeQuestionBankService {

    @Autowired
    private PracticeQuestionBankDao practiceQuestionBankDao;

    @Autowired
    private PracticeQuestionService practiceQuestionService;

    @Autowired
    private PracticeQuestionDao practiceQuestionDao;

    @Autowired
    private PracticeQuestionBankAndSchoolDao practiceQuestionBankAndSchoolDao;

    @Autowired
    private PublicUtil publicUtil;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        super.baseDao = practiceQuestionBankDao;
    }


    @Override
    public String deletes(List<Long> ids) {
        int num = 0;
        //删除题库
        for (Long id : ids) {
            //删除题库获取题库下的练习题
            List<Long> practiceQuestionIds = practiceQuestionDao.findIdByPracticeQuestionId(id);
            practiceQuestionService.deletes(practiceQuestionIds);
            //删除关联的题库-学校
            practiceQuestionBankAndSchoolDao.deleteByPracticeQuestionBankId(id);
            //删除练习题库
            int i = practiceQuestionBankDao.delete(id).intValue();
            num += i;
        }
        return "共删除了" + num + "个练习题库";
    }


    @Override
    public AnyviewPageInfo<PracticeQuestionBank> findByPage(Integer pageNumber, Integer pageSize, Map<String, Object> params) {
        //获取题库
        PageInfo<PracticeQuestionBank> pageInfo = super.findByPage(pageNumber, pageSize, params);
        List<PracticeQuestionBank> practiceQuestionBanks = pageInfo.getList();
        //判断这个角色是否的写
        practiceQuestionBanks.forEach(practiceQuestionBank -> practiceQuestionBank.setIsWritable(publicUtil.canWriter(
                practiceQuestionBank, practiceQuestionBank.getSchoolId())));
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        if (userInfo.isStudent()){
            //这里，判断是否是学生，如果，
            log.warn("用户:{}，职位:{}，由于不是老师或管理员，无法获取练习题库",  userInfo.getName(),userInfo.getRoleId());
            throw new RuntimeException("无法获取角色，或者角色是学生");
        }
        return (AnyviewPageInfo<PracticeQuestionBank>) pageInfo;
    }

    @Override
    public String updateOrInsert(PracticeQuestionBank practiceQuestionBank, List<Long> schoolIds) {
        String message;
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        //添加正确的公开级别
        practiceQuestionBank.setPublicLevel(publicUtil.getRealPublicLevel(practiceQuestionBank.getPublicLevel(),schoolIds));
        //判断是否可以改名称
        canChangeName(practiceQuestionBank.getId(), practiceQuestionBank.getName());
        //判断添加或更新
        if (practiceQuestionBank.getId() != null) {
            //设置基本信息
            practiceQuestionBank.setUpdatedUserData(userInfo);
            //更新
            practiceQuestionBankDao.update(practiceQuestionBank);
            //删除所有关联的学校
            practiceQuestionBankAndSchoolDao.deleteByPracticeQuestionBankId(practiceQuestionBank.getId());
            message = "更新成功";
        } else {
            //设置基本信息
            practiceQuestionBank.setCreatedUserData(userInfo);
            practiceQuestionBank.setUpdatedUserData(userInfo);
            //添加
            practiceQuestionBankDao.insert(practiceQuestionBank);
            message = "添加成功";
        }
        //添加的题库-学校关系
        if (practiceQuestionBank.getPublicLevel().equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
            practiceQuestionBankAndSchoolDao.inserts(practiceQuestionBank.getId(), schoolIds);
        }
        return message;
    }

    @Override
    public PracticeQuestionBankDto get(Long id) {
        //获取题库
        PracticeQuestionBank practiceQuestionBank = practiceQuestionBankDao.find(id);
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        practiceQuestionBank.setIsWritable(publicUtil.canWriter(practiceQuestionBank,userInfo.getSchoolId()));
        //获取题库下所有题目
        Map<String, Object> params = Collections.singletonMap("practiceQuestionBankId", id);
        List<PracticeQuestion> practiceQuestions = practiceQuestionDao.findSimplePracticeQuestionByPage(params);
        PracticeQuestionBankDto practiceQuestionBankDto = new PracticeQuestionBankDto();
        practiceQuestionBankDto.setPracticeQuestionBank(practiceQuestionBank);
        practiceQuestionBankDto.setPracticeQuestions(practiceQuestions);
        //获取公开学校
        List<String> schools = practiceQuestionBankAndSchoolDao.getNameByPracticeQuestionBankId(practiceQuestionBank.getId());
        practiceQuestionBankDto.setPublicSchools(schools);
        return practiceQuestionBankDto;
    }

    private void canChangeName(Long id, String name) {
        Long id2 = practiceQuestionBankDao.findIdByName(name);
        //如果id为空
        if (id2 != null) {
            if (id != null && !id.equals(id2)) {
                throw new RuntimeException("已存在同名练习题库");
            }
            if (id == null){
                throw new RuntimeException("已存在同名练习题库");
            }
        }
    }

    @Override
    public PageInfo<PracticeQuestionBankDto> listQuestionBank(Integer pageSize, Integer pageNumber, ListPracticeQuestionBankDto listPracticeQuestionBankDto) {
        AnyviewPageable anyviewPageable = new AnyviewPageable(pageNumber, pageSize, listPracticeQuestionBankDto.toMap());
        if (anyviewPageable.isPageable()) {
            PageHelper.startPage(anyviewPageable.getPageNumber(), anyviewPageable.getPageSize());
        }
        List<PracticeQuestionBank> practiceQuestionBanks = practiceQuestionBankDao.findByPage(listPracticeQuestionBankDto.toMap());
        List<PracticeQuestionBankDto> practiceQuestionBankDtos = new LinkedList<>();
        //添加公开学校
        for (PracticeQuestionBank practiceQuestionBank : practiceQuestionBanks) {
            List<String> schools = practiceQuestionBankAndSchoolDao.getNameByPracticeQuestionBankId(practiceQuestionBank.getId());
            PracticeQuestionBankDto practiceQuestionBankDto = new PracticeQuestionBankDto();
            practiceQuestionBankDto.setPracticeQuestionBank(practiceQuestionBank);
            practiceQuestionBankDto.setPublicSchools(schools);
        }
        return new AnyviewPageInfo<>(practiceQuestionBankDtos);
    }


}
