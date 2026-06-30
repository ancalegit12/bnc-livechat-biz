package com.bnc.livechat.server.constant;

public interface LuaScripts {
    String RED_PACKET_ENQUEUE_SCRIPT = "local element = ARGV[1] local size = redis.call('SCARD',KEYS[1]) local capacity = tonumber(redis.call('GET',KEYS[2])) or 20 if (size >= capacity) then return 0 end if (redis.call('SADD',KEYS[1],element) == 0) then return -1 else if (redis.call('TTL',KEYS[1]) == -1) then redis.call('EXPIRE',KEYS[1],90000) end return (size + 1) end";
}
