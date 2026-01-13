package com.xros.blesdk.callback;

import java.util.UUID;

public interface MessageCallback {
    void onMessageReceived(UUID serviceUuid, UUID charUuid, int msgId, byte[] completeData);
    void onMessageSendProgress(UUID charUuid, int progress, int total);
    void onMessageSendComplete(UUID charUuid, boolean success);
}
