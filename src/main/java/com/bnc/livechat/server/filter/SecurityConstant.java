package com.bnc.livechat.server.filter;

public class SecurityConstant {
	/**
	 * 配置文件标签 isCheckUrl
	 */
	public static String IS_CHECK_URL = "isCheckUrl";
	/**
	 * 配置文件标签 isCheckXSSHeader
	 */
	public static String IS_CHECK_XSS_HEADER = "isCheckXSSHeader";

	/**
	 * 配置文件标签 isCheckXSSParameter
	 */
	public static String IS_CHECK_XSS_PARAMETER = "isCheckXSSParameter";

	/**
	 * 配置文件标签 isCheckXXEParameter
	 */
	public static String IS_CHECK_XXE = "isCheckXXE";

	/**
	 * 配置文件标签 isCheckFileReadParameter
	 */
	public static String IS_CHECK_FILEREAD_PARAMETER = "isCheckFileReadParameter";

	/**
	 * 配置文件标签 isCheckSQLParameter
	 */
	public static String IS_CHECK_SQL_PARAMETER = "isCheckSQLParameter";

	/**
	 * 配置文件标签 isLog
	 */
	public static String IS_LOG = "isLog";

	/**
	 * 配置文件标签 isChain
	 */
	public static String IS_CHAIN = "isChain";

	/**
	 * 配置文件标签 xssReplace
	 */
	public static String XSS_REPLACE = "xssReplace";

	/**
	 * 配置文件标签 sqlEncode
	 */
	public static String SQL_ENCODE = "sqlEncode";

	/**
	 * 配置文件标签 xssRegexList
	 */
	public static String XSS_REGEX_LIST = "xssRegexList";
	/**
	 * 配置文件标签 sqlRegexList
	 */
	public static String SQL_REGEX_LIST = "sqlRegexList";
	/**
	 * 配置文件标签 xxeRegexList
	 */
	public static String XXE_REGEX_LIST = "xxeRegexList";
	/**
	 * 配置文件标签 fileReadRegexList
	 */
	public static String FILEREAD_REGEX_LIST = "fileReadRegexList";

	/**
	 * 替换非法字符的字符串
	 */
	public static String REPLACEMENT = "";

	/**
	 * FILTER_ERROR_PAGE:过滤后错误页面
	 */
	public static String FILTER_ERROR_PAGE = "/WEB-INF/jsp/error.jsp";

}
