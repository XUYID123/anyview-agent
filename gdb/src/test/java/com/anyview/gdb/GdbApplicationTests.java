package com.anyview.gdb;

import com.alibaba.druid.sql.visitor.functions.Char;
import com.alibaba.fastjson.JSON;
import com.anyview.dao.CourseArrangeDao;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Exercise;
import com.anyview.entity.ExerciseVersion;
import com.anyview.entity.Question;
import com.anyview.gdb.enums.ExerciseStatusEnum;
import com.anyview.gdb.enums.MatchType;
import com.anyview.gdb.service.AccessControlService;
import com.anyview.gdb.service.CodeService;
import com.anyview.gdb.service.ExerciseService;
import com.anyview.gdb.service.ExerciseVersionService;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.MapUtil;
import com.anyview.gdb.utils.SensitiveWordsUtil;
import com.anyview.gdb.utils.XMLUtil;
import com.anyview.gdb.utils.debugger.core.dto.CompileFormat;
import com.anyview.gdb.utils.debugger.core.dto.QuestionRes;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.apache.ibatis.annotations.Param;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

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
	private CourseArrangeDao courseArrangeDao;

	@Autowired
	private AccessControlService accessControlService;

	@Resource
	private CodeService codeService;


	@Resource
	private ExerciseService exerciseService;
	@Test
	void contextLoads() {
		CompileFormat compileFormat = new CompileFormat();
		String str = " #include \"allinclude.h\" int main() {}";
		compileFormat.setStuCode(str);
		compileFormat.setIsTeacher(false);
		compileFormat.setEID(838809);
		compileFormat.setQuestionFullName("第1章-DC01PE19e");
		QuestionRes questionRes = new QuestionRes();
		questionRes.setQuestionFullName("第1章-DC01PE19e");
		compileFormat.setQuestionRes(questionRes);
		//GdbApplicationHelper.setCurrentUserInfo();
		//多版本代码保存
		UserInfo currentUser = new UserInfo();
		currentUser.setId(1678L);
		currentUser.setRoleId(3L);
		boolean flag = false;
		te();
		System.out.println("123");

	}



	void te(){
		try {
			if ( true ){
				Long studentId =1678L;
				Long exerciseId = Long.valueOf(836872L);
				Integer saveMultipleVersionCode = null;

				try {
					saveMultipleVersionCode = courseArrangeDao.isSaveMultipleVersionCode(studentId, exerciseId);
				} catch (Exception e) {
					saveMultipleVersionCode = 1;
					System.out.println(123123);

				}

				if (saveMultipleVersionCode!=null && saveMultipleVersionCode == 1){
					Exercise exerciseData = exerciseService.getExercise(Math.toIntExact(exerciseId));
					ExerciseVersion exerciseVersion = new ExerciseVersion(exerciseData);
					exerciseVersion.setSid(studentId);
					exerciseVersion.setAutoSave(1);
					exerciseVersionService.insertExerciseVersion(exerciseVersion);
				}
			}
		} catch (Exception e) {
			System.out.println("多版本代码保存失败");
		}
	}

	@Resource
	private ExerciseVersionService exerciseVersionService;


}
