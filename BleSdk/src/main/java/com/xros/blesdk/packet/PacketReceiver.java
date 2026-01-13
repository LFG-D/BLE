package com.xros.blesdk.packet;

import android.util.Log;

import java.util.zip.CRC32;

public class PacketReceiver {
    private static final String TAG = "BleSdk-PacketReceiver";

    // 协议常量
    private static final short HEADER_DOWNLINK = (short) 0xEEFD;  // 下行
    private static final short HEADER_UPLINK = (short) 0xEEFE;    // 上行

    // 最近接收到的ACK值
    private byte lastAck = -1;

    private int msgId = -1;

    /**
     * 处理接收到的数据包
     * @param packet 原始数据包
     * @return 解析出的有效载荷数据，如果解析失败返回null
     */
    public byte[] processPacket(byte[] packet) {
        if (packet == null || packet.length < 13) { // 最小长度：Header2+CRC4+MsgID2+Reserved2+ACK1+PayloadLen2=13
            Log.d(TAG, "processPacket: 数据包太短");
            return null;
        }

        try {
            // 1. 验证Header
            short header = (short) (((packet[0] & 0xFF) << 8) | (packet[1] & 0xFF));
            if (header != HEADER_DOWNLINK && header != HEADER_UPLINK) {
                Log.d(TAG, "processPacket: Header验证失败: 0x" + Integer.toHexString(header));
                return null;
            }

            // 2. 验证CRC16
            if (!validateCRC32(packet)) {
                Log.d(TAG, "processPacket: CRC16验证失败");
                return null;
            }

            // 3. 解析数据包
            return parsePacket(packet);

        } catch (Exception e) {
            Log.d(TAG, "processPacket: 处理数据包时出错: " + e.getMessage());
            return null;
        }
    }

    /**
     * 验证CRC32
     */
    private boolean validateCRC32(byte[] packet) {
        // CRC32校验范围：从MsgID开始到Payload结束
        // packet结构: Header(2) + CRC(4) + MsgID(2) + Reserved(2) + ACK(1) + PayloadLen(2) + Payload
        int crcStartPos = 6; // MsgID开始位置（跳过Header2+CRC4）
        int crcLength = packet.length - crcStartPos; // 从MsgID到数据包末尾的长度

        // 计算CRC32（从MsgID到Payload结束）
        long calculatedCRC = calculateCRC32(packet, crcStartPos, crcLength);

        // 提取接收到的CRC32（第2-5字节，4字节）
        long receivedCRC = ((packet[2] & 0xFFL) << 24) |
                ((packet[3] & 0xFFL) << 16) |
                ((packet[4] & 0xFFL) << 8) |
                (packet[5] & 0xFFL);

        return calculatedCRC == receivedCRC;
    }

    /**
     * 解析数据包
     */
    private byte[] parsePacket(byte[] packet) {
        int pos = 0;

        // 跳过Header(2字节)
        pos += 2;

        // 跳过CRC(4字节，已验证)
        pos += 4;

        // MsgID (2字节)
        msgId = ((packet[pos++] & 0xFF) << 8) | (packet[pos++] & 0xFF);

        Log.d(TAG, "parsePacket: MsgId: " + msgId);

        // Reserved (2字节)
        int reserved = ((packet[pos++] & 0xFF) << 8) | (packet[pos++] & 0xFF);

        // ACK (1字节)
        lastAck = packet[pos++];

        // Payload Length (2字节)
        int payloadLength = ((packet[pos++] & 0xFF) << 8) | (packet[pos++] & 0xFF);

        // 验证长度
        if (payloadLength > packet.length - pos) {
            throw new IllegalArgumentException("Payload长度超过实际数据");
        }

        // Payload
        byte[] payload = new byte[payloadLength];
        System.arraycopy(packet, pos, payload, 0, payloadLength);

        Log.d(TAG, String.format("解析成功: MsgID=0x%04X, Reserved=0x%04X, ACK=0x%02X, Payload长度=%d",
                msgId, reserved, lastAck & 0xFF, payloadLength));

        return payload;
    }

    /**
     * 计算CRC32
     */
    private long calculateCRC32(byte[] data, int offset, int length) {
        CRC32 crc32 = new CRC32();
        crc32.update(data, offset, length);
        return crc32.getValue();
    }


    /**
     * 获取最后接收到的ACK值
     */
    public byte getLastAck() {
        return lastAck;
    }

    /**
     * 获取msgId
     */
    public int getMsgId() {
        return msgId;
    }
}