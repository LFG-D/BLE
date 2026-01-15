package com.xros.blesdk.spp;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 经典蓝牙扫描管理器
 */
public class ClassicBluetoothScanner {
    private static final String TAG = "ClassicBluetoothScanner";
    private static ClassicBluetoothScanner instance;

    private Context context;
    private BluetoothAdapter bluetoothAdapter;
    private SppScanCallback scanCallback;
    private boolean isScanning = false;
    private Handler mainHandler;
    private Set<BluetoothDevice> discoveredDevices;
    private BroadcastReceiver btDiscoveryReceiver;
    private long scanTimeout = 10000; // 默认扫描超时10秒
    private Runnable timeoutRunnable;

    // SPP服务的标准UUID
    public static final UUID SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");

    private ClassicBluetoothScanner(Context context) {
        this.context = context.getApplicationContext();
        this.bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.discoveredDevices = new HashSet<>();
    }

    /**
     * 获取单例实例
     */
    public static synchronized ClassicBluetoothScanner getInstance(Context context) {
        if (instance == null) {
            instance = new ClassicBluetoothScanner(context);
        }
        return instance;
    }

    /**
     * 设置扫描超时时间（毫秒）
     */
    public void setScanTimeout(long timeoutMillis) {
        this.scanTimeout = timeoutMillis;
    }

    /**
     * 开始扫描经典蓝牙设备
     */
    @SuppressLint("MissingPermission")
    public void startScan(SppScanCallback callback) {
        if (isScanning) {
            Log.w(TAG, "Already scanning, ignore startScan request");
            return;
        }

        this.scanCallback = callback;

        // 检查蓝牙适配器
        if (bluetoothAdapter == null) {
            notifyScanFailed(-1, "Bluetooth not supported");
            return;
        }

        // 检查蓝牙是否开启
        if (!bluetoothAdapter.isEnabled()) {
            notifyScanFailed(-2, "Bluetooth not enabled");
            return;
        }

        // 清空之前的设备列表
        discoveredDevices.clear();

        // 注册广播接收器
        registerDiscoveryReceiver();

        // 开始扫描
        boolean discoveryStarted = bluetoothAdapter.startDiscovery();

        if (discoveryStarted) {
            isScanning = true;
            Log.d(TAG, "Bluetooth discovery started");

            // 通知扫描开始
            notifyScanStarted();

            // 设置扫描超时
            setupScanTimeout();
        } else {
            notifyScanFailed(-3, "Failed to start bluetooth discovery");
            unregisterDiscoveryReceiver();
        }
    }

    /**
     * 停止扫描
     */
    @SuppressLint("MissingPermission")
    public void stopScan() {
        if (!isScanning) {
            return;
        }

        Log.d(TAG, "Stopping bluetooth discovery");

        // 取消超时检测
        cancelScanTimeout();

        // 停止扫描
        if (bluetoothAdapter != null && bluetoothAdapter.isDiscovering()) {
            bluetoothAdapter.cancelDiscovery();
        }

        // 取消注册广播接收器
        unregisterDiscoveryReceiver();

        // 扫描结束
        isScanning = false;

        // 通知扫描结束
        notifyScanFinished();
    }

    /**
     * 是否正在扫描
     */
    public boolean isScanning() {
        return isScanning;
    }

    /**
     * 获取已发现的设备列表
     */
    public List<BluetoothDevice> getDiscoveredDevices() {
        return new ArrayList<>(discoveredDevices);
    }

    /**
     * 注册广播接收器
     */
    private void registerDiscoveryReceiver() {
        if (btDiscoveryReceiver != null) {
            return;
        }

        btDiscoveryReceiver = new BroadcastReceiver() {
            @SuppressLint("MissingPermission")
            @Override
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
//                Log.d(TAG, "Received broadcast action: " + action);

                if (BluetoothAdapter.ACTION_DISCOVERY_STARTED.equals(action)) {
                    Log.d(TAG, "Discovery started");
                    // 已经在startScan中处理

                } else if (BluetoothDevice.ACTION_FOUND.equals(action)) {
                    // 发现设备
                    BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                    if (device != null) {
                        processDiscoveredDevice(intent, device);
                    }

                } else if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(action)) {
                    // 扫描完成
                    Log.d(TAG, "Discovery finished");
                    stopScan();
                }
            }
        };

        // 注册广播过滤器
        IntentFilter filter = new IntentFilter();
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED);
        filter.addAction(BluetoothDevice.ACTION_FOUND);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);

        try {
            context.registerReceiver(btDiscoveryReceiver, filter);
            Log.d(TAG, "Broadcast receiver registered");
        } catch (Exception e) {
            Log.e(TAG, "Failed to register broadcast receiver: " + e.getMessage());
            btDiscoveryReceiver = null;
        }
    }

    /**
     * 处理发现的设备
     */
    @SuppressLint("MissingPermission")
    private void processDiscoveredDevice(Intent intent, BluetoothDevice device) {
        // 获取设备名称
        String deviceName = device.getName();
        if (deviceName == null) {
            deviceName = "Unknown";
        }

        // 获取RSSI（信号强度）
        short rssiShort = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE);
        int rssi = rssiShort;

        // 获取设备类别
        BluetoothClass deviceClass = intent.getParcelableExtra(BluetoothDevice.EXTRA_CLASS);

        Log.d(TAG, "lfg --------- Device found - Name: " + deviceName +
                ", Address: " + device.getAddress() +
                ", RSSI: " + rssi +
                ", Class: " + (deviceClass != null ? deviceClass.getDeviceClass() : "Unknown"));

        // 添加到已发现设备集合
        if (discoveredDevices.add(device)) {
            // 通知回调发现新设备
            notifyDeviceFound(device, rssi, deviceName);
        }
    }

    /**
     * 取消注册广播接收器
     */
    private void unregisterDiscoveryReceiver() {
        if (btDiscoveryReceiver != null) {
            try {
                context.unregisterReceiver(btDiscoveryReceiver);
                btDiscoveryReceiver = null;
                Log.d(TAG, "Broadcast receiver unregistered");
            } catch (Exception e) {
                Log.e(TAG, "Error unregistering broadcast receiver: " + e.getMessage());
            }
        }
    }

    /**
     * 设置扫描超时
     */
    private void setupScanTimeout() {
        cancelScanTimeout();

        timeoutRunnable = new Runnable() {
            @Override
            public void run() {
                Log.w(TAG, "Scan timeout reached");
                stopScan();
            }
        };

        mainHandler.postDelayed(timeoutRunnable, scanTimeout);
    }

    /**
     * 取消扫描超时检测
     */
    private void cancelScanTimeout() {
        if (timeoutRunnable != null) {
            mainHandler.removeCallbacks(timeoutRunnable);
            timeoutRunnable = null;
        }
    }

    /**
     * 通知扫描开始
     */
    private void notifyScanStarted() {
        if (scanCallback != null) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        scanCallback.onScanStarted();
                    } catch (Exception e) {
                        Log.e(TAG, "Error in onScanStarted callback: " + e.getMessage());
                    }
                }
            });
        }
    }

    /**
     * 通知发现设备
     */
    private void notifyDeviceFound(final BluetoothDevice device, final int rssi, final String deviceName) {
        if (scanCallback != null) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        scanCallback.onDeviceFound(device, rssi, deviceName);
                    } catch (Exception e) {
                        Log.e(TAG, "Error in onDeviceFound callback: " + e.getMessage());
                    }
                }
            });
        }
    }

    /**
     * 通知扫描结束
     */
    private void notifyScanFinished() {
        if (scanCallback != null) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        List<BluetoothDevice> devices = getDiscoveredDevices();
                        scanCallback.onScanFinished(devices);
                    } catch (Exception e) {
                        Log.e(TAG, "Error in onScanFinished callback: " + e.getMessage());
                    }
                }
            });
        }
    }

    /**
     * 通知扫描失败
     */
    private void notifyScanFailed(final int errorCode, final String errorMessage) {
        Log.e(TAG, "Scan failed: " + errorMessage);

        if (scanCallback != null) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        scanCallback.onScanFailed(errorCode, errorMessage);
                    } catch (Exception e) {
                        Log.e(TAG, "Error in onScanFailed callback: " + e.getMessage());
                    }
                }
            });
        }
    }

    /**
     * 释放资源
     */
    public void release() {
        stopScan();
        scanCallback = null;
    }
}
