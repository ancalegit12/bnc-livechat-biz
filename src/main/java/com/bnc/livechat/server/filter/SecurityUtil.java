package com.bnc.livechat.server.filter;

import javax.servlet.http.HttpServletRequest;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.Map;

public class SecurityUtil {

	/*
	 * 获取json请求body,并过滤特殊字符。
	 *
	 *
	 * @parama request
	 *
	 * @return string
	 *
	 *
	 */

	public static String getJsonBodyString(HttpServletRequest request) {
		StringBuilder sb = new StringBuilder();
		InputStream inputStream = null;
		BufferedReader reader = null;
		try {
			inputStream = request.getInputStream();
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

	public static String sqlFilterJson(String str) {

		if (str == null)
			return (null);

		char content[] = new char[str.length()];
		str.getChars(0, str.length(), content, 0);
		StringBuilder result = new StringBuilder(content.length + 50);

		for (int i = 0; i < content.length; i++) {

			switch (content[i]) {

				/* SQL注入，关键字符替换 */

				case '\'':
					result.append("''");
					break;
				case '=':
					result.append("\\=");
					break;

				default:
					result.append(content[i]);
			}

		}

		return (result.toString());

	}

	public static String getParams(HttpServletRequest request, Integer flag) throws IOException {

		if (flag == 1) {
			return streamReader(request);

		} else {
			return paramReader(request);

		}

	}

	// 参数读取
	private static String paramReader(HttpServletRequest request) throws IOException {
		String wholeStr = "";
		Map<String, String[]> requestParams = request.getParameterMap();

		for (String key : requestParams.keySet()) {
			wholeStr += key + ":";
			String[] values = requestParams.get(key);

			for (int i = 0; i < values.length; i++) {

				wholeStr += values[i];

			}

		}

		return wholeStr;
	}

	// 流读取
	private static String streamReader(HttpServletRequest request) throws IOException {
		BufferedReader br = request.getReader();
		String str, wholeStr = "";
		while ((str = br.readLine()) != null) {
			wholeStr += str;
		}
		return wholeStr;
	}

}
