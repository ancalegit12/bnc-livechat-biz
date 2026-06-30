package com.bnc.livechat.server.config;

import com.bnc.livechat.server.interceptor.BaseInterceptor;
import com.bnc.livechat.server.interceptor.DuplicateRequestInterceptor;
import com.bnc.livechat.server.interceptor.SecurityInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

	@Autowired
	BaseInterceptor baseInterceptor;

	@Autowired
	DuplicateRequestInterceptor duplicateRequestInterceptor;
	/**
	 * 添加拦截器
	 */
	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(baseInterceptor);
//		registry.addInterceptor(securityInterceptor);
		registry.addInterceptor(duplicateRequestInterceptor).order(Ordered.LOWEST_PRECEDENCE);
	}

}
