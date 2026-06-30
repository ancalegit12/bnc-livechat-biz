package com.bnc.livechat.server.interceptor;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.bnc.livechat.server.filter.SecuritySceneCodeEnum;
import com.bnc.livechat.server.manager.SecurityReportedDataManager;
import com.bnc.neith.basic.constants.FieldConstants;
import com.bnc.neith.basic.request.dto.RequestWrap;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.byb.api.dto.security.RecordSaveReq;
import com.byb.api.dto.security.StrategyRecordResp;
import com.byb.api.eum.SecurityVerifyRecordTypeEnum;
import com.byb.api.exception.ErrorCode;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.handler.HandlerInterceptorAdapter;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * @program: livechat-biz
 * @description:
 * @author: Huang Ying
 * @create: 2022-02-14 11:25
 **/
@Component
public class SecurityInterceptor extends HandlerInterceptorAdapter {

	private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(SecurityInterceptor.class);

	@Resource
	private SecurityReportedDataManager securityFeatureManager;

	/**
	 * 获取请求Body
	 *
	 * @param request
	 * @return
	 */
	public static String getBodyString(HttpServletRequest request) {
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
			LOGGER.error("getBodyString error: ", e);
		} finally {
			IOUtils.closeQuietly(inputStream);
			IOUtils.closeQuietly(reader);
		}
		return sb.toString();
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
			throws Exception {
		response.setContentType("application/json");
		OutputStream out = response.getOutputStream();
		String uri = request.getRequestURI();
		String sourceChannel = RequestWrap.getCommonReq().getSourceChannel();
		LOGGER.info("preHandle uri:{}, sourceChannel:{}", uri, sourceChannel);
		SecuritySceneCodeEnum sceneCodeEnum = SecuritySceneCodeEnum.findByUri(uri, sourceChannel);
		if(Objects.isNull(sceneCodeEnum)) {
			return true;
		}

		Map<String, Object> rstMap = new HashMap<>();
		String jsonStr = getBodyString(request);
		if (StringUtils.isNotEmpty(jsonStr)) {
			String type = sceneCodeEnum.getSceneCode();

			JSONObject jsonObj = JSONObject.parseObject(jsonStr);
			String operationId = jsonObj.getString("operationId");
			String phoneNum = jsonObj.getString("phoneNumber");

			request.setAttribute("operationType", type);
			request.setAttribute("operationId", operationId);
			request.setAttribute("phoneNumber", phoneNum);

			/**
			 * 安全校验
			 */
			String appVersion = RequestWrap.getCommonReq().getAppVersion();
			String deviceType = RequestWrap.getCommonReq().getDeviceType();
			LOGGER.info("deviceType:{} appVersion:{} operationId:{} sceneCodeEnum:{}, sourceChannel:{} ", deviceType, appVersion, operationId, JSON.toJSONString(sceneCodeEnum), sourceChannel);

			if (StringUtils.isNotBlank(type)) {
				RecordSaveReq record = new RecordSaveReq();
				record.setType(SecurityVerifyRecordTypeEnum.SECURITY_VERIFY_RECORD.getType());
				record.setOperationId(operationId);
				record.setPhoneNumber(phoneNum);
				ApiResponse<StrategyRecordResp> securityRst = securityFeatureManager.securityVerifyRecord(phoneNum, operationId, type, RequestWrap.getCommonReq());
				if (!securityRst.isSuccess() || Objects.isNull(securityRst.getData())) {
					LOGGER.error("call securityVerify api error！");
					rstMap.put("errCode", ErrorCode.SECURITY_VERIFY_ERROR);
					if ("in".equals(RequestWrap.getCommonReq().getLanguageId())) {
						rstMap.put("errMsg", "Verifikasi gagal, Silakan coba lagi, ya!");
					} else {
						rstMap.put("errMsg", "Verification failed,Please try again!");
					}
					rstMap.put("success", false);
					out.write(JSON.toJSONString(rstMap).getBytes());
					LOGGER.info("smsEnum VERIFICATION_TYPE_ERROR2 is {}");
					record.setErrorCode(ErrorCode.SECURITY_VERIFY_ERROR);
					return false;
				}
				if (!"100".equals(securityRst.getData().getOperationStatus())) {
					LOGGER.error("securityVerify  not pass！");
					rstMap.put("errCode", ErrorCode.SECURITY_VERIFY_ERROR);
					if ("in".equals(RequestWrap.getCommonReq().getLanguageId())) {
						rstMap.put("errMsg", "Verifikasi gagal, Silakan coba lagi, ya!");
					} else {
						rstMap.put("errMsg", "Verification failed,Please try again!");
					}
					rstMap.put("success", false);
					out.write(JSON.toJSONString(rstMap).getBytes());
					record.setErrorCode(ErrorCode.SECURITY_VERIFY_ERROR);
					return false;
				}
			}

		}
		return true;
	}

	@Override
	public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler,
			ModelAndView modelAndView) throws Exception {
	}

	@Override
	public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex)
			throws Exception {
		String deviceMode = request.getHeader(FieldConstants.DEVICE_MODE);
		String appVersion = request.getHeader(FieldConstants.APP_VERSION);
		LOGGER.info("设备{} 版本{} response{}", deviceMode, appVersion);
	}

	@Override
	public void afterConcurrentHandlingStarted(HttpServletRequest request, HttpServletResponse response, Object handler)
			throws Exception {
	}
}
