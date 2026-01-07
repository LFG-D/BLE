package com.xros.blesdk.packet;

import static com.xros.blesdk.packet.PacketConfig.ACK_SIZE;
import static com.xros.blesdk.packet.PacketConfig.INNER_HEADER_SIZE;
import static com.xros.blesdk.packet.PacketConfig.OUTER_CRC_SIZE;
import static com.xros.blesdk.packet.PacketConfig.OUTER_HEADER_SIZE;
import static com.xros.blesdk.packet.PacketConfig.getNeedSplit;

import android.util.Log;

import java.util.*;
import java.util.zip.CRC32;

public class PacketReceiver {
    private static final String TAG = "BleSdk-PacketReceiver";

    // 重组相关状态
    private int currentMid = -1;
    private int currentSid = -1;
    private int expectedTotalPackets = -1;
    private int totalDataLength = -1;
    private Map<Integer, byte[]> receivedPackets = new HashMap<>();
    // 增加ACK相关状态
    private byte lastAck = -1;

    /**
     * 处理接收到的数据包
     */
    public byte[] processPacket(byte[] packet) {
        if (packet == null || packet.length < OUTER_HEADER_SIZE + ACK_SIZE + OUTER_CRC_SIZE) {
            Log.d(TAG, "processPacket: 数据包太短");
            return null;
        }

        try {
            // 1. 验证CRC32
            if (!validateOuterCRC(packet)) {
                Log.d(TAG, "processPacket: CRC32验证失败");
                return null;
            }

            // 2. 解析外层帧
            OuterFrame outerFrame = parseOuterFrame(packet);
            lastAck = outerFrame.ack;

            // 3. 检查MID/SID是否一致
            if (!checkMidSidConsistency(outerFrame.mid, outerFrame.sid)) {
                return null;
            }

            // 4. 判断是否需要分包
            boolean needSplit = PacketConfig.getNeedSplit();
            Log.d(TAG, "processPacket, needSplit: " + needSplit);

            if (needSplit) {
                return processSplitPacket(outerFrame);
            } else {
                // 不分包，直接返回数据
                resetState();
                return outerFrame.content;
            }

        } catch (Exception e) {
            Log.d(TAG, "processPacket: 处理数据包时出错" + e.getMessage());
            resetState();
            return null;
        }
    }

    /**
     * 处理分包数据
     */
    private byte[] processSplitPacket(OuterFrame outerFrame) {
        // 解析内层帧
        InnerFrame innerFrame = parseInnerFrame(outerFrame.content);

        // 检查总数据长度一致性
        if (totalDataLength == -1) {
            totalDataLength = innerFrame.totalDataLength;
        } else if (totalDataLength != innerFrame.totalDataLength) {
            resetState();
            totalDataLength = innerFrame.totalDataLength;
        }

        // 检查总包数一致性
        if (expectedTotalPackets == -1) {
            expectedTotalPackets = innerFrame.totalPackets;
        } else if (expectedTotalPackets != innerFrame.totalPackets) {
            resetState();
            expectedTotalPackets = innerFrame.totalPackets;
        }

        // 存储数据包
        receivedPackets.put(innerFrame.packetId, innerFrame.data);
        Log.d(TAG, "processSplitPacket: " + String.format("收到包 %d/%d, 数据长度: %d字节",
                innerFrame.packetId, expectedTotalPackets, innerFrame.data.length));

        // 检查是否接收完成
        if (receivedPackets.size() == expectedTotalPackets) {
            byte[] reassembledData = reassembleData();
            Log.d(TAG, "processSplitPacket: 接收完成");
            resetState();
            return reassembledData;
        }

        return null;
    }

    /**
     * 验证外层CRC32
     */
    private boolean validateOuterCRC(byte[] packet) {
        // CRC32校验范围：从MID到CONTENT结束
        int dataLength = packet.length - OUTER_CRC_SIZE;
        long calculatedCRC = calculateCRC32(packet, 0, dataLength);

        // 提取接收到的CRC32
        long receivedCRC = 0;
        for (int i = 0; i < 4; i++) {
            receivedCRC = (receivedCRC << 8) | (packet[dataLength + i] & 0xFF);
        }

        return calculatedCRC == receivedCRC;
    }

    /**
     * 获取最后接收到的ACK值
     */
    public byte getLastAck() {
        return lastAck;
    }

    /**
     * 解析外层帧
     */
    private OuterFrame parseOuterFrame(byte[] packet) {
        int pos = 0;

        // MID
        int mid = ((packet[pos++] & 0xFF) << 8) | (packet[pos++] & 0xFF);

        // SID
        int sid = ((packet[pos++] & 0xFF) << 8) | (packet[pos++] & 0xFF);

        // LEN
        int contentLength = ((packet[pos++] & 0xFF) << 8) | (packet[pos++] & 0xFF);

        // ACK
        byte ack = packet[pos++];

        // 验证长度
        if (contentLength > packet.length - pos - OUTER_CRC_SIZE) {
            throw new IllegalArgumentException("CONTENT长度超过实际数据");
        }

        // CONTENT
        byte[] content = new byte[contentLength];
        System.arraycopy(packet, pos, content, 0, contentLength);

        return new OuterFrame(mid, sid, contentLength, ack, content);
    }

    /**
     * 解析内层帧
     */
    private InnerFrame parseInnerFrame(byte[] content) {
        if (content.length < INNER_HEADER_SIZE) {
            throw new IllegalArgumentException("内层帧长度不足");
        }

        int pos = 0;

        // p_num
        int totalPackets = ((content[pos++] & 0xFF) << 8) | (content[pos++] & 0xFF);

        // p_id
        int packetId = ((content[pos++] & 0xFF) << 8) | (content[pos++] & 0xFF);

        // d_len（所有包的data总长度）
        int totalDataLength = ((content[pos++] & 0xFF) << 8) | (content[pos++] & 0xFF);

        // data
        int dataLength = content.length - INNER_HEADER_SIZE;
        byte[] data = new byte[dataLength];
        System.arraycopy(content, pos, data, 0, dataLength);

        return new InnerFrame(totalPackets, packetId, totalDataLength, data);
    }

    /**
     * 重组数据
     */
    private byte[] reassembleData() {
        if (receivedPackets.size() != expectedTotalPackets) {
            throw new IllegalStateException("包数不完整");
        }

        byte[] result = new byte[totalDataLength];
        int pos = 0;

        for (int i = 1; i <= expectedTotalPackets; i++) {
            byte[] packetData = receivedPackets.get(i);
            if (packetData == null) {
                throw new IllegalStateException("缺少包: " + i);
            }

            if (pos + packetData.length > totalDataLength) {
                throw new IllegalStateException("数据重组长度超出预期");
            }

            System.arraycopy(packetData, 0, result, pos, packetData.length);
            pos += packetData.length;
        }

        if (pos != totalDataLength) {
            throw new IllegalStateException("重组后数据长度不匹配");
        }

        return result;
    }

    /**
     * 检查MID/SID一致性
     */
    private boolean checkMidSidConsistency(int mid, int sid) {
        if (currentMid == -1) {
            currentMid = mid;
            currentSid = sid;
            return true;
        }

        if (currentMid != mid || currentSid != sid) {
            System.out.println("检测到新数据流，重置状态");
            resetState();
            currentMid = mid;
            currentSid = sid;
        }

        return true;
    }

    /**
     * 重置状态
     */
    private void resetState() {
        receivedPackets.clear();
        expectedTotalPackets = -1;
        totalDataLength = -1;
        lastAck = -1;
    }

    /**
     * 获取接收进度
     */
    public int getReceivedCount() {
        return receivedPackets.size();
    }

    public int getExpectedCount() {
        return expectedTotalPackets;
    }

    // 数据类
    private static class OuterFrame {
        int mid;
        int sid;
        int contentLength;
        byte ack;
        byte[] content;

        OuterFrame(int mid, int sid, int contentLength, byte ack, byte[] content) {
            this.mid = mid;
            this.sid = sid;
            this.contentLength = contentLength;
            this.ack = ack;
            this.content = content;
        }
    }

    private static class InnerFrame {
        int totalPackets;
        int packetId;
        int totalDataLength;
        byte[] data;

        InnerFrame(int totalPackets, int packetId, int totalDataLength, byte[] data) {
            this.totalPackets = totalPackets;
            this.packetId = packetId;
            this.totalDataLength = totalDataLength;
            this.data = data;
        }
    }

    private static long calculateCRC32(byte[] data, int offset, int length) {
        CRC32 crc32 = new CRC32();
        crc32.update(data, offset, length);
        return crc32.getValue();
    }
}