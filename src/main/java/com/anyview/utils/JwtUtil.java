package com.anyview.utils;

import com.alibaba.fastjson.JSONObject;
import com.anyview.dto.User;
import com.anyview.dto.UserInfo;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

import java.util.Date;
import java.util.Objects;


/**
 * @Author CZM
 * @create 2020/10/20 22:06
 */
public abstract class JwtUtil {
	/**
	 * 过期时间(以毫秒为单位)
	 */
	public static Long EXPIRED_TIME = 12 * 3600 * 1000L;

	/**
	 * 私钥
	 */
	private static final String KEY = "Anyview_key";

	/**
	 * 生产token
	 * @param user
	 * @return
	 */
	public static String buildTokenByUser(User user) {
		return Jwts.builder()
				   .setSubject(String.valueOf(user.getRoleId()))
				   .claim("user", new UserInfo(user))
				   .setIssuedAt(Objects.requireNonNull(user.getLastLoginDate()))
				   .setExpiration(new Date(user.getLastLoginDate().getTime() + EXPIRED_TIME))
				   //设置签名使用的签名算法和签名使用的秘钥
				   .signWith(SignatureAlgorithm.HS256, KEY)
				   .compact();
	}

	/**
	 * 获取用户信息
	 * @param token
	 * @return
	 * @throws Exception
	 */
	public static UserInfo getCurrentUser(String token) {
		return getCurrentUser(getBody(token));
	}

	/**
	 * @param token
	 * @return
	 */
	public static Claims getBody(String token) {
		return Jwts.parser()
				   .setSigningKey(KEY)
				   .parseClaimsJws(token)
				   .getBody();
	}

	/**
	 * @param claims
	 * @return
	 */
	public static UserInfo getCurrentUser(Claims claims) {
		return JSONObject.parseObject(JSONObject.toJSONString(claims.get("user")), UserInfo.class);
	}

	/**
	 * 是否过期
	 * @param token
	 * @return
	 */
	public static boolean isExpiration(String token) {
		return Jwts.parser()
				   .setSigningKey(KEY)
				   .parseClaimsJws(token)
				   .getBody()
				   .getExpiration()
				   .before(new Date());
	}

	/**
	 * 获取签名时的日期
	 * @param claims
	 * @return
	 */
	public static Date getIssuedAt(Claims claims) {
		return claims.getIssuedAt();
	}

}
