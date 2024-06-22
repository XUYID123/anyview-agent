package com.anyview.gdb;

import com.alibaba.druid.sql.visitor.functions.Char;
import com.alibaba.fastjson.JSON;
import com.anyview.dao.CourseArrangeDao;
import com.anyview.dao.CourseDesignExerciseNewDao;
import com.anyview.dao.ExerciseDao;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.gdb.dto.QuestionRes;
import com.anyview.gdb.enums.ExerciseStatusEnum;
import com.anyview.gdb.enums.MatchType;
import com.anyview.gdb.service.AccessControlService;
import com.anyview.gdb.service.CodeService;
import com.anyview.gdb.service.ExerciseService;
import com.anyview.gdb.service.ExerciseVersionService;
import com.anyview.gdb.service.impl.LabQuestionServiceImpl;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.MapUtil;
import com.anyview.gdb.utils.SensitiveWordsUtil;
import com.anyview.gdb.utils.XMLUtil;
import com.anyview.gdb.utils.debugger.core.dto.CompileFormat;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.apache.ibatis.annotations.Param;
import org.dom4j.Document;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;
import java.lang.reflect.Field;
import java.util.*;

import static com.anyview.gdb.constant.DebugConstants.CompileConstants.*;
import static com.anyview.gdb.constant.DebugConstants.RESULT;
import static com.anyview.gdb.factory.XdbCodeHandlerFactory.getHandlerOfCurUserIfNullWillReCreate;


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GdbApplicationTests {





	@Resource
	private ExerciseService exerciseService;


	@Resource
	private LabQuestionServiceImpl questionService;


	@Resource
	private CourseDesignExerciseNewDao courseDesignExerciseNewDao;

	@Test
	void test() throws Exception {
		List<CourseDesignExercise> list = new ArrayList<>();
		CourseDesignExercise courseDesignExercise = new CourseDesignExercise();
		list.add(courseDesignExercise);
		courseDesignExercise.setCode("123123");
		courseDesignExercise.setId(1L);
		courseDesignExercise.setStudentId(10353);
		courseDesignExercise.setClassId(248);
		courseDesignExercise.setQuestionId(1);
		courseDesignExerciseNewDao.saveCode(list);

	}


	@Resource
	private ExerciseDao exerciseDao;

	@Test
	void te(){
		Exercise exerciseByEid = exerciseDao.getExerciseByEid(10664);

		exerciseDao.saveExercise1(exerciseByEid);

	}

	@Resource
	private ExerciseVersionService exerciseVersionService;


}
