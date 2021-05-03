package com.anyview.user.utils;

import org.apache.commons.codec.binary.Base64;
import org.apache.commons.lang.StringUtils;

import javax.crypto.Cipher;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;

/**
 * 复制学生端的SecurityUtils
 * @author pyc
 * @date 2020/11/15 20:27
 */
public abstract class AnyviewSecurityUtil {
	/** 公钥 */
	public static final String PUBLIC_KEY = "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQCjmeQkUc/sljVd1ea2Z+PiFqab5zclbXWlE3ytvYx5ULPkeeMTmD0MiUZoU1MmulGoI0c8ogoSVV17qjbH8OFk8wr+BMhPa0XYrNKObqvxR1PtzabbVxBFp7Q8lULp14MeSOSFifdrj+zmiATHKBw2E1g3uDvZE9NzSOa9iFEv1QIDAQAB";

	/** 私钥 */
	public static final String PRIVATE_KEY = "MIICdgIBADANBgkqhkiG9w0BAQEFAASCAmAwggJcAgEAAoGBAKOZ5CRRz+yWNV3V5rZn4+IWppvnNyVtdaUTfK29jHlQs+R54xOYPQyJRmhTUya6UagjRzyiChJVXXuqNsfw4WTzCv4EyE9rRdis0o5uq/FHU+3NpttXEEWntDyVQunXgx5I5IWJ92uP7OaIBMcoHDYTWDe4O9kT03NI5r2IUS/VAgMBAAECgYAkLJPof/qEqpX0QKa58HDP/ggq8s4bxX881/k6hW35KSINw/G01HWzPutFiB8bshj6H4rR2lZ1xVBdVr60KQv9JYpSY4B1Yh1/VtrU5rzj8az6P9EPmkLM8Vfumcds6/Rc3NX1R+NUMY2B1BTaTud6QAfAOxdw6Q3uzCsqhulgoQJBAPGyBvNMLnbkUUEPfitcVl3+NM7BsCuRmURFXwB1k7rKESS0egOrDNCWgOjeuTuOXMNpCTk1ahfZADf+nCXrOSkCQQCtSKSSD81QH5LBolCXy0qXWQKGmdm5K4z1MtZFx++SO6SE3CV/HXcO4C+kJ19Z/+YTbYHvpw3UVplCKRyhfFrNAkA8o/kgc/24cMJ+O1/hizJUNOKU+X21ALveqDUUzWs6U1aHygxO/UyizRAc3TzGV4qosKLSyrcKsrReWDBfRyw5AkBR7yNBnQ8rb4Jo5GLPI2Slo4S6OEzmbV09I0iFvj/dGS51U9K3BCujcQWVzLgdSg5z6TejJY44dKoKyn2rLa2RAkEApX8rAO7VYJXdgldSiQObEqjN3os7drs2N6q4khuZgRr9xmrgAHWNljC9PtVNF//h2TMAqid66m7k2LvI92EsxA==";

	/** 加密方式 */
	public static final String RSA_ALGORITHM = "RSA";

	/**
	 * RSA私钥解密
	 * @param data 加密后的字符串数据
	 * @return 明文
	 */
	private static String decryptRSA(String data) throws Exception {
		//base64编码的私钥
		byte[] privateKeyArray = Base64.decodeBase64(AnyviewSecurityUtil.PRIVATE_KEY.getBytes());

		//64位解码加密后的字符串数据
		byte[] dataArray = Base64.decodeBase64(data.getBytes());

		PrivateKey privateKey = KeyFactory.getInstance(RSA_ALGORITHM).generatePrivate(new PKCS8EncodedKeySpec(privateKeyArray));

		//RSA解密
		Cipher cipher = Cipher.getInstance(RSA_ALGORITHM);
		cipher.init(Cipher.DECRYPT_MODE, privateKey);
		return new String(cipher.doFinal(dataArray), StandardCharsets.UTF_8);
	}

	/**
	 * @param password 加密过的密码+时间
	 * @return 密码明文
	 */
	public static String decrypt(String password) throws Exception {
		String getPass = decryptRSA(password);
		return StringUtils.substringBeforeLast(getPass, ",");
	}
}
