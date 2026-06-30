package com.bnc.livechat.server.filter;


import org.dom4j.DocumentException;
import org.dom4j.Element;
import org.dom4j.io.SAXReader;
import org.owasp.esapi.ESAPI;
import org.owasp.esapi.codecs.MySQLCodec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.FilterConfig;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.regex.Pattern;

public class SecurityManager {
	private static Logger logger = LoggerFactory.getLogger(SecurityManager.class);

	/**
	 * REGEX：校验正则表达式
	 */
	public static String XSS_REGEX;
	public static String SQL_REGEX;
	public static String XXE_REGEX;
	public static String FILEREAD_REGEX;

	/**
	 * REGEX->PATTERN
	 */
	private static Pattern XSS_PATTERN;
	private static Pattern SQL_PATTERN;
	private static Pattern XXE_PATTERN;
	private static Pattern FILEREAD_PATTERN;


	private SecurityManager() {
		//不可被实例化
	}

	public static void init(FilterConfig config) throws IOException {
		logger.info("SecurityManager init(FilterConfig config) begin");
		/** 读取配置文件 **/
		InputStream ips = SecurityManager.class.getClassLoader().getResourceAsStream("security_config.xml");

		/** 初始化安全过滤配置 **/
		try {
			if (initConfig(ips)) {
				// 生成匹配器				
				XSS_PATTERN = Pattern.compile(XSS_REGEX, Pattern.CASE_INSENSITIVE);
				SQL_PATTERN = Pattern.compile(SQL_REGEX, Pattern.CASE_INSENSITIVE);
				XXE_PATTERN = Pattern.compile(XXE_REGEX, Pattern.CASE_INSENSITIVE);
				FILEREAD_PATTERN = Pattern.compile(FILEREAD_REGEX, Pattern.CASE_INSENSITIVE);
			}
		} catch (DocumentException e) {
			logger.error("安全过滤配置文件security_config.xml加载异常", e);
		}
		logger.info("SecurityManager init(FilterConfig config) end");
	}

	/**
	 * 读取安全审核配置文件security_config.xml
	 * 设置SecurityConfig配置信息
	 *
	 * @param path 配置文件地址  src/main/resources/security_config.xml
	 * @return
	 * @throws DocumentException
	 */

	public static boolean initConfig(InputStream ips) throws DocumentException {
		Element superElement = new SAXReader().read(ips).getRootElement();

		SecurityConfig.IS_CHECK_URL = new Boolean(getEleValue(superElement, SecurityConstant.IS_CHECK_URL));
		SecurityConfig.IS_CHECK_XSS_HEADER = new Boolean(getEleValue(superElement, SecurityConstant.IS_CHECK_XSS_HEADER));
		SecurityConfig.IS_CHECK_XSS_PARAMETER = new Boolean(getEleValue(superElement, SecurityConstant.IS_CHECK_XSS_PARAMETER));
		SecurityConfig.IS_CHECK_XXE = new Boolean(getEleValue(superElement, SecurityConstant.IS_CHECK_XXE));
		SecurityConfig.IS_CHECK_FILEREAD_PARAMETER = new Boolean(getEleValue(superElement, SecurityConstant.IS_CHECK_FILEREAD_PARAMETER));
		SecurityConfig.IS_CHECK_SQL_PARAMETER = new Boolean(getEleValue(superElement, SecurityConstant.IS_CHECK_SQL_PARAMETER));
		SecurityConfig.IS_LOG = new Boolean(getEleValue(superElement, SecurityConstant.IS_LOG));
		SecurityConfig.IS_CHAIN = new Boolean(getEleValue(superElement, SecurityConstant.IS_CHAIN));
		SecurityConfig.XSS_REPLACE = new Boolean(getEleValue(superElement, SecurityConstant.XSS_REPLACE));
		SecurityConfig.SQL_ENCODE = new Boolean(getEleValue(superElement, SecurityConstant.SQL_ENCODE));

		Element xssRegexEle = superElement.element(SecurityConstant.XSS_REGEX_LIST);
		Element sqlRegexEle = superElement.element(SecurityConstant.SQL_REGEX_LIST);
		Element xxeRegexEle = superElement.element(SecurityConstant.XXE_REGEX_LIST);
		Element fileReadRegexEle = superElement.element(SecurityConstant.FILEREAD_REGEX_LIST);

		XSS_REGEX = initRegexValue(xssRegexEle, SecurityConstant.XSS_REGEX_LIST);
		SQL_REGEX = initRegexValue(sqlRegexEle, SecurityConstant.SQL_REGEX_LIST);
		XXE_REGEX = initRegexValue(xxeRegexEle, SecurityConstant.XXE_REGEX_LIST);
		FILEREAD_REGEX = initRegexValue(fileReadRegexEle, SecurityConstant.FILEREAD_REGEX_LIST);

		if (XSS_REGEX == null || SQL_REGEX == null || XXE_REGEX == null || FILEREAD_REGEX == null) return false;

		logger.info("XSS_REGEX: {}", XSS_REGEX);
		logger.info("SQL_REGEX: {}", SQL_REGEX);
		logger.info("XXE_REGEX: {}", XXE_REGEX);
		logger.info("FILEREAD_REGEX: {}", FILEREAD_REGEX);

		return true;
	}

	/**
	 * 从目标element中获取指定标签信息，若找不到该标签，记录错误日志
	 *
	 * @param element 目标节点
	 * @param tagName 制定标签
	 * @return
	 */
	private static String getEleValue(Element element, String tagName) {
		if (isNullStr(element.elementText(tagName))) {
			logger.error("安全过滤配置文件中没有 " + tagName + " 属性");
		}
		return element.elementText(tagName);
	}

	/**
	 * 从regex element中遍历REGEX信息，若找不到该标签，记录错误日志
	 *
	 * @param regexEle regex节点
	 * @param regexStr 遍历所得的regex字符串
	 * @return
	 */
	@SuppressWarnings("unchecked")
	private static String initRegexValue(Element regexEle, String regexCategory) {
		String regexStr = "";
		if (regexEle != null) {
			Iterator<Element> regexIt = regexEle.elementIterator();
			StringBuffer tempStr = new StringBuffer("");
			//xml的cdata标签传输数据时，会默认在\前加\，需要将\\替换为\
			while (regexIt.hasNext()) {
				Element regex = (Element) regexIt.next();
				String tmp = regex.getText();
				tmp = tmp.replaceAll("\\\\\\\\", "\\\\");
				tempStr.append(tmp);
				tempStr.append("|");
			}
			if (tempStr.charAt(tempStr.length() - 1) == '|') {
				regexStr = tempStr.substring(0, tempStr.length() - 1);
			} else {
				logger.error("安全过滤配置文件加载失败:正则表达式异常 " + tempStr.toString());
				return null;
			}
		} else {
			logger.error("安全过滤配置文件中没有 " + regexCategory + " 属性");
			return null;
		}

		return regexStr;
	}

	/**
	 * 对非法字符进行替换
	 *
	 * @param text
	 * @return
	 */
	public static String xssReplace(String text) {
		if (isNullStr(text)) {
			return text;
		} else {
			String clean = ESAPI.encoder().canonicalize(text, false);
			return clean.replaceAll(XSS_REGEX, SecurityConstant.REPLACEMENT);
		}
	}

	/**
	 * 对非法sql语句结构进行encoding，使用OWASP ESAPI接口
	 *
	 * @param text
	 * @return
	 */
	@SuppressWarnings("deprecation")
	public static String sqlEncode(String text) {
		if (isNullStr(text)) {
			return text;
		} else {
			MySQLCodec mysql = new MySQLCodec(MySQLCodec.MYSQL_MODE);
			return ESAPI.encoder().encodeForSQL(mysql, text);
		}
	}

	/**
	 * 匹配字符是否含XSS payload字符
	 *
	 * @param text
	 * @return
	 */
	public static boolean xssMatches(String text) {
		if (text == null) {
			return false;
		}
//		String clean = ESAPI.encoder().canonicalize(text, false);
//		return XSS_PATTERN.matcher(clean).find();
		return Boolean.FALSE;
	}

	/**
	 * 匹配字符是否含XXE  payload字符
	 *
	 * @param text
	 * @return
	 */
	public static boolean xxeMatches(String text) {
		if (text == null) {
			return false;
		}
		return XXE_PATTERN.matcher(text).find();
	}

	/**
	 * 匹配字符是否含file Read payload字符
	 *
	 * @param text
	 * @return
	 */
	public static boolean fileReadMatches(String text) {
		if (text == null) {
			return false;
		}
		String clean = ESAPI.encoder().canonicalize(text, false);
		return FILEREAD_PATTERN.matcher(clean).find();
	}

	/**
	 * 匹配字符是否含SQL Injection payload字符
	 *
	 * @param text
	 * @return
	 */
	public static boolean sqlMatches(String text) {
		if (text == null) {
			return false;
		}
		return SQL_PATTERN.matcher(text).find();
	}

	/**
	 * 释放关键信息
	 */
	public static void destroy() {
		XSS_PATTERN = null;
		XSS_REGEX = null;
		SQL_PATTERN = null;
		SQL_REGEX = null;
		XXE_PATTERN = null;
		XXE_REGEX = null;
		FILEREAD_PATTERN = null;
		FILEREAD_REGEX = null;
	}

	/**
	 * 判断是否为空串，建议放到某个工具类中
	 *
	 * @param value
	 * @return
	 */
	public static boolean isNullStr(String value) {
		return value == null || value.trim().equals("");
	}

}
