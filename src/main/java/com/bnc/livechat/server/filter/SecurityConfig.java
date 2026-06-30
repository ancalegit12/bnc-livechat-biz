package com.bnc.livechat.server.filter;

/**
 * @author tony
 * 安全过滤配置信息类
 */
public class SecurityConfig {
	/**
	 * CHECK_URL：是否开启URL校验
	 */
	public static boolean IS_CHECK_URL;
	/**
	 * CHECK_HEADER：是否开启XSS校验
	 */
	public static boolean IS_CHECK_XSS_HEADER;

	/**
	 * CHECK_PARAMETER：是否开启XSS校验
	 */
	public static boolean IS_CHECK_XSS_PARAMETER = false;

	/**
	 * CHECK_PARAMETER：是否开启XXE校验
	 */
	public static boolean IS_CHECK_XXE;

	/**
	 * CHECK_PARAMETER：是否开启FILEREAD校验
	 */
	public static boolean IS_CHECK_FILEREAD_PARAMETER;

	/**
	 * CHECK_PARAMETER：是否开启SQL校验
	 */
	public static boolean IS_CHECK_SQL_PARAMETER;

	/**
	 * IS_LOG：是否记录日志
	 */
	public static boolean IS_LOG;

	/**
	 * IS_LOG：是否中断操作
	 */
	public static boolean IS_CHAIN;

	/**
	 * REPLACE：是否开启替换
	 */
	public static boolean XSS_REPLACE;

	/**
	 * REPLACE：是否开启SQL ENCODE
	 */
	public static boolean SQL_ENCODE;

}
