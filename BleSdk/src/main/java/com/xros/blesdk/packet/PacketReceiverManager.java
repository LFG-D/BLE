package com.xros.blesdk.packet;

import android.util.Log;

import java.util.HashMap;
import java.util.Map;

public class PacketReceiverManager {
    // 使用消息ID+会话ID作为键
    private Map<String, PacketReceiver> receiverMap = new HashMap<>();
    private static final String TAG = "BleSdk-PacketReceiverManager";

    public byte[] processPacket(byte[] packet) {
        if (packet == null || packet.length < 4) {
            return null;
        }

        // 提取消息ID和会话ID
        int mid = ((packet[0] & 0xFF) << 8) | (packet[1] & 0xFF);
        int sid = ((packet[2] & 0xFF) << 8) | (packet[3] & 0xFF);
        String key = mid + "_" + sid;

        Log.d(TAG, "提取包信息: MID=" + String.format("0x%04X", mid) +
                ", SID=" + String.format("0x%04X", sid) + ", key=" + key);

        // 获取接收器
        PacketReceiver receiver = receiverMap.get(key);
        if (receiver == null) {
            receiver = new PacketReceiver();
//            receiver.setNeedSplit(true);
            PacketConfig.setNeedSplit(true);
            receiverMap.put(key, receiver);
            Log.d(TAG, "创建新接收器: " + key);
        }

        // 处理包
        byte[] result = receiver.processPacket(packet);

        // 如果完成，清理
        if (result != null) {
            receiverMap.remove(key);
            Log.d(TAG, "消息接收完成，移除接收器: " + key);
        }

        return result;
    }
}
