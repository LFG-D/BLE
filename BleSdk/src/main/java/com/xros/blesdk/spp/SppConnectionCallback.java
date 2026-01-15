package com.xros.blesdk.spp;

import android.bluetooth.BluetoothDevice;

/**
 * 经典蓝牙连接状态回调接口
 */
public interface SppConnectionCallback {
    /**
     * 正在连接
     */
    void onConnecting();

    /**
     * 连接成功
     */
    void onConnected();

    /**
     * 连接断开
     */
    void onDisconnected();

    /**
     * 连接失败
     * @param errorMessage 错误信息
     */
    void onConnectionFailed(String errorMessage);

    /**
     * 收到数据
     * @param data 接收到的数据
     */
    void onDataReceived(byte[] data);

    /**
     * 数据发送成功
     * @param data 发送的数据
     */
    void onDataSent(byte[] data);

    /**
     * 数据发送失败
     * @param data 发送的数据
     * @param errorMessage 错误信息
     */
    void onDataSendFailed(byte[] data, String errorMessage);
}
