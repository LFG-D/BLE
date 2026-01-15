package com.xros.bledemo;

import static com.xros.blesdk.BleConfig.GATT_DEVICE_CUSTOM_UUID;
import static com.xros.blesdk.BleConfig.RX_CHAR_UUID;
import static com.xros.blesdk.BleConfig.TX_CHAR_UUID;
import static com.xros.blesdk.packet.PacketConfig.ACK_REQUEST;
import static com.xros.blesdk.packet.PacketConfig.ACK_RESPONSE;

import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.le.ScanResult;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.xros.blesdk.BleDevice;
import com.xros.blesdk.BleManager;
import com.xros.blesdk.callback.BleCallback;
import com.xros.blesdk.callback.MessageCallback;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "BleSdk-MainActivity";
    private BleManager bleManager;
    private Context context;
    private String deviceName;
    private String deviceAddress;

    private ListView listViewDevices;
    private List<BleDevice> deviceList = new ArrayList<>();
    private DeviceListAdapter deviceListAdapter;
    private BleDevice selectedDevice;
    private TextView msgTextView;
    private boolean isConnected = false;

    private void init() {
        msgTextView = findViewById(R.id.tv_msg);
        listViewDevices = findViewById(R.id.listView_devices);

        deviceListAdapter = new DeviceListAdapter(this, deviceList);
        listViewDevices.setAdapter(deviceListAdapter);

        // 设置列表项点击事件
        listViewDevices.setOnItemClickListener((parent, view, position, id) -> {
            selectedDevice = deviceList.get(position);
            String deviceName = selectedDevice.getName();
            String deviceAddr = selectedDevice.getAddress();

            msgTextView.setText(String.format("选中设备: %s\n地址: %s", deviceName, deviceAddr));

            // 高亮显示选中的设备
            deviceListAdapter.setSelectedPosition(position);
            deviceListAdapter.notifyDataSetChanged();
        });

        bleManager = BleManager.getInstance(this);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        context = this;

        init();
    }

    @Override
    protected void onResume() {
        super.onResume();

        // 设置回调
        bleManager.setBleCallback(new BleCallback() {
            @Override
            public void onScanResult(ScanResult result, String manufacturerName) {
                if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    return;
                }

                deviceName = result.getDevice().getName();
                if (deviceName == null) {
                    deviceName = manufacturerName;
                }

                deviceAddress = result.getDevice().getAddress();
                int rssi = result.getRssi();
                Log.d(TAG, "deviceName: " + deviceName + " - " + deviceAddress + " - RSSI: " + rssi);

                // 在主线程更新UI
                runOnUiThread(() -> {
                    updateDeviceList(new BleDevice(deviceName, deviceAddress, rssi, result));
                });
            }

            @Override
            public void onScanFailed(int errorCode) {
                Log.e(TAG, "扫描失败, 错误码: " + errorCode);
                runOnUiThread(() -> {
                    msgTextView.setText(new StringBuilder().append("扫描失败: ").append(errorCode).toString());
                });
            }

            @Override
            public void onConnected(BluetoothDevice device) {
                if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    return;
                }
                Log.d(TAG, "连接成功: " + device.getName());
                isConnected = true;

                runOnUiThread(() -> {
                    msgTextView.setText(new StringBuilder().append("已连接到: ").append(device.getName()).toString());
                });
            }

            @Override
            public void onServicesDiscovered(BluetoothGatt bluetoothGatt, int status) {
                if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    return;
                }
                Log.d(TAG, "发现服务: " + bluetoothGatt.getDevice().getName() + " status：" + status);

                if (status == BluetoothGatt.GATT_SUCCESS) {
                    // 申请MTU
                    bluetoothGatt.requestMtu(512);

                    /*// 服务发现成功设置通知
                    if (selectedDevice != null) {
                        Log.d(TAG, "onConnected: selectedDevice != null");
                        bleManager.setCharacteristicNotification(RX_CHAR_UUID, TX_CHAR_UUID, true);
                    } else {
                        Log.d(TAG, "onConnected: selectedDevice == null");
                    }*/
                }
            }

            @Override
            public void onDisconnected(BluetoothDevice device) {
                if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    return;
                }
                Log.d(TAG, "设备断开连接: " + device.getName());
                runOnUiThread(() -> {
                    msgTextView.setText("设备已断开");
                });
            }

            @Override
            public void onMtuChanged(int mtu) {
                Log.d(TAG, "onMtuChanged, mtu: " + mtu);
            }

            @Override
            public void onConnectionFailed(BluetoothDevice device, int error) {
                if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    return;
                }
                Log.e(TAG, "连接失败: " + device.getName() + ", 错误码: " + error);
                isConnected = false;
                runOnUiThread(() -> {
                    msgTextView.setText("连接失败");
                });

            }

            @Override
            public void onCharacteristicChanged(UUID serviceUuid, UUID charUuid, byte[] data) {
            }

            @Override
            public void onCharacteristicWrite(UUID serviceUuid, UUID charUuid, boolean success) {
                Log.d(TAG, "写入" + (success ? "成功" : "失败"));
            }

            @Override
            public void onCharacteristicRead(UUID serviceUuid, UUID charUuid, byte[] data, boolean success) {
                if (success) {
                    String message = new String(data);
                    Log.d(TAG, "读取成功: " + message);
//                    outputDataTextView.setText(message);
                } else {
                    Log.e(TAG, "读取失败");
                }
            }
        });

        bleManager.setMessageCallback(new MessageCallback() {
            @Override
            public void onMessageReceived(UUID serviceUuid, UUID charUuid, int msgId, byte[] completeData) {

                runOnUiThread(() -> {
                    Log.d(TAG, "onMessageReceived: 收到消息，长度: " + completeData.length + " 字节");
                    Log.d(TAG, "onMessageReceived: completeData: " + Arrays.toString(completeData));
                    int statusCode = -1;
                    if (charUuid.equals(RX_CHAR_UUID)) {
                        if (msgId == 0x01) {
                            // 登录功能
                            if (completeData.length == 1) {
                                statusCode = completeData[0] & 0xFF; // 将byte转为无符号int
                            }

                            if (statusCode == 0x00) {
                                // 已登录
                                msgTextView.setText("已登录");
                                Intent intent = new Intent(MainActivity.this, TestActivity.class);
                                startActivity(intent);

                            } else if (statusCode == 0x01) {
                                // 登录成功
                                msgTextView.setText("登录成功");
                                Intent intent = new Intent(MainActivity.this, TestActivity.class);
                                startActivity(intent);

                            } else if (statusCode == 0x02) {
                                // 未登录
                                msgTextView.setText("登录失败");
                            }
                        }
                    }
                });
            }

            @Override
            public void onMessageSendProgress(UUID charUuid, int progress, int total) {
                Log.d(TAG, "progress: " + progress + "%" + " package : " + total);
            }

            @Override
            public void onMessageSendComplete(UUID charUuid, boolean success) {
                Log.d(TAG, "onMessageSendComplete: charUuid: " + charUuid + " success: " + success);

            }
        });

        // 开始扫描
        findViewById(com.xros.bledemo.R.id.btn_scan).setOnClickListener(v -> {
            deviceList.clear();
            deviceListAdapter.notifyDataSetChanged();
            selectedDevice = null;

            bleManager.startScan(new UUID[]{GATT_DEVICE_CUSTOM_UUID}, 0);
//            bleManager.startScan(null, 0);
            msgTextView.setText("正在扫描");

        });

        // 停止扫描
        findViewById(com.xros.bledemo.R.id.btn_stop_scan).setOnClickListener(v -> {
            bleManager.stopScan();
            msgTextView.setText("扫描已停止");
        });

        // 连接设备
        findViewById(com.xros.bledemo.R.id.btn_connect).setOnClickListener(v -> {
            if (selectedDevice != null) {
                deviceAddress = selectedDevice.getAddress();
                bleManager.connectDevice(deviceAddress);

                msgTextView.setText(new StringBuilder().append("正在连接: ").append(selectedDevice.getName()).toString());
            } else {
                msgTextView.setText("请先在扫描列表中选择一个设备");
            }
        });

        // 登录设备
        findViewById(R.id.btn_login).setOnClickListener(v -> {
            if (!isConnected) {
                msgTextView.setText("请先连接蓝牙");
            } else {
                // 设置通知
                if (selectedDevice != null) {
                    Log.d(TAG, "onConnected: selectedDevice != null");
                    bleManager.setCharacteristicNotification(RX_CHAR_UUID, TX_CHAR_UUID, true);
                }

                int msgId = 0x01;
                int reserved = -1;
                byte ack = ACK_REQUEST;
                byte[] bytes = new byte[2];
                bytes[0] = 0x10;
                bytes[1] = 0x01;
                bleManager.writeData(TX_CHAR_UUID, msgId, reserved, ack, bytes);
            }
        });

        findViewById(com.xros.bledemo.R.id.btn_disconnect).setOnClickListener(v -> {
            bleManager.disconnect();
            isConnected = false;
            msgTextView.setText("连接断开");
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Activity不可见时移除回调
        if (bleManager != null) {
            bleManager.setMessageCallback(null);
            Log.d(TAG, "MainActivity移除回调");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        bleManager.disconnect();
    }

    /**
     * 更新设备列表，避免重复添加同一设备
     */
    private void updateDeviceList(BleDevice newDevice) {
        // 检查是否已存在相同地址的设备
        for (int i = 0; i < deviceList.size(); i++) {
            BleDevice existingDevice = deviceList.get(i);
            if (existingDevice.getAddress().equals(newDevice.getAddress())) {
                // 更新RSSI值
                existingDevice.setRssi(newDevice.getRssi());
                existingDevice.setScanResult(newDevice.getScanResult());
                deviceListAdapter.notifyDataSetChanged();
                return;
            }
        }

        // 如果是新设备，添加到列表
        deviceList.add(newDevice);
        deviceListAdapter.notifyDataSetChanged();
    }

    /**
     * 设备列表适配器
     */
    private class DeviceListAdapter extends ArrayAdapter<BleDevice> {
        private Context context;
        private List<BleDevice> devices;
        private int selectedPosition = -1;

        public DeviceListAdapter(Context context, List<BleDevice> devices) {
            super(context, com.xros.bledemo.R.layout.device_list_item, devices);
            this.context = context;
            this.devices = devices;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ViewHolder holder;

            if (convertView == null) {
                convertView = LayoutInflater.from(context).inflate(com.xros.bledemo.R.layout.device_list_item, parent, false);
                holder = new ViewHolder();
                holder.deviceName = convertView.findViewById(com.xros.bledemo.R.id.tv_device_name);
                holder.deviceAddress = convertView.findViewById(com.xros.bledemo.R.id.tv_device_address);
                holder.rssi = convertView.findViewById(com.xros.bledemo.R.id.tv_rssi);
                convertView.setTag(holder);
            } else {
                holder = (ViewHolder) convertView.getTag();
            }

            BleDevice device = devices.get(position);
            holder.deviceName.setText(device.getName());
            holder.deviceAddress.setText("地址: " + device.getAddress());
            holder.rssi.setText("信号强度: " + device.getRssi() + " dBm");

            // 高亮显示选中的设备
            if (position == selectedPosition) {
                convertView.setBackgroundColor(ContextCompat.getColor(context, android.R.color.holo_blue_light));
            } else {
                convertView.setBackgroundColor(Color.TRANSPARENT);
            }

            return convertView;
        }

        public void setSelectedPosition(int position) {
            this.selectedPosition = position;
        }

        private class ViewHolder {
            TextView deviceName;
            TextView deviceAddress;
            TextView rssi;
        }
    }
}