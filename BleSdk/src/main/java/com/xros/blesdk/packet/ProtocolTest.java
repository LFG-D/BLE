package com.xros.blesdk.packet;

import java.util.List;

public class ProtocolTest {
    public static void main() {
        // 1. MTU分析
        PacketSender.analyzeMtu(512);

        // 2. 测试不分包情况
        testWithoutSplit();

        // 3. 测试分包情况
        testWithSplit();
    }

    private static void testWithoutSplit() {
        System.out.println("\n=== 测试不分包传输 ===");

        String message = "Hello, this is a test message for non-split transmission.";
        byte[] data = message.getBytes(java.nio.charset.StandardCharsets.UTF_8);

        // 自行传入mid、sid、是否分包
        int mid = 0x01;
        int sid = 0x01; // 不分包
        int mtu = 512;
        byte ack = PacketConfig.ACK_REQUEST;
        PacketConfig.setNeedSplit(false);

        List<byte[]> packets = PacketSender.packData(data, mid, sid, mtu, ack);
        System.out.println("生成包数: " + packets.size());

        PacketReceiver receiver = new PacketReceiver();
        for (byte[] packet : packets) {
            byte[] result = receiver.processPacket(packet);
            if (result != null) {
                String received = new String(result, java.nio.charset.StandardCharsets.UTF_8);
                System.out.println("接收成功: " + received);
                System.out.println("验证: " + message.equals(received));
            }
        }
    }

    private static void testWithSplit() {
        System.out.println("\n=== 测试分包传输 ===");

        // 生成较大的测试数据
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 1000; i++) {
            sb.append("Message ").append(i).append(": This is a test for split transmission.\n");
        }
        String message = sb.toString();
        byte[] data = message.getBytes(java.nio.charset.StandardCharsets.UTF_8);

        // 分包
        int mid = 0x02;
        int sid = 0x01;  // 分包
        int mtu = 512;
        byte ack = PacketConfig.ACK_REQUEST;
        PacketConfig.setNeedSplit(true);

        try {
            List<byte[]> packets = PacketSender.packData(data, mid, sid, mtu, ack);
            System.out.println("总数据长度: " + data.length + " 字节");
            System.out.println("分包数量: " + packets.size());

            PacketReceiver receiver = new PacketReceiver();
            byte[] result = null;

            // 模拟顺序接收
            for (int i = 0; i < packets.size(); i++) {
                result = receiver.processPacket(packets.get(i));
                System.out.println(String.format("包 %d/%d 处理完成",
                        i + 1, packets.size()));

                if (result != null) {
                    break;
                }
            }

            if (result != null) {
                String received = new String(result, java.nio.charset.StandardCharsets.UTF_8);
                System.out.println("接收完成，数据长度: " + result.length + " 字节" + " received: " + received);
                System.out.println("验证: " + message.equals(received));
            }

        } catch (Exception e) {
            System.err.println("错误: " + e.getMessage());
        }
    }
}
