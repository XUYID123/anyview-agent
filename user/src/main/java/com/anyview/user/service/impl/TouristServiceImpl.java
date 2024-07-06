package com.anyview.user.service.impl;

import com.anyview.dao.ClassDao;
import com.anyview.dao.MajorDao;
import com.anyview.dao.TouristCodeDao;
import com.anyview.entity.ClassEntity;
import com.anyview.entity.Major;
import com.anyview.entity.TouristCode;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.TouristService;
import com.anyview.user.utils.MD5Util;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.IterableUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.ObjectUtils;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.*;

/**
 * @author ou`zi`ming
 * @date 2024年06月03日18时
 * discription
 */
@Service
@Slf4j
@Transactional
public class TouristServiceImpl extends BaseServiceImpl<Integer , TouristCode> implements TouristService {

    @Resource
    private TouristCodeDao touristCodeDao;

    @Resource
    private ClassDao classDao;

    @Resource
    private MajorDao majorDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = touristCodeDao;
    }

    @Override
    public long addTouristCode(int num, int numOfaClass, int pressId, long bid, Date expireTime, long userId, int lifespan) {
        List<TouristCode> list = new ArrayList<>();
        List<ClassEntity> allClass = new ArrayList<>();
        Major book = majorDao.find(bid);
        //向上取整
        int numOfClass = (num + numOfaClass - 1)/numOfaClass;
        Calendar calendar = Calendar.getInstance();
        for (int k = 0; k < numOfClass; k++) {
            ClassEntity classEntity = new ClassEntity();
            classEntity.setName(book.getName()+System.nanoTime());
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
        if (IterableUtils.isEmpty(allClass)){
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
                touristCode.setExpireTime(expireTime);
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
        if (ObjectUtils.isEmpty(touristCode)){
            return false;
        }
        if (touristCode.getExpireTime().before(new Date(System.currentTimeMillis())) || touristCode.getEnabled() != 1 || touristCode.getStatus() != 0){
            return false;
        }
        return true;
    }
}
