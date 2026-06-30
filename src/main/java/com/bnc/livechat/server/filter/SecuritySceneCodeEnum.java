package com.bnc.livechat.server.filter;

import com.byb.api.constant.RegSourceChannelCode;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * @program: livechat-biz
 * @description:
 * @author: Huang Ying
 * @create: 2022-02-14 10:29
 **/
public enum SecuritySceneCodeEnum {
	DELIVERY_RED_PACKET("1025", "/livechat/private/red/packet/delivery", RegSourceChannelCode.CH_APP),
	DELIVERY_RED_PACKET_V2("1025", "/livechat/private/red/packet/delivery/v2", RegSourceChannelCode.CH_APP),
	DELIVERY_BONUS_RED_PACKET("1025", "/livechat/private/red/packet/bonus/delivery", RegSourceChannelCode.CH_APP),
	DELIVERY_SINGLE_RED_PACKET("1025", "/livechat/private/red/packet/single/delivery", RegSourceChannelCode.CH_APP),
	SPLIT_BILL_PAY("1054", "/livechat/private/split/bill/pay", RegSourceChannelCode.CH_APP);

	private String sceneCode;
	private String uri;
	private Byte sourceChannel;
	private static final Logger log = LoggerFactory.getLogger(SecuritySceneCodeEnum.class);

	private SecuritySceneCodeEnum(String sceneCode, String uri, Byte sourceChannel) {
		this.sceneCode = sceneCode;
		this.uri = uri;
		this.sourceChannel = sourceChannel;
	}

	public String getSceneCode() {
		return this.sceneCode;
	}

	public String getUri() {
		return this.uri;
	}

	public Byte getSourceChannel() {
		return this.sourceChannel;
	}

	public static SecuritySceneCodeEnum findBySceneCode(String sceneCode) {
		if (Objects.isNull(sceneCode)) {
			return null;
		} else {
			SecuritySceneCodeEnum[] var1 = values();
			int var2 = var1.length;

			for(int var3 = 0; var3 < var2; ++var3) {
				SecuritySceneCodeEnum scene = var1[var3];
				if (sceneCode.equals(scene.getSceneCode())) {
					return scene;
				}
			}

			return null;
		}
	}

	public static SecuritySceneCodeEnum findByUri(String uri, String sourceChannel) {
		if (StringUtils.isEmpty(sourceChannel)) {
			sourceChannel = RegSourceChannelCode.CH_APP.toString();
		}

		if (StringUtils.isEmpty(uri)) {
			return null;
		} else {
			SecuritySceneCodeEnum[] var2 = values();
			int var3 = var2.length;

			for(int var4 = 0; var4 < var3; ++var4) {
				SecuritySceneCodeEnum scene = var2[var4];
				if (uri.equals(scene.getUri()) && sourceChannel.equals(scene.getSourceChannel().toString())) {
					return scene;
				}
			}

			return null;
		}
	}
}
