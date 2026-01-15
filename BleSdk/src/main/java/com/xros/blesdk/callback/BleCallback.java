package com.xros.blesdk.callback;

import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.le.ScanResult;

import java.util.UUID;

public interface BleCallback {
    void onScanResult(ScanResult result, String manufacturerName);
    void onScanFailed(int errorCode);
    void onConnected(BluetoothDevice device);
    void onDisconnected(BluetoothDevice device);
    void onServicesDiscovered(BluetoothGatt bluetoothGatt, int status);
    void onMtuChanged(int mtu);
    void onConnectionFailed(BluetoothDevice device, int error);
    void onCharacteristicChanged(UUID serviceUuid, UUID charUuid, byte[] data);
    void onCharacteristicWrite(UUID serviceUuid, UUID charUuid, boolean success);
    void onCharacteristicRead(UUID serviceUuid, UUID charUuid, byte[] data, boolean success);
}
