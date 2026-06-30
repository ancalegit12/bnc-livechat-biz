package com.bnc.livechat.server.util;

import org.apache.commons.lang3.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * yangfei
 * 格式校验工具类
 */
public class ValidateUtil {

	private static final String emailReg = "^[0-9A-Za-z][\\.\\-_0-9A-Za-z]*@[0-9A-Za-z]+(?:\\.[0-9A-Za-z]+)+$";

	private static final String phoneNumberReg = "^[8][0-9]{7,12}$";

	private static final String phonePrefix = "0";

	private static final String containerNumber =  ".*\\d+.*";

	private static final int MAX_GROUP_NAME_BYTE_LENGTH = 30;

	private static  final int MAX_GROUP_INTRODUCTION_BYTE_LENGTH = 240;

	private ValidateUtil() {

	}

	/**
	 * 校验邮箱格式
	 * @param email
	 * @return
	 */
	public static boolean checkMailFormat(String email) {
		if (StringUtils.isBlank(email)) {
			return false;
		}
		return doRegexMatcher(emailReg, email);
	}

	/**
	 * 电话格式
	 * @param phoneNumber
	 * @return
	 */
	public static boolean checkPhoneNumberFormat(String phoneNumber) {
		//  校验手机号格式
		if (StringUtils.isBlank(phoneNumber)) {
			return false;
		}
		Pattern pattern = Pattern.compile(phoneNumberReg);
		return pattern.matcher(phoneNumber).matches();
	}

	/**
	 * 去掉手机号前缀：+62、62或者0开头
	 * @param phoneNumber
	 * @return
	 */
	public static String removeMobilePrefix(String phoneNumber) {
		if (StringUtils.isEmpty(phoneNumber)) {
			return StringUtils.EMPTY;
		}
		return phoneNumber.replaceAll("^(\\+62|62|0)", StringUtils.EMPTY);
	}

	/**
	 * 新版本手机号清洗
	 * 去掉手机号前缀：+62、62或者0开头
	 * 去掉所有的空格
	 * 去掉所有的-号
	 * @param phoneNumber
	 * @return
	 */
	public static String removeMobilePrefixV2(String phoneNumber) {
		if (StringUtils.isEmpty(phoneNumber)) {
			return StringUtils.EMPTY;
		}
		return phoneNumber.replaceAll("^(\\+62|620|062|0|62)", StringUtils.EMPTY).replaceAll("\\s*", StringUtils.EMPTY).replaceAll("-", StringUtils.EMPTY);
	}

	private static boolean doRegexMatcher(String matchRule, String matchStr) {
		Pattern pattern = Pattern.compile(matchRule);
		return pattern.matcher(matchStr).matches();
	}

	public static String formatPhoneNumber(String phoneNumber) {
		if (phoneNumber.startsWith(phonePrefix)) {
			return phoneNumber.substring(1);
		}
		return phoneNumber;
	}

	/**
	 * 校验用户名，不能含有数字
	 * @param fullName
	 * @return
	 */
	public static boolean checkFullName(String fullName) {
		//  校验手机号格式
		if (StringUtils.isBlank(fullName)) {
			return false;
		}
		Pattern pattern = Pattern.compile(containerNumber);
		return pattern.matcher(fullName).matches();
	}

	/**
	 * @description: 校验群聊名称长度
	 * @return: boolean
	 */
	public static boolean checkGroupName(String name) {
		if (StringUtils.isBlank(name)) {
			return true;
		}
		byte[] bytes = name.getBytes(StandardCharsets.UTF_8);
		return bytes.length <= MAX_GROUP_NAME_BYTE_LENGTH;
	}

	public static boolean checkGroupIntroduction(String introduction) {
		if (StringUtils.isBlank(introduction)) {
			return false;
		}
		byte[] bytes = introduction.getBytes(StandardCharsets.UTF_8);
		return bytes.length <= MAX_GROUP_INTRODUCTION_BYTE_LENGTH;
	}
}
