package com.xros.blesdk.packet;

public class PacketConfig {

    // ACK相关配置
    public static final int ACK_SIZE = 1;
    public static final byte ACK_REQUEST = 0;      // 请求消息
    public static final byte ACK_RESPONSE = 1;     // 响应消息
    public static final byte ACK_ERROR = (byte) 255; // 异常ACK
    public static final int ACK_TIMEOUT_MS = 200;   // ACK超时时间
    public static final int MAX_RETRY_COUNT = 1;    // 最大重试次数
}
