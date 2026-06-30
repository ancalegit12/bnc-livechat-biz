package com.bnc.livechat.server.manager.proxy;

import com.akulaku.platform.components.base.util.domain.ALResponse;
import com.bnc.transaction.api.dto.comm.CommonOrderTransferReq;
import com.bnc.transaction.api.dto.comm.CommonOrderTransferResp;

public interface TransferManagerProxy {

    ALResponse<CommonOrderTransferResp> orderTransferSubmit(CommonOrderTransferReq transferReq);
}
