package com.xros.blesdk.packet;

import static com.xros.blesdk.packet.PacketConfig.ACK_SIZE;
import static com.xros.blesdk.packet.PacketConfig.INNER_HEADER_SIZE;
import static com.xros.blesdk.packet.PacketConfig.MCU_RESERVED_BYTES;
import static com.xros.blesdk.packet.PacketConfig.OUTER_CRC_SIZE;
import static com.xros.blesdk.packet.PacketConfig.OUTER_FIXED_SIZE;
import static com.xros.blesdk.packet.PacketConfig.OUTER_HEADER_SIZE;
import static com.xros.blesdk.packet.PacketConfig.getNeedSplit;

import java.util.*;
import java.util.zip.CRC32;

public class PacketSender {
    private static final String TAG = "BleSdk-PacketSender";

    // MID
    private static int MID = 0x06;  // 蓝牙模块默认ID
    private static int SID = 0x01;  // 蓝牙模块默认ID

    /**
     * 打包数据
     * @param data 原始数据
     * @param sid 从ID
     * @param mtu 最大传输单元
     * @return 打包后的数据帧列表
     */
    public static List<byte[]> packData(byte[] data, int mid, int sid, int mtu, byte ack) {
        if (data == null || data.length == 0) {
            return new ArrayList<>();
        }

        MID = mid;
        SID = sid;

        // 检查MTU是否足够
        if (mtu < OUTER_FIXED_SIZE + 1 + MCU_RESERVED_BYTES) {
            throw new IllegalArgumentException(
                    String.format("MTU太小! 需要至少%d字节, 当前MTU=%d",
                            OUTER_FIXED_SIZE + 1 + MCU_RESERVED_BYTES, mtu));
        }

        // 判断是否需要分包
        boolean needSplit = getNeedSplit();

        if (needSplit) {
            return packDataWithSplit(data, sid, mtu, ack);
        } else {
            return packDataWithoutSplit(data, sid, mtu, ack);
        }
    }

    /**
     * 不分包打包
     */
    private static List<byte[]> packDataWithoutSplit(byte[] data, int sid, int mtu, byte ack) {
        List<byte[]> packets = new ArrayList<>();

        // 计算每包最大数据长度
        int maxDataPerPacket = mtu - OUTER_FIXED_SIZE - MCU_RESERVED_BYTES;

        // 检查数据是否超过单包限制
        if (data.length > maxDataPerPacket) {
            throw new IllegalArgumentException(
                    String.format("数据过大(%d字节)超过不分包限制(%d字节), 请使用分包传输",
                            data.length, maxDataPerPacket));
        }

        // 构建外层帧（没有内层头部）
        byte[] outerFrame = buildOuterFrame(sid, ack, data);
        packets.add(outerFrame);

        return packets;
    }

    /**
     * 分包打包
     */
    private static List<byte[]> packDataWithSplit(byte[] data, int sid, int mtu, byte ack) {
        List<byte[]> packets = new ArrayList<>();

        // 计算每包最大数据长度
        int maxDataPerPacket = mtu - OUTER_FIXED_SIZE - INNER_HEADER_SIZE - MCU_RESERVED_BYTES;

        if (maxDataPerPacket <= 0) {
            throw new IllegalArgumentException(
                    String.format("MTU太小无法分包! MTU=%d, 需要至少%d字节",
                            mtu, OUTER_FIXED_SIZE + INNER_HEADER_SIZE + MCU_RESERVED_BYTES + 1));
        }

        // 计算总包数
        int totalPackets = (data.length + maxDataPerPacket - 1) / maxDataPerPacket;

        // 检查包数是否超过65535（2字节限制）
        if (totalPackets > 65535) {
            throw new IllegalArgumentException(
                    String.format("分包数(%d)超过最大限制65535", totalPackets));
        }

        // 分包处理
        for (int i = 0; i < totalPackets; i++) {
            int startIndex = i * maxDataPerPacket;
            int remainingBytes = data.length - startIndex;
            int currentDataLen = Math.min(maxDataPerPacket, remainingBytes);

            // 获取当前包数据
            byte[] packetData = new byte[currentDataLen];
            System.arraycopy(data, startIndex, packetData, 0, currentDataLen);

            // 构建内层帧
            byte[] innerFrame = buildInnerFrame(i + 1, totalPackets, data.length, packetData);

            // 构建外层帧
            byte[] outerFrame = buildOuterFrame(sid, ack, innerFrame);

            // 验证包长度
            if (outerFrame.length > mtu) {
                throw new IllegalStateException(
                        String.format("包%d长度超过MTU! 长度=%d, MTU=%d",
                                i + 1, outerFrame.length, mtu));
            }

            packets.add(outerFrame);
        }

        return packets;
    }

    /**
     * 构建内层帧（分包时使用）
     */
    private static byte[] buildInnerFrame(int packetId, int totalPackets, int totalDataLength, byte[] data) {
        // 内层帧长度 = 头部6字节 + 数据长度
        byte[] innerFrame = new byte[INNER_HEADER_SIZE + data.length];
        int pos = 0;

        // p_num: 总包数
        innerFrame[pos++] = (byte) ((totalPackets >> 8) & 0xFF);
        innerFrame[pos++] = (byte) (totalPackets & 0xFF);

        // p_id: 当前包序号
        innerFrame[pos++] = (byte) ((packetId >> 8) & 0xFF);
        innerFrame[pos++] = (byte) (packetId & 0xFF);

        // d_len: 所有包的data总长度（原始数据总长度）
        innerFrame[pos++] = (byte) ((totalDataLength >> 8) & 0xFF);
        innerFrame[pos++] = (byte) (totalDataLength & 0xFF);

        // data: 数据内容
        System.arraycopy(data, 0, innerFrame, pos, data.length);

        return innerFrame;
    }

    /**
     * 构建外层帧
     */
    private static byte[] buildOuterFrame(int sid, byte ack, byte[] content) {
        // 外层帧长度 = 头部6字节 + ACK1字节 + 内容长度 + CRC32 4字节
        int frameSize = OUTER_HEADER_SIZE + ACK_SIZE + content.length + OUTER_CRC_SIZE;
        byte[] frame = new byte[frameSize];
        int pos = 0;

        // MID: 主ID
        frame[pos++] = (byte) ((MID >> 8) & 0xFF);
        frame[pos++] = (byte) (MID & 0xFF);

        // SID: 从ID
        frame[pos++] = (byte) ((sid >> 8) & 0xFF);
        frame[pos++] = (byte) (sid & 0xFF);

        // LEN: CONTENT长度
        frame[pos++] = (byte) ((content.length >> 8) & 0xFF);
        frame[pos++] = (byte) (content.length & 0xFF);

        // ACK: 确认字节
        frame[pos++] = ack;

        // CONTENT: 内容
        System.arraycopy(content, 0, frame, pos, content.length);
        pos += content.length;

        // 计算CRC32（校验整个外层数据：从MID开始到CONTENT结束）
        long crc = calculateCRC32(frame, 0, OUTER_HEADER_SIZE + ACK_SIZE + content.length);

        // CRC32: 4字节
        frame[pos++] = (byte) ((crc >> 24) & 0xFF);
        frame[pos++] = (byte) ((crc >> 16) & 0xFF);
        frame[pos++] = (byte) ((crc >> 8) & 0xFF);
        frame[pos] = (byte) (crc & 0xFF);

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
     * 分析MTU容量
     */
    public static void analyzeMtu(int mtu) {
        System.out.println("========== MTU 容量分析 ==========");
        System.out.println(String.format("MTU: %d 字节", mtu));
        System.out.println(String.format("MCU预留: %d 字节", MCU_RESERVED_BYTES));
        System.out.println(String.format("外层协议固定: %d 字节", OUTER_FIXED_SIZE));

        // 不分包情况
        int singlePacketMaxData = mtu - OUTER_FIXED_SIZE - MCU_RESERVED_BYTES;
        System.out.println("\n不分包传输:");
        System.out.println(String.format("  最大数据: %d 字节", singlePacketMaxData));
        System.out.println(String.format("  协议开销: %d 字节", OUTER_FIXED_SIZE + MCU_RESERVED_BYTES));

        // 分包情况
        int splitPacketMaxData = mtu - OUTER_FIXED_SIZE - INNER_HEADER_SIZE - MCU_RESERVED_BYTES;
        System.out.println("\n分包传输:");
        System.out.println(String.format("  最大数据/包: %d 字节", splitPacketMaxData));
        System.out.println(String.format("  协议开销/包: %d 字节", OUTER_FIXED_SIZE + INNER_HEADER_SIZE + MCU_RESERVED_BYTES));

        // 传输效率分析
        if (singlePacketMaxData > 0) {
            double singleEfficiency = singlePacketMaxData * 100.0 / mtu;
            System.out.println(String.format("  不分包效率: %.1f%%", singleEfficiency));
        }

        if (splitPacketMaxData > 0) {
            double splitEfficiency = splitPacketMaxData * 100.0 / mtu;
            System.out.println(String.format("  分包效率: %.1f%%", splitEfficiency));
        }

        System.out.println("==================================");
    }
}
