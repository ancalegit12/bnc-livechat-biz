package com.bnc.livechat.server.manager;

/**
 * @description: KMS服务
 * @author: zouxy@akulaku.com
 * @date: 2022/2/15
 */
public interface KmsManager {

    /**
     * @param: encryptedText 加密文本
     * @description: 解密
     * @author: zouxy@akulaku.com
     * @date: 2022/2/15
     */
    String decrypt(String encryptedText) throws Exception;
}
