package com.bnc.livechat.server.manager.proxy;

import com.akulaku.platform.components.base.util.domain.ALResponse;
import com.bnc.risk.event.api.dto.req.BlockCodeReq;
import com.bnc.risk.event.api.dto.resp.BlockCodeResp;

public interface RiskBlockCodeManagerProxy {

    ALResponse<BlockCodeResp> queryRiskBlockCode(BlockCodeReq var1);
}
