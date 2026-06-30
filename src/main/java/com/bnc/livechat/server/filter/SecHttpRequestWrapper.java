package com.bnc.livechat.server.filter;

import org.apache.commons.io.IOUtils;

import javax.servlet.ReadListener;
import javax.servlet.ServletException;
import javax.servlet.ServletInputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import java.io.*;
import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.util.Enumeration;
import java.util.Map;
import java.util.Set;

public class SecHttpRequestWrapper extends HttpServletRequestWrapper {

	/* body初始化 */

	private byte[] body = new byte[0];

	public SecHttpRequestWrapper(HttpServletRequest request) throws IOException {
		super(request);
		/*
		 * json格式处理,XML格式处理
		 *
		 */
		if (request.getContentLength() != -1) {
			if (!SecurityManager.isNullStr(request.getContentType())) {
				if (request.getContentType().equalsIgnoreCase("application/json")) {
					if (SecurityConfig.XSS_REPLACE || SecurityConfig.SQL_ENCODE) {
						String jsonData = SecurityUtil.getJsonBodyString(request);
						String result = jsonData;
						if (SecurityConfig.XSS_REPLACE) {
							result = SecurityManager.xssReplace(jsonData);
						}
						if (SecurityConfig.SQL_ENCODE) {
							if (SecurityManager.sqlMatches(jsonData)) {
								result = SecurityUtil.sqlFilterJson(jsonData);
							}
						}

						body = result.getBytes(Charset.forName("UTF-8"));
					} else {
						body = IOUtils.toByteArray(request.getInputStream());
					}
				}

				if (request.getContentType().equalsIgnoreCase("application/xml")
						|| request.getContentType().equalsIgnoreCase("text/xml")) {

					ServletInputStream sip = request.getInputStream();
					body = new byte[request.getContentLength()];
					sip.read(body, 0, request.getContentLength());

				}
			}
		}
	}

	@Override
	public String getHeader(String name) {
		String value = super.getHeader(name);
		// 若开启特殊字符替换，对特殊字符进行替换
		if (SecurityConfig.XSS_REPLACE) {
			value = SecurityManager.xssReplace(value);
		}
		return value;
	}

	@Override
	public String getParameter(String name) {
		String value = super.getParameter(name);
		// 若开启特殊字符替换，对特殊字符进行替换
		if (SecurityConfig.XSS_REPLACE) {
			value = SecurityManager.xssReplace(value);
		}

		if (SecurityConfig.SQL_ENCODE) {
			if (SecurityManager.sqlMatches(value)) {
				value = SecurityManager.sqlEncode(value);
			}
		}
		return value;
	}

	/*
	 *
	 *
	 * getQueryString()默认进行encode，处理会有影响，所以先decode处理后再encode（默认编码：UTF-8）
	 *
	 *
	 */
	@Override
	public String getQueryString() {

		try {

			if (super.getQueryString() == null)

				return (null);

			String getQueryString = java.net.URLDecoder.decode(super.getQueryString(), "UTF-8");

			if (SecurityConfig.XSS_REPLACE) {
				getQueryString = SecurityManager.xssReplace(getQueryString);
			}

			if (SecurityConfig.SQL_ENCODE) {
				if (SecurityManager.sqlMatches(getQueryString)) {
					getQueryString = SecurityManager.sqlEncode(getQueryString);
				}
			}

			// Filter
			return java.net.URLEncoder.encode(getQueryString, "UTF-8");

		} catch (UnsupportedEncodingException e) {

			/* 出现异常，优先考虑业务 */
			return super.getQueryString();

		}

	}

	@Override
	public String[] getParameterValues(String name) {

		String[] values = super.getParameterValues(name);

		if (values != null) {

			for (int i = 0; i < values.length; i++) {

				if (SecurityConfig.XSS_REPLACE) {
					values[i] = SecurityManager.xssReplace(values[i]);
				}

				if (SecurityConfig.SQL_ENCODE) {
					if (SecurityManager.sqlMatches(values[i])) {
						values[i] = SecurityManager.sqlEncode(values[i]);
					}
				}

			}

		}

		return values;
	}

	@Override
	public Map<String, String[]> getParameterMap() {

		Map<String, String[]> requestParams = super.getParameterMap();

		try {

			Method method = null;
			method = requestParams.getClass().getMethod("setLocked", new Class[]{boolean.class});
			method.invoke(requestParams, new Object[]{new Boolean(false)});

			for (String key : requestParams.keySet()) {

				String[] values = requestParams.get(key);

				for (int i = 0; i < values.length; i++) {

					if (SecurityConfig.XSS_REPLACE) {
						values[i] = SecurityManager.xssReplace(values[i]);
					}

					if (SecurityConfig.SQL_ENCODE) {
						if (SecurityManager.sqlMatches(values[i])) {
							values[i] = SecurityManager.sqlEncode(values[i]);
						}
					}

				}

				requestParams.put(key, values);

			}

			method.invoke(requestParams, new Object[]{new Boolean(true)});

		} catch (Exception e) {

			/* 出现异常，优先考虑业务 */
			return super.getParameterMap();

		}

		return requestParams;

	}

	/**
	 * URL webshell访问检查；没有违规的数据，就返回false;
	 *
	 * @return
	 */
	private boolean checkUrl() {
		String uri = this.getRequestURI();
		if (uri == null)
			return false;
		if (uri.toLowerCase().endsWith(".jsp") || uri.toLowerCase().endsWith(".jspx")) {

			System.out.println("************ securityFilter webShell: " + uri + " 403!!! ************");

			return true;
		}
		return false;
	}

	/**
	 * header中检查XSS;没有违规的数据，就返回false;
	 *
	 * @return
	 */
	private boolean checkXSSHeader() {
		Enumeration<String> headerParams = this.getHeaderNames();
		while (headerParams.hasMoreElements()) {
			String headerName = headerParams.nextElement();
			String headerValue = this.getHeader(headerName);
			if (SecurityManager.xssMatches(headerValue)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * param中检查XSS;没有违规的数据，就返回false;
	 *
	 * @return
	 */
	private boolean checkXSSParameter() {

		Map<String, String[]> submitParams = this.getParameterMap();
		Set<String> submitNames = submitParams.keySet();
		for (String submitName : submitNames) {
			Object submitValues = submitParams.get(submitName);

			for (String submitValue : (String[]) submitValues) {
				if (SecurityManager.xssMatches((String) submitValue)) {
					return true;
				}
			}
		}

		return false;
	}

	/**
	 * param中检查SQL INJECTION;没有违规的数据，就返回false;
	 *
	 * @return
	 */
	private boolean checkSQLParameter() {

		Map<String, String[]> submitParams = this.getParameterMap();
		Set<String> submitNames = submitParams.keySet();
		for (String submitName : submitNames) {
			Object submitValues = submitParams.get(submitName);

			for (String submitValue : (String[]) submitValues) {
				if (SecurityManager.sqlMatches((String) submitValue)) {
					return true;
				}
			}
		}

		return false;
	}

	/*
	 * 漏洞类型XXE(xml实体注入)处理：
	 *
	 * 这里先处理Content-Type: application/xml和text/xml，项目实现代码xml传入解析，
	 *
	 * Content-Type: application/x-www-form-urlencoded等parameter方式的xml字符串解析，
	 * 如果处理误杀率可能太高，暂不处理
	 *
	 */
	public boolean checkXXE() throws IOException {

		if (super.getContentLength() != -1) {

			ServletInputStream sip = this.getInputStream();

			byte[] tmpBody = new byte[super.getContentLength()];

			sip.read(tmpBody, 0, super.getContentLength());

			// XXE
			if (SecurityManager.xxeMatches(new String(tmpBody))) {
				return true;
			}

		}
		return false;
	}

	/**
	 * 文件读取检查；没有违规的数据，就返回false;
	 *
	 * @return
	 */
	private boolean checkFileReadParameter() {

		Map<String, String[]> submitParams = this.getParameterMap();
		Set<String> submitNames = submitParams.keySet();
		for (String submitName : submitNames) {
			Object submitValues = submitParams.get(submitName);

			for (String submitValue : (String[]) submitValues) {
				if (SecurityManager.fileReadMatches((String) submitValue)) {
					return true;
				}
			}
		}

		return false;
	}

	/**
	 * key-value类型参数安全校验
	 * 没有违规的数据，就返回false; 若存在违规数据，根据配置信息判断是否跳转到错误页面
	 *
	 * @param
	 * @return boolean
	 * @throws IOException
	 * @throws ServletException
	 */
	public boolean validateParameter() throws ServletException, IOException {

		// 开始URL校验，对URL信息进行校验
		if (SecurityConfig.IS_CHECK_URL) {
			if (this.checkUrl()) {
				return true;
			}
		}

		// 开始XSS header校验
		if (SecurityConfig.IS_CHECK_XSS_HEADER) {
			if (this.checkXSSHeader()) {
				return true;
			}
		}

		// 开始XSS parameter校验
		if (SecurityConfig.IS_CHECK_XSS_PARAMETER) {
			if (this.checkXSSParameter()) {
				return true;
			}
		}

		// 开始参数SQL注射校验		
		if (SecurityConfig.IS_CHECK_SQL_PARAMETER) {
			if (this.checkSQLParameter()) {
				return true;
			}
		}

		// 开始file read parameter校验
		if (SecurityConfig.IS_CHECK_FILEREAD_PARAMETER) {
			if (this.checkFileReadParameter()) {
				return true;
			}
		}

		return false;
	}

	/**
	 * 对json流进行安全校验
	 * 没有违规的数据，就返回false; 若存在违规数据，根据配置信息判断是否跳转到错误页面
	 *
	 * @param
	 * @return boolean
	 * @throws IOException
	 * @throws ServletException
	 */
	public boolean validateJson() throws ServletException, IOException {
		// 开始URL校验，对URL信息进行校验
//		if (SecurityConfig.IS_CHECK_URL) {
//			if (this.checkUrl()) {
//				return true;
//			}
//		}
//
//		/*
//		 * json格式check
//		 *
//		 */
//		if (super.getContentLength() != -1) {
//
//			String jsonData = this.getJsonBodyString();
//
//			if (SecurityConfig.IS_CHECK_XSS_PARAMETER) {
//				if (SecurityManager.xssMatches(jsonData)) {
//					return true;
//				}
//			}
//			if (SecurityConfig.IS_CHECK_SQL_PARAMETER) {
//				if (SecurityManager.sqlMatches(jsonData)) {
//					return true;
//				}
//			}
//
//		}

		return false;
	}

	/* 注意：application/json，流将可重复读取 */

	public BufferedReader getReader() throws IOException {

		if (super.getContentType().equalsIgnoreCase("application/json")
				|| super.getContentType().equalsIgnoreCase("application/xml")
				|| super.getContentType().equalsIgnoreCase("text/xml")) {

			return new BufferedReader(new InputStreamReader(getInputStream()));

		} else {

			return super.getReader();

		}

	}

	/* 注意：application/json，流将可重复读取 */

	public ServletInputStream getInputStream() throws IOException {

		if (super.getContentType().equalsIgnoreCase("application/json")
				|| super.getContentType().equalsIgnoreCase("application/xml")
				|| super.getContentType().equalsIgnoreCase("text/xml")) {

			final java.io.ByteArrayInputStream bais = new java.io.ByteArrayInputStream(body);

			return new ServletInputStream() {

				@Override
				public boolean isFinished() {
					return false;
				}

				@Override
				public boolean isReady() {
					return false;
				}

				@Override
				public void setReadListener(ReadListener listener) {

				}

				public int read() throws IOException {

					return bais.read();

				}

			};

		} else {

			return super.getInputStream();

		}

	}

	/**
	 * 将json流转换为String
	 **/
	public String getJsonBodyString() {
		StringBuilder sb = new StringBuilder();
		InputStream inputStream = null;
		BufferedReader reader = null;
		try {
			inputStream = this.getInputStream();
			reader = new BufferedReader(new InputStreamReader(inputStream, Charset.forName("UTF-8")));
			String line = "";
			while ((line = reader.readLine()) != null) {
				sb.append(line);
			}

		} catch (IOException e) {
			e.printStackTrace();
		} finally {
			if (inputStream != null) {
				try {
					inputStream.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}

			if (reader != null) {
				try {
					reader.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
		}

		return sb.toString();

	}

}
