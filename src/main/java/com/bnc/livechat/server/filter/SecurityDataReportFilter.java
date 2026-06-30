package com.bnc.livechat.server.filter;

import com.akulaku.platform.components.base.util.domain.ALResponse;
import com.akulaku.platform.components.serviceframework.client.annotations.ALClient;
import com.alibaba.csp.sentinel.util.StringUtil;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.JSONValidator;
import com.bnc.livechat.server.config.FeatureConfig;
import com.bnc.livechat.server.constant.FieldConstants;
import com.bnc.livechat.server.eum.SecurityUriEnum;
import com.bnc.neith.basic.request.dto.CommonReq;
import com.bnc.risk.api.dto.SecurityBizResultReportReq;
import com.bnc.risk.api.service.SecurityService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StreamUtils;

import javax.annotation.Resource;
import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

@Configuration
public class SecurityDataReportFilter implements Filter {

	private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(SecurityDataReportFilter.class);

	@ALClient(timeout = com.byb.api.constant.FieldConstants.RPC_TIME_OUT)
	private SecurityService securityService;

	@Resource
	private FeatureConfig featureConfig;

	@Value("${spring.application.name:}")
	private String appName;

	@Override
	public void init(FilterConfig filterConfig) throws ServletException {
		log.info("+++安全数据上报过滤器。");
	}

	@Override
	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
		HttpServletRequest req = (HttpServletRequest) request;
		HttpServletResponse resp = (HttpServletResponse)response;
		RepeatReadHttpRequestWrapper requestWrapper = new RepeatReadHttpRequestWrapper(req);

		if(!featureConfig.getDataReportSwitch()){
			log.info("DataReportSwitch is off");
			chain.doFilter(requestWrapper, resp);
			return;
		}
		// 跳过不是安全的请求
		if (!SecurityUriEnum.uriIsSecurityScene(req.getRequestURI())){
			log.info("security biz filter not security path={}", req.getRequestURI());
			chain.doFilter(requestWrapper, resp);
			return;
		}

		// 业务结果上报至安全
		String operationId;
		String phoneNumber;
		String requestJsonStrBody = StreamUtils.copyToString(requestWrapper.getInputStream(), StandardCharsets.UTF_8);
		try {
			log.info("security biz req={}", requestJsonStrBody);
			boolean isLegalJson = JSONValidator.from(requestJsonStrBody).validate();
			if (!isLegalJson){
				chain.doFilter(requestWrapper, resp);
				return;
			}

			// 请求体获取
			JSONObject requestJsonBody = JSONObject.parseObject(requestJsonStrBody);
			if (Objects.isNull(requestJsonBody)){
				log.warn("security biz result report fail request is null");
				chain.doFilter(requestWrapper, resp);
				return;
			}

			// 安全参数校验
			operationId = requestJsonBody.getString("operationId");
			phoneNumber = requestJsonBody.getString("phoneNumber");
			if (Objects.isNull(operationId)){
				log.warn("security biz result report fail param unavailable");
				chain.doFilter(requestWrapper, resp);
				return;
			}
		} catch (Exception e) {
			log.error("security biz filter error", e);
			chain.doFilter(requestWrapper, resp);
			return;
		}

		// 获取相应参数
		ResponseWrapper responseWrapper = new ResponseWrapper(resp);
		// 先把过滤器执行完成
		chain.doFilter(requestWrapper, responseWrapper);

		try {
			log.info("security biz result resp={}", responseWrapper.getJsonString());

			// 业务结果上报至安全
			SecurityBizResultReportReq reportReq = new SecurityBizResultReportReq();
			reportReq.setPhoneNumber(StringUtil.isBlank(phoneNumber) ? "" : phoneNumber);
			reportReq.setOperationId(operationId);

			// 响应体获取
			JSONValidator respIsJson = JSONValidator.fromUtf8(responseWrapper.getJsonString().getBytes(StandardCharsets.UTF_8));
			if (respIsJson.validate()){
				reportReq.setBizRespJson(JSONObject.parseObject(responseWrapper.getJsonString()));
			} else {
				reportReq.setBizRespJson(new JSONObject());
			}

			reportReq.setReportBizSys(appName);
			CommonReq commonReq = CommonReq.build(req.getHeader(FieldConstants.X_Real_IP),
					req.getHeader(FieldConstants.LANGUAGE_ID),
					req.getHeader(FieldConstants.APP_VERSION),
					req.getHeader(FieldConstants.DEVICE_TYPE),
					StringUtils.isEmpty(req.getHeader(FieldConstants.UID)) ? null : Long.parseLong(req.getHeader(FieldConstants.UID)),
					req.getHeader(FieldConstants.DEVICE_ID),
					req.getHeader(FieldConstants.ECIF_ID),
					req.getHeader(FieldConstants.APP_ID),
					req.getHeader(FieldConstants.OS_VERSION),
					req.getHeader(FieldConstants.SOURCE_CHANNEL),
					req.getHeader(FieldConstants.NAME),
					req.getHeader(FieldConstants.DEVICE_MODE),
					req.getHeader(FieldConstants.ADJUST_ID),
					req.getHeader(FieldConstants.DEVICE_UUID),
					req.getHeader(FieldConstants.ANDROID_ID));
			ALResponse<Void> reportResp = securityService.securityBizResultReport(reportReq, commonReq);

			log.info("security biz result report resp={}", JSONObject.toJSONString(reportResp));
		} catch (Exception e){
			// 上报异常不能影响业务执行
			log.error("security biz result report error", e);
		}

		// 响应流写出
		resp.getOutputStream().write(responseWrapper.getBytes());
	}

	@Override
	public void destroy() {

	}
}
