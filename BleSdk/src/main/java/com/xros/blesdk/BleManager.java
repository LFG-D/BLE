package com.xros.blesdk;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelUuid;
import android.util.Log;
import android.util.SparseArray;

import androidx.core.app.ActivityCompat;

import com.xros.blesdk.callback.BleCallback;
import com.xros.blesdk.callback.MessageCallback;
import com.xros.blesdk.packet.PacketReceiver;
import com.xros.blesdk.packet.PacketSender;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class BleManager {
    private static final String TAG = "BleSdk-BleManager";
    private static BleManager instance;

    private BluetoothAdapter bluetoothAdapter;
    private BluetoothLeScanner bleScanner;
    private BluetoothGatt bluetoothGatt;
    private Context context;
    private BleCallback bleCallback;
    private MessageCallback messageCallback;
    private BleConfig bleConfig;

    private Map<UUID, BluetoothGattService> serviceMap = new HashMap<>();
    private Map<UUID, BluetoothGattCharacteristic> characteristicMap = new HashMap<>();

    private PacketReceiver packetReceiver = new PacketReceiver();

    // 设备连接状态
    private enum ConnectionState {
        DISCONNECTED,
        CONNECTING,
        CONNECTED,
        DISCONNECTING
    }

    private ConnectionState connectionState = ConnectionState.DISCONNECTED;

    private BleManager(Context context) {
        this.context = context.getApplicationContext();
        this.bleConfig = new BleConfig();
        initializeBluetooth();
    }

    public static synchronized BleManager getInstance(Context context) {
        if (instance == null) {
            instance = new BleManager(context);
        }
        return instance;
    }

    private void initializeBluetooth() {
        BluetoothManager bluetoothManager =
                (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        if (bluetoothManager != null) {
            bluetoothAdapter = bluetoothManager.getAdapter();
        }
    }

    public boolean isBleEnable() {
        if (bluetoothAdapter == null) {
            return false;
        }
        return bluetoothAdapter.isEnabled();
    }

    // 扫描设备
    public void startScan(final UUID[] serviceUuids, long timeout) {
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled()) {
            if (bleCallback != null) {
                bleCallback.onScanFailed(BluetoothAdapter.ERROR);
            }
            return;
        }

        bleScanner = bluetoothAdapter.getBluetoothLeScanner();
        if (bleScanner == null) return;

        /**
         * 如果传入 UUID 数组，只扫描广播这些服务的设备;
         * 如果serviceUuids为null，则扫描所有BLE设备.
         */
        List<ScanFilter> filters = new ArrayList<>();
        if (serviceUuids != null) {
            for (UUID uuid : serviceUuids) {
                Log.d(TAG, "startScan: uuid: " + uuid);
                ScanFilter filter = new ScanFilter.Builder()
//                        .setServiceUuid(new ParcelUuid(uuid))
                        .setManufacturerData(0x076e, new byte[]{})
                        .build();
                filters.add(filter);
            }
        }

        ScanSettings settings = new ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build();


        if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        bleScanner.startScan(filters, settings, scanCallback);

        // 设置扫描超时
        if (timeout > 0) {
            Log.d(TAG, "startScan: timeout > 0");
            new Handler(Looper.getMainLooper()).postDelayed(() -> stopScan(), timeout);
        }
    }

    private ScanCallback scanCallback = new ScanCallback() {
        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            super.onScanResult(callbackType, result);

            BluetoothDevice bluetoothDevice = result.getDevice();
            if (bluetoothDevice == null) {
                return;
            }

            if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                return;
            }
            String deviceName = bluetoothDevice.getName();

            if (deviceName == null) {
                // 获取制造商特定数据
                SparseArray<byte[]> manufacturerSpecificData = null;
                if (result.getScanRecord() != null) {
                    manufacturerSpecificData = result.getScanRecord().getManufacturerSpecificData();
                }
                if (manufacturerSpecificData != null && manufacturerSpecificData.size() > 0) {
                    int key = manufacturerSpecificData.keyAt(0);
                    byte[] data = manufacturerSpecificData.get(key);

                    if (data != null && data.length > 6) {
                        byte[] manufacturerBytes = new byte[data.length - 6];
                        System.arraycopy(data, 6, manufacturerBytes, 0, data.length - 6);
                        String manufacturerName = new String(manufacturerBytes, StandardCharsets.UTF_8);
                        // 如果制造商名称不为空，使用它作为设备名称；如果不是WQ设备，可能存在乱码问题，需要应用额外处理
                        if (manufacturerName != null && !manufacturerName.trim().isEmpty()) {
                            deviceName = manufacturerName;
                        }
                    }
                }
            }

            if (bleCallback != null) {
                bleCallback.onScanResult(result, deviceName);
            }
        }

        @Override
        public void onScanFailed(int errorCode) {
            super.onScanFailed(errorCode);
            if (bleCallback != null) {
                bleCallback.onScanFailed(errorCode);
            }
        }
    };

    public void stopScan() {
        if (bleScanner != null) {
            if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                return;
            }
            bleScanner.stopScan(scanCallback);
        }
    }

    // 连接设备
    public void connectDevice(String deviceAddress) {
        // 连接设备前进行停止扫描蓝牙
        stopScan();

        BluetoothDevice device = bluetoothAdapter.getRemoteDevice(deviceAddress);
        if (connectionState != ConnectionState.DISCONNECTED) {
            Log.d(TAG, "connectDevice: 已连接，不重复连接");
            if (bleCallback != null) {
                bleCallback.onConnectionFailed(null, -2);
            }
            return;
        }

        if (device == null) {
            if (bleCallback != null) {
                bleCallback.onConnectionFailed(null, -1);
            }
            return;
        }

        connectionState = ConnectionState.CONNECTING;
        if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        bluetoothGatt = device.connectGatt(context, false, gattCallback);
    }

    // 断开连接
    public void disconnect() {
        if (bluetoothGatt != null) {
            if (connectionState != ConnectionState.CONNECTED) {
                return;
            }

            connectionState = ConnectionState.DISCONNECTING;
            if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                return;
            }
            bluetoothGatt.disconnect();
            bluetoothGatt.close();
            connectionState = ConnectionState.DISCONNECTED;
        }
    }

    // 发送消息
    public void writeData(UUID charUuid, int msgId, int reserved, byte ack, byte[] data) {
        // 写入数据成功会回调->onCharacteristicWrite()
        if (bluetoothGatt == null || connectionState != ConnectionState.CONNECTED) {
            return;
        }

        Log.d(TAG, "writeData: original data: " + Arrays.toString(data));
        BluetoothGattCharacteristic characteristic = characteristicMap.get(charUuid);
        if (characteristic == null) {
            return;
        }

        // 处理写入数据
        byte[] packData = PacketSender.packDataDownlink(data, msgId, reserved, ack);
        characteristic.setValue(packData);
        if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        bluetoothGatt.writeCharacteristic(characteristic);

        if (messageCallback != null) {
            messageCallback.onMessageSendComplete(charUuid, true);
        }
    }

    // 读取特征值
    public void readCharacteristic(UUID charUuid) {
        // 读取数据成功会回调->onCharacteristicRead()
        BluetoothGattCharacteristic characteristic = characteristicMap.get(charUuid);
        if (characteristic != null && bluetoothGatt != null) {
            if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                return;
            }
            bluetoothGatt.readCharacteristic(characteristic);
        }
    }

    // 设置特征值通知
    public void setCharacteristicNotification(UUID charUuid, UUID descUuid, boolean enabled) {
        // Characteristic变化会回调->onCharacteristicChanged()
        BluetoothGattCharacteristic characteristic = characteristicMap.get(charUuid);
        if (characteristic == null || bluetoothGatt == null) return;

        if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        bluetoothGatt.setCharacteristicNotification(characteristic, enabled);

        BluetoothGattDescriptor descriptor = characteristic.getDescriptor(descUuid);
        if (descriptor != null) {
            descriptor.setValue(enabled ?
                    BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE :
                    BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE);
            bluetoothGatt.writeDescriptor(descriptor);
        }
    }

    // GATT回调
    private final BluetoothGattCallback gattCallback = new BluetoothGattCallback() {
        @Override
        public void onConnectionStateChange(BluetoothGatt gatt, int status, int newState) {
            super.onConnectionStateChange(gatt, status, newState);

            if (newState == BluetoothProfile.STATE_CONNECTED) {
                connectionState = ConnectionState.CONNECTED;
                if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    return;
                }
                bluetoothGatt.discoverServices();
                if (bleCallback != null) {
                    bleCallback.onConnected(gatt.getDevice());
                }
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                connectionState = ConnectionState.DISCONNECTED;
                if (bleCallback != null) {
                    bleCallback.onDisconnected(gatt.getDevice());
                }
            }
        }

        @Override
        public void onServicesDiscovered(BluetoothGatt gatt, int status) {
            super.onServicesDiscovered(gatt, status);

            if (status == BluetoothGatt.GATT_SUCCESS) {
                List<BluetoothGattService> services = gatt.getServices();
                for (BluetoothGattService service : services) {
                    serviceMap.put(service.getUuid(), service);
                    Log.d(TAG, "onServicesDiscovered, service.getUuid(): " + service.getUuid().toString());

                    List<BluetoothGattCharacteristic> characteristics =
                            service.getCharacteristics();
                    for (BluetoothGattCharacteristic characteristic : characteristics) {
                        characteristicMap.put(characteristic.getUuid(), characteristic);
                        Log.d(TAG, "onServicesDiscovered, characteristic.getUuid(): " + characteristic.getUuid().toString());
                    }
                }

                if (bleCallback != null) {
                    bleCallback.onServicesDiscovered(gatt,status);
                }
            }
        }

        @Override
        public void onCharacteristicChanged(BluetoothGatt gatt,
                                            BluetoothGattCharacteristic characteristic) {
            super.onCharacteristicChanged(gatt, characteristic);

            byte[] data = characteristic.getValue();
//            String valueStr = new String(data);
            UUID charUuid = characteristic.getUuid();
            UUID serviceUuid = characteristic.getService().getUuid();

            if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                return;
            }

            // 接收数据处理
            byte[] result = packetReceiver.processPacket(data);
            int msgId = packetReceiver.getMsgId();

            if (result != null) {
//                String received = new String(result, java.nio.charset.StandardCharsets.UTF_8);
                Log.d(TAG, "onCharacteristicChanged, result.length: " + result.length);

                if (messageCallback != null) {
                    messageCallback.onMessageReceived(serviceUuid, charUuid, msgId, result);
                }
            }

            if (bleCallback != null) {
                bleCallback.onCharacteristicChanged(serviceUuid, charUuid, data);
            }
        }

        @Override
        public void onMtuChanged(BluetoothGatt gatt, int mtu, int status) {
            super.onMtuChanged(gatt, mtu, status);

            if (status == BluetoothGatt.GATT_SUCCESS) {
                Log.i(TAG, "MTU协商成功，新MTU：" + mtu + " - status: " + status);
                bleConfig.setMtuSize(mtu);

                if (bleCallback != null) {
                    bleCallback.onMtuChanged(mtu);
                }
            }

        }

        @Override
        public void onCharacteristicWrite(BluetoothGatt gatt,
                                          BluetoothGattCharacteristic characteristic,
                                          int status) {
            super.onCharacteristicWrite(gatt, characteristic, status);

            UUID charUuid = characteristic.getUuid();
            UUID serviceUuid = characteristic.getService().getUuid();
            if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                return;
            }

            String valueStr = new String(characteristic.getValue());
            byte[] valueBytes = characteristic.getValue();
            Log.d(TAG, "Raw bytes: " + Arrays.toString(valueBytes));
            Log.i(TAG, String.format("onCharacteristicWrite: %s, %s, %s, %s, %s", gatt.getDevice().getName(),
                    gatt.getDevice().getAddress(), charUuid, valueStr, status));
            Log.i(TAG, "Write Characteristic[" + charUuid + "]:\n" + valueStr);

            if (bleCallback != null) {
                bleCallback.onCharacteristicWrite(serviceUuid, charUuid,
                        status == BluetoothGatt.GATT_SUCCESS);
            }
        }

        @Override
        public void onCharacteristicRead(BluetoothGatt gatt,
                                         BluetoothGattCharacteristic characteristic,
                                         int status) {
            super.onCharacteristicRead(gatt, characteristic, status);

            UUID charUuid = characteristic.getUuid();
            UUID serviceUuid = characteristic.getService().getUuid();

            byte[] data = characteristic.getValue();
            Log.d(TAG, "onCharacteristicRead: === original data: " + Arrays.toString(data));
            if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                return;
            }

            // 接收数据处理
            byte[] result = packetReceiver.processPacket(data);
            int msgId = packetReceiver.getMsgId();

            Log.d(TAG, "onCharacteristicRead: === process data: " + Arrays.toString(result));

            if (result != null) {
                String received = new String(result, java.nio.charset.StandardCharsets.UTF_8);
                Log.d(TAG, "onCharacteristicRead: 接收完成，数据长度:" + result.length + " 字节");

                Log.i(TAG, String.format("onCharacteristicRead: %s, %s, %s, %s, %s", gatt.getDevice().getName(),
                        gatt.getDevice().getAddress(), charUuid, received, status));
                Log.i(TAG, "Read the Characteristic[" + charUuid + "]:\n" + received);

                if (messageCallback != null) {
                    messageCallback.onMessageReceived(serviceUuid, charUuid, msgId, result);
                }
            }

            if (bleCallback != null) {
                bleCallback.onCharacteristicRead(serviceUuid, charUuid,
                        result, status == BluetoothGatt.GATT_SUCCESS);
            }
        }
    };

    // 设置回调
    public void setBleCallback(BleCallback callback) {
        this.bleCallback = callback;
    }

    public void setMessageCallback(MessageCallback callback) {
        this.messageCallback = callback;
    }

    public void setConfig(BleConfig config) {
        this.bleConfig = config;
    }

    // 获取服务和特征
    public BluetoothGattService getService(UUID serviceUuid) {
        return serviceMap.get(serviceUuid);
    }

    public BluetoothGattCharacteristic getCharacteristic(UUID charUuid) {
        return characteristicMap.get(charUuid);
    }

    public boolean isConnected() {
        return connectionState == ConnectionState.CONNECTED;
    }
}