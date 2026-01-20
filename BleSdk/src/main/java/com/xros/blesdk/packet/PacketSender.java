package com.xros.blesdk.packet;

import static com.xros.blesdk.packet.PacketConfig.CRC16_TABLE;

import java.util.zip.CRC32;

public class PacketSender {
    private static final String TAG = "BleSdk-PacketSender";

    // 协议常量
    private static final short HEADER_DOWNLINK = (short) 0xEEFD;  // 下行（手机->眼镜）
    private static final short HEADER_UPLINK = (short) 0xEEFE;    // 上行（眼镜->手机）

    private static long timestamp;

    /**
     * 打包数据（下行）
     * @param data 有效载荷数据
     * @param msgId 消息ID
     * @param reserved 保留字段
     * @param ack 确认标识
     * @return 打包后的数据帧
     */
    public static byte[] packDataDownlink(byte[] data, int msgId, int reserved, byte ack) {
        timestamp = System.nanoTime(); // 使用本地纳秒时间
        return packData(data, msgId, timestamp, reserved, ack, HEADER_DOWNLINK);
    }

    /**
     * 打包数据（上行）
     * @param data 有效载荷数据
     * @param msgId 消息ID
     * @param reserved 保留字段
     * @param ack 确认标识
     * @return 打包后的数据帧
     */
    public static byte[] packDataUplink(byte[] data, int msgId, int reserved, byte ack) {
        timestamp = System.nanoTime(); // 使用本地纳秒时间
        return packData(data, msgId, timestamp, reserved, ack, HEADER_UPLINK);
    }

    /**
     * 通用打包数据
     */
    public static byte[] packData(byte[] data, int msgId, long timestamp, int reserved, byte ack, short header) {
        if (data == null) {
            data = new byte[0];
        }

        int maxPayloadSize = 493; // 协议规定最大493字节

        // 验证数据长度
        if (data.length > maxPayloadSize) {
            throw new IllegalArgumentException("Payload长度超过最大限制(493字节)");
        }

        // 计算帧总长度
        int frameSize = 19 + data.length; // Header2+CRC2+Timestamp8+MsgID2+Reserved2+ACK1+PayloadLen2+Payload
        byte[] frame = new byte[frameSize];
        int pos = 0;

        // Header (2字节)
        frame[pos++] = (byte) ((header >> 8) & 0xFF);
        frame[pos++] = (byte) (header & 0xFF);

        // CRC 位置（先占位，后面计算）
        int crcPos = pos;
        pos += 2;

        // Timestamp (8字节) - 大端字节序
        for (int i = 7; i >= 0; i--) {
            frame[pos++] = (byte) ((timestamp >> (i * 8)) & 0xFF);
        }

        // MsgID (2字节) - 大端字节序
        frame[pos++] = (byte) ((msgId >> 8) & 0xFF);
        frame[pos++] = (byte) (msgId & 0xFF);

        // Reserved (2字节)
        frame[pos++] = (byte) ((reserved >> 8) & 0xFF);
        frame[pos++] = (byte) (reserved & 0xFF);

        // ACK (1字节)
        frame[pos++] = ack;

        // Payload Length (2字节)
        frame[pos++] = (byte) ((data.length >> 8) & 0xFF);
        frame[pos++] = (byte) (data.length & 0xFF);

        // Payload
        if (data.length > 0) {
            System.arraycopy(data, 0, frame, pos, data.length);
        }

        // 计算CRC16（从Timestamp开始到Payload结束）
        int crcStartPos = 4; // Header2+CRC2=4，Timestamp开始位置
        int crcLength = frameSize - crcStartPos;
        int calculatedCRC = calculateCRC16(frame, crcStartPos, crcLength);

        // 写入CRC16
        frame[crcPos++] = (byte) ((calculatedCRC >> 8) & 0xFF);
        frame[crcPos] = (byte) (calculatedCRC & 0xFF);

        return frame;
    }

    /**
     * 计算CRC32
     */
    private static long calculateCRC32(byte[] data, int offset, int length) {
        CRC32 crc32 = new CRC32();
        crc32.update(data, offset, length);
        return crc32.getValue();
    }

    /**
     * 计算CRC16
     */
    private static int calculateCRC16(byte[] data, int offset, int length) {
        int crc = 0x0000;

        for (int i = 0; i < length; i++) {
            int index = ((crc >> 8) & 0xFF) ^ (data[offset + i] & 0xFF);
            crc = ((crc << 8) & 0xFFFF) ^ CRC16_TABLE[index];
        }

        return crc & 0xFFFF;
    }
}