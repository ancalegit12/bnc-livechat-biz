package com.bnc.livechat.server.filter;

import com.alibaba.fastjson.JSON;
import com.bnc.livechat.server.constant.FieldConstants;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.byb.api.exception.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;

/*@Configuration
@Order(1)*/
public class SecurityFilter implements Filter {
	private static Logger logger = LoggerFactory.getLogger(SecurityFilter.class);

	/**
	 * 初始化操作
	 */
	@Override
	public void init(FilterConfig filterConfig) throws ServletException {
		try {
			SecurityManager.init(filterConfig);
		} catch (IOException e) {
			e.printStackTrace();
		}

	}

	/**
	 * 安全审核 
	 */
	@Override
	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
			throws IOException, ServletException {
		/** 判断是否使用HTTP **/
		checkRequestResponse(request, response);
		/** 转型 **/
		HttpServletRequest httpRequest = (HttpServletRequest) request;
		HttpServletResponse httpResponse = (HttpServletResponse) response;
		/** http信息封装类 **/
		SecHttpRequestWrapper secRequest = new SecHttpRequestWrapper(httpRequest);

		boolean attack = false;
		Integer streamFlag =0;
		String contentType = secRequest.getContentType();

		if (!SecurityManager.isNullStr(contentType)) {
			/** 处理XML流、json流、普通request **/
			if (contentType.equalsIgnoreCase("application/xml") || contentType.equalsIgnoreCase("text/xml")) {
				attack = secRequest.checkXXE();
				streamFlag = 1;
			} else if (contentType.equalsIgnoreCase("application/json")) {
				attack = secRequest.validateJson();
				streamFlag = 1;
			} else {
				attack = secRequest.validateParameter();
			}
		} else {
			attack = secRequest.validateParameter();
		}

		if (attack) {
			if (SecurityConfig.IS_LOG) {				
				/** 记录攻击访问日志 **/
				String ip = secRequest.getRemoteAddr();				
				String body = SecurityUtil.getParams(secRequest,streamFlag);
				ip = ip.equals("0:0:0:0:0:0:0:1") ? "127.0.0.1" : ip;
				logger.warn("securityFilter: request {} be attacked by ip {}; body detail: {}", httpRequest.getRequestURI(), ip, body);
			}
			if (SecurityConfig.IS_CHAIN) {				
				logger.warn("securityFilter: block");
				ApiResponse<Object> error = ApiResponse.error(ErrorCode.ILLEGAL_INPUT);
				PrintWriter writer = null;
				try {
					writer = httpResponse.getWriter();
					String languageId = secRequest.getHeader(FieldConstants.LANGUAGE_ID);
					// 这里不做太多的细分
					if ("en".equalsIgnoreCase(languageId)) {
						error.setErrMsg("Content input error");
					} else {
						error.setErrMsg("Kesalahan input konten");
					}
					writer.write(JSON.toJSONString(error));
					writer.flush();
				}catch (Exception e) {
					logger.error(e.getMessage(), e);
				} finally {
					if (writer != null) {
						writer.close();
					}
				}
				return;
			}

		}

		chain.doFilter(secRequest, response);

	}

	/**
	 * 销毁操作
	 */
	@Override
	public void destroy() {
		SecurityManager.destroy();
	}

	/**
	 * 判断Request ,Response 类型
	 * 
	 * @param request
	 *            ServletRequest
	 * @param response
	 *            ServletResponse
	 * @throws ServletException
	 */
	private void checkRequestResponse(ServletRequest request, ServletResponse response) throws ServletException {
		if (!(request instanceof HttpServletRequest)) {
			throw new ServletException("Can only process HttpServletRequest");

		}
		if (!(response instanceof HttpServletResponse)) {
			throw new ServletException("Can only process HttpServletResponse");
		}
	}

}
