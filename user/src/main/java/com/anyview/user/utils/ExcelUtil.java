package com.anyview.user.utils;

import cn.afterturn.easypoi.excel.ExcelImportUtil;
import cn.afterturn.easypoi.excel.entity.ImportParams;
import com.anyview.entity.*;
import com.anyview.user.provider.BeanProvider;
import org.apache.poi.ss.usermodel.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.*;

import static com.anyview.constants.UserEnum.StateEnum.DISABLE;
import static com.anyview.constants.UserEnum.StateEnum.NORMAL;

/**
 * user模块的excel工具类
 * @author pyc
 * @date 2020/10/27 21:12
 */
public abstract class ExcelUtil {

	/**
	 * 使用easypoi进行简单的数据读取
	 * @param file       用户上传的文件
	 * @param titleRows  标题行数 , 一般为0
	 * @param headerRows 表头行数 , 一般为1
	 * @param clazz      标有easypoi注解的一个实体类
	 * @param <T>        实体类的类型
	 * @return
	 */
	public static <T> List<T> readSystemSchoolExcelByEasypoi(
			MultipartFile file,
			int titleRows,
			int headerRows,
			Class<T> clazz
	) throws Exception {
		// 使用try with resource
		try (InputStream is = file.getInputStream()) {
			return readSystemSchoolExcelByEasypoi(is, titleRows, headerRows, clazz);
		}
	}

	/**
	 * 使用easypoi进行简单的数据读取
	 * @param is         输入流
	 * @param titleRows  标题行数
	 * @param headerRows 表头行数
	 * @param clazz      标有easypoi注解的一个实体类
	 * @param <T>        实体类的类型
	 * @return
	 * @throws Exception
	 */
	public static <T> List<T> readSystemSchoolExcelByEasypoi(
			InputStream is,
			int titleRows,
			int headerRows,
			Class<T> clazz
	) throws Exception {
		ImportParams params = new ImportParams();
		params.setTitleRows(titleRows);
		params.setHeadRows(headerRows);
		return ExcelImportUtil.importExcel(is, clazz, params);
	}

	/**
	 * ************************************导入学生信息相关
	 */

	private static final int STUDENT_START_ROW_INDEX = 2;

	private static final int STUDENT_START_COL_INDEX = 0;

	private static final int STUDENT_LAST_COL_INDEX = 8;

	/**
	 * @param file 用户上传的文件
	 * @return 解析出来的学生List
	 * @throws Exception 错误信息
	 */
	public static List<Student> readStudentExcelByPoi(MultipartFile file) throws Exception {
		try (InputStream is = file.getInputStream()) {
			return readStudentExcelByPoi(is);
		}
	}

	/**
	 * 原生poi读取
	 * @param is 输入流
	 * @return 解析出来的学生List
	 * @throws Exception 错误信息
	 */
	@SuppressWarnings("all")
	public static List<Student> readStudentExcelByPoi(InputStream is) throws Exception {
		List<Student> studentList = new ArrayList<>();

		// 从这个输入流获取workbook
		Workbook wb = WorkbookFactory.create(is);

		// 设置单元格丢失策略
		wb.setMissingCellPolicy(Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);

		// 默认读取第一个sheet(工作表)
		Sheet sheet = wb.getSheetAt(0);

		// poi相关
		Row row = null;
		Cell cell = null;
		String value = null;

		// 实体 + 缓存
		Student stu = null;
		School schoolCache = null;
		College collegeCache = null;
		Major majorCache = null;
		ClassEntity classCache = null;

		// <名称, 实体>
		Map<String, School> schoolMap = new HashMap<>();
		Map<String, College> collegeMap = new HashMap<>();
		Map<String, Major> majorMap = new HashMap<>();
		Map<String, ClassEntity> classMap = new HashMap<>();

		over:
		for (int i = STUDENT_START_ROW_INDEX; (row = sheet.getRow(i)) != null; i++) {
			// 一行一个学生
			stu = new Student();

			for (int j = STUDENT_START_COL_INDEX; j <= STUDENT_LAST_COL_INDEX; j++) {
				// 已经设置了单元格丢失策略 , 必然非null
				cell = row.getCell(j);

				// 设置单元格类型(防止getStringCellValue()出错)
				cell.setCellType(CellType.STRING);

				// 获取对应单元格的值
				value = cell.getStringCellValue();

				// "性别"和"邮箱"列可以为空 , 其余列不能为空
				if ("".equals(value)) {
					if (j == 0) {
						// 首格为空,结束所有
						break over;
					} else if (j != 2 && j != 8) {
						// 非首格为空,判断是否为性别列或邮箱列的列索引,否则报错
						throw new Exception("行号：" + (i + 1) + "的性别和邮箱列可以为空 , 其余列不能为空");
					}
				}

				// 上面的if判断保证了其余列不会为空
				switch (j) {
					case 0:
						stu.setName(value);
						break;
					case 1:
						stu.setUsername(value);
						break;
					case 2:
						if (!"".equals(value) && !"男".equals(value) && !"女".equals(value)) {
							throw new Exception("性别列有错");
						}
						stu.setSex(value);
						break;
					case 3:
						// 使用缓存 , 减少sql
						if (schoolMap.containsKey(value)) {
							schoolCache = schoolMap.get(value);
						} else {
							schoolCache = new School();
							schoolCache.setName(value);
							schoolCache = BeanProvider.schoolService.findByEntity(schoolCache);
							if (schoolCache == null) {
								// 若学校不存在
								throw new Exception("不存在学校：" + value);
							}
							schoolMap.put(value, schoolCache);
						}
						Objects.requireNonNull(schoolCache);

						stu.setSchoolId(schoolCache.getId());

						// 这里取消相同学号的学生的判断

						break;
					case 4: // 此步学校必存在 , 也就是可以使用schoolCache对象

						// 使用缓存 , 减少sql
						if (collegeMap.containsKey(value)) {
							collegeCache = collegeMap.get(value);
						} else {
							collegeCache = new College();
							collegeCache.setName(value);
							collegeCache.setSchoolId(schoolCache.getId());
							collegeCache = BeanProvider.collegeService.findByEntity(collegeCache);
							if (collegeCache == null) {
								// 若学院不存在
								throw new Exception(value + "不存在学院：" + value);
							}
							collegeMap.put(value, collegeCache);
						}
						Objects.requireNonNull(schoolCache);
						break;
					case 5: // 此步学校 + 学院必存在 , 也就是可以使用schoolCache + collegeCache

						// 使用缓存 , 减少sql
						if (majorMap.containsKey(value)) {
							majorCache = majorMap.get(value);
						} else {
							// 根据学院id + 专业名 , 找专业
							majorCache = new Major();
							majorCache.setCollegeId(collegeCache.getId());
							majorCache.setName(value);
							majorCache = BeanProvider.majorService.findByEntity(majorCache);
							if (majorCache == null) {
								throw new Exception(schoolCache.getName() + "的" + collegeCache.getName() + "不存在专业：" + value);
							}
							majorMap.put(value, majorCache);
						}
						Objects.requireNonNull(majorCache);
						break;
					case 6: // 此步学校 + 学院 + 专业必存在 , 可以使用schoolCache + collegeCache + majorCache

						if (classMap.containsKey(value)) {
							classCache = classMap.get(value);
						} else {
							classCache = new ClassEntity();
							classCache.setMajorId(majorCache.getId());
							classCache.setName(value);
							classCache = BeanProvider.classService.findByEntity(classCache);
							if (classCache == null) {
								throw new Exception(schoolCache.getName() + "的" + collegeCache.getName() + "的" + majorCache.getName() + "专业不存在班级：" + value);
							}
							classMap.put(value, classCache);
						}

						// 设置一下classId
						stu.setClassId(classCache.getId());
						break;
					case 7:
						// 状态列只能选择"正常"或"休学"
						if ( NORMAL.getStateString().equals(value) ) {
							stu.setState(NORMAL.getValue());
						} else if( DISABLE.getStateString().equals(value) ){
							stu.setState(DISABLE.getValue());
						} else {
							throw new Exception("状态列有错！");
						}
						break;
					case 8:
						stu.setEmail(value);
						break;

				}// switch
			} // for

			// 一行完成
			studentList.add(stu);
		}// end for

		// 返回解析完成学生List
		return studentList;
	}
}
