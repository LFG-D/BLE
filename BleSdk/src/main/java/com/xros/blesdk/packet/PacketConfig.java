package com.xros.blesdk.packet;

public class PacketConfig {

    // ACK相关配置
    public static final int ACK_SIZE = 1;
    public static final byte ACK_REQUEST = 0;      // 请求消息
    public static final byte ACK_RESPONSE = 1;     // 响应消息
    public static final byte ACK_ERROR = (byte) 255; // 异常ACK
    public static final int ACK_TIMEOUT_MS = 200;   // ACK超时时间
    public static final int MAX_RETRY_COUNT = 1;    // 最大重试次数

    // 外层协议常量
    public static final int OUTER_HEADER_SIZE = 6;  // MID2 + SID2 + LEN2
    public static final int OUTER_CRC_SIZE = 4;     // CRC32大小
    public static final int OUTER_FIXED_SIZE = OUTER_HEADER_SIZE + ACK_SIZE + OUTER_CRC_SIZE; // 外层固定11字节

    // 内层协议常量（仅分包时使用）
    public static final int INNER_HEADER_SIZE = 6;  // p_num2 + p_id2 + d_len2

    // MCU预留10字节
    public static final int MCU_RESERVED_BYTES = 10;

    // 是否分包
    private static boolean mIsNeedSplit = false;

    /**
     * 设置自定义分包策略
     */
    public static void setNeedSplit(boolean isNeedSplit) {
        mIsNeedSplit = isNeedSplit;
    }

    public static boolean getNeedSplit() {
        return mIsNeedSplit;
    }
}
