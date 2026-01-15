package com.xros.blesdk.spp;

import android.bluetooth.BluetoothDevice;

import java.util.List;

/**
 * 经典蓝牙扫描回调接口
 */
public interface SppScanCallback {
    /**
     * 扫描开始
     */
    void onScanStarted();

    /**
     * 扫描到设备
     * @param device 蓝牙设备
     * @param rssi 信号强度
     * @param deviceName 设备名称
     */
    void onDeviceFound(BluetoothDevice device, int rssi, String deviceName);

    /**
     * 扫描结束
     * @param devices 发现的所有设备列表
     */
    void onScanFinished(List<BluetoothDevice> devices);

    /**
     * 扫描失败
     * @param errorCode 错误码
     * @param errorMessage 错误信息
     */
    void onScanFailed(int errorCode, String errorMessage);
}