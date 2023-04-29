package com.anyview.gdb.utils;

import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.UserInfo;
import com.anyview.gdb.exception.XdbHandlerUnExitException;
import com.anyview.gdb.utils.debugger.core.CodeHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 全局工具
 * @author pyc
 * @date 2020/11/16 11:58
 */
@Component
public abstract class GdbApplicationHelper {

	/**
	 * 从当前线程获取UserInfo对象
	 * @return
	 */
	public static UserInfo getCurrentUserInfo() {
		return CurrentUserInfo.get();
	}

	/**
	 * 设置当前线程的UserInfo对象
	 * @param userInfo
	 */
	public static void setCurrentUserInfo(UserInfo userInfo) {
		CurrentUserInfo.set(userInfo);
	}

	/**
	 * 移除当前线程的UserInfo对象
	 */
	public static void removeCurrentUserInfo() {
		CurrentUserInfo.remove();
	}

	@Slf4j
	public static class CodeHandlerContainer {
		// todo 教师端开启多个题目时，先打开的页面编译失败
		/**
		 * id为gdbId 现有用于编译文件路径组成，故不应太长
		 * 不同语言对应的资源容器
		 * 不同语言的CodeHandler实现不同
		 */
		private static final Map<String, CodeHandler> ID_TO_CODE_HANDLER = new ConcurrentHashMap<>();

		/**
		 * 获取token在LANGUAGE_ID_TO_TOKEN_TO_CODE_HANDLER的所有handler
		 * @param id id
		 * @return CodeHandler
		 */
		public static CodeHandler getHandlerById(String id){
			AtomicReference<CodeHandler> codeHandler = new AtomicReference<>();
			ID_TO_CODE_HANDLER.entrySet()
					.stream()
					.filter(entry -> entry.getKey().equals(id))
					.findAny()
					.ifPresent(entry -> codeHandler.set(entry.getValue()));
			return codeHandler.get();
		}

		/**
		 * 获取指定id的CodeHandler,若不存在则抛出异常
		 * @param id id
		 * @return CodeHandler
		 */
		public static CodeHandler getHandlerByIdNotNull(String id){
			CodeHandler codeHandler = getHandlerById(id);
			if (Objects.isNull(codeHandler)){
				throw new XdbHandlerUnExitException(id,"此XdbHandler资源不存在");
			}
			return codeHandler;
		}

		/**
		 * 初始化生成CodeHandler并放入容器中
		 * @param id id
		 */
		public static void putCodeHandler(String id, CodeHandler codeHandler){
			// TODO 获取username
			ID_TO_CODE_HANDLER.put(id, codeHandler);
		}

		/**
		 * 清除学生原先的gdb信息
		 * @param id id
		 */
		public static void cleanCodeHandler(String id){
			CodeHandler codeHandler = getHandlerById(id);
			if(!Objects.isNull(codeHandler)) {
				log.info("找到该学生[{}]原先gdb相关数据,准备清除",id);
				codeHandler.cleanFiles();
			}
		}

		/**
		 * 获取容器
		 * @return 容器集合
 		 */
		public static Map<String, CodeHandler> getCodeHandlerContainer(){
			return ID_TO_CODE_HANDLER;
		}

		/**
		 * 生成用户的GdbId
		 * @return GdbId
		 */
		public static String createCodeHandlerIdOfCurrentUser() {
			UserInfo currentUser = getCurrentUserInfo();
			if(currentUser == null){
				return null;
			}
			return currentUser.getRoleId() + "_" + currentUser.getId();
		}

		public static void updateHandlerLastOperateTime(String id){
			CodeHandler codeHandler = getHandlerById(id);
			Optional.ofNullable(codeHandler).ifPresent(handler -> handler.setHandlerLastUsedTimeStamp(System.currentTimeMillis()));
		}

		public static void updateLastDebugTime(String id) {
			CodeHandler codeHandler = getHandlerById(id);
			Optional.ofNullable(codeHandler).ifPresent((handler -> handler.changeLastDebugDate(System.currentTimeMillis())));
		}

		public static boolean isContain(String id){
			if(Objects.nonNull(ID_TO_CODE_HANDLER.get(id))) {
				return true;
			}
			return false;
		}

		public static void cleanAllResource(String id){
			try {
				getHandlerByIdNotNull(id).cleanAllResource();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}
}
