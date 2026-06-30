package com.bnc.livechat.server.manager.impl;

import com.akulaku.platform.components.base.util.domain.ALResponse;
import com.akulaku.platform.components.serviceframework.client.annotations.ALClient;
import com.bnc.livechat.server.config.FeatureConfig;
import com.bnc.livechat.server.manager.SecurityReportedDataManager;
import com.bnc.livechat.server.mq.producer.SecurityReportedDataSender;
import com.bnc.neith.basic.request.dto.CommonReq;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.bnc.usercenter.api.service.UserService;
import com.byb.api.constant.FieldConstants;
import com.byb.api.dto.security.ReportedData;
import com.byb.api.dto.security.SecurityBackCheckReq;
import com.byb.api.dto.security.StrategyRecordResp;
import com.byb.api.eum.SecurityReportedDataEnum;
import com.byb.api.service.security.SecurityService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;
import java.util.UUID;

/**
 * @program: livechat-biz
 * @description:
 * @author: Huang Ying
 * @create: 2022-01-24 15:20
 **/
@Service
public class SecurityReportedDataManagerImpl implements SecurityReportedDataManager {

	private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(RedPacketManagerImpl.class);

	private static final Byte sourceChannel = 3;

	@Resource
	private FeatureConfig featureConfig;

	@Resource
	private SecurityReportedDataSender securityReportedDataSender;

	@ALClient(timeout = FieldConstants.RPC_TIME_OUT)
	private UserService userCenterService;

	@ALClient(timeout = FieldConstants.RPC_TIME_OUT)
	private SecurityService securityService;

	/**
	 * 安全上报数据
	 * @param operationType
	 */
	/**
	 * @param operationType
	 * @param id
	 * @param operationId
	 * @param phoneNumber
	 * @param status
	 */
	@Override
	public void securityReportedData(String channelSource, Long uid, String ip, String deviceId, String deviceUuid, String operationType, Long id, String operationId, String phoneNumber, Byte status) {
		ReportedData reportedData = new ReportedData();
		SecurityReportedDataEnum securityReportedDataEnum = SecurityReportedDataEnum.findBySceneCode(operationType, status);
		if(Objects.isNull(securityReportedDataEnum)){
			log.warn("not hit SecurityReportedDataEnum");
			return;
		}
		try {
			reportedData.setId(id);
			reportedData.setOperation_id(operationId);
			reportedData.setPhone(phoneNumber);
			reportedData.setUid(uid);
			reportedData.setIp(ip);
			reportedData.setCreate_time(System.currentTimeMillis());
			reportedData.setDevice_id(deviceId);
			reportedData.setDevice_uuid(deviceUuid);
			reportedData.setOperation_type(operationType);
			if(Objects.nonNull(id)) {
				reportedData.setDb_name(securityReportedDataEnum.getDbName());
				reportedData.setTable_name(securityReportedDataEnum.getTableName());
				reportedData.setStatus(status);
			}else{
				reportedData.setStatus((byte)2);  // 没有id的认为没有落库，给状态2，下游好区分
			}
			reportedData.setChannel(sourceChannel.toString().equals(channelSource)? Byte.valueOf("2"): Byte.valueOf("1"));
			securityReportedDataSender.sendSecurityReportedDataMessage(reportedData);
		}catch (Exception e){
			log.warn("securityReportedData error!", e);
		}
	}

	@Override
	public ApiResponse<StrategyRecordResp> securityVerifyRecord(String phoneNum, String operationId, String type, CommonReq commonReq) {
		Long uid = commonReq.getUid();
		SecurityBackCheckReq securityBackCheckReq = new SecurityBackCheckReq();
		securityBackCheckReq.setBizId(UUID.randomUUID().toString());
		securityBackCheckReq.setUid(uid);
		securityBackCheckReq.setCommonReq(commonReq);
		securityBackCheckReq.setPhoneNum(phoneNum);
		securityBackCheckReq.setOperationId(operationId);
		securityBackCheckReq.setType(type);
		securityBackCheckReq.setOriginSource("bnc-livechat-biz");
		ALResponse<StrategyRecordResp> alResponse = securityService.securityBackCheck(securityBackCheckReq);
		return ApiResponse.wapRpcResult(alResponse);

	}

	/**
	 * @param param
	 * @return
	 */
	private String paramHandle(String param){
		if(StringUtils.isEmpty(param)){
			return "-1";
		}else {
			return param;
		}
	}
}
