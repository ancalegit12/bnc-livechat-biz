package com.bnc.livechat.server.interceptor;

import com.bnc.neith.basic.request.dto.RequestWrap;
import com.bnc.neith.web.utils.HttpUtil;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.handler.HandlerInterceptorAdapter;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 请求头处理
 *
 * @author yangfei
 */
@Component
public class BaseInterceptor extends HandlerInterceptorAdapter {

	private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(BaseInterceptor.class);


	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
			throws Exception {
		//String realIp = HttpUtil.getIp(request);
		RequestWrap.getThreadLocal().set(HttpUtil.getCommonHeader(request));
		//request.setAttribute(FieldConstants.BEGIN, System.currentTimeMillis());
		return true;
	}

	@Override
	public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler,
			ModelAndView modelAndView) throws Exception {
	}

	@Override
	public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex)
			throws Exception {
		// 获取请求的traceId
//		String requestId = request.getHeader(FieldConstants.TRACE_ID);
//		long begin = (long) request.getAttribute(FieldConstants.BEGIN);
//		long end = System.currentTimeMillis();
//		String info = String.format("RequestId:  %s  URL:  %s  ProcessTime:  %s", requestId, request.getRequestURI(), (end - begin));
//		log.info(info);
		RequestWrap.getThreadLocal().remove();
	}

	@Override
	public void afterConcurrentHandlingStarted(HttpServletRequest request, HttpServletResponse response, Object handler)
			throws Exception {
	}

}
