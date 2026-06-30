package com.bnc.livechat.server.manager;

import com.bnc.neith.basic.request.dto.CommonReq;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.byb.api.dto.security.StrategyRecordResp;

/**
 * @program: livechat-biz
 * @description:
 * @author: Huang Ying
 * @create: 2022-01-24 15:19
 **/
public interface SecurityReportedDataManager {

	/**
	 * 安全上报数据
	 * @param channelSource
	 * @param uid
	 * @param ip
	 * @param deviceId
	 * @param deviceUuid
	 * @param operationType
	 * @param id
	 * @param operationId
	 * @param phoneNumber
	 * @param status
	 */
	void securityReportedData(String channelSource,Long uid, String ip, String deviceId, String deviceUuid, String operationType, Long id, String operationId, String phoneNumber, Byte status);


	/**
	 * 安全校验查询结果
	 * @param operationId
	 * @param type
	 * @param commonReq
	 * @return
	 */
	ApiResponse<StrategyRecordResp> securityVerifyRecord(String phoneNum, String operationId, String type, CommonReq commonReq);

}
