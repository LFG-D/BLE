package com.xros.bledemo;

import static com.xros.blesdk.BleConfig.DEVICE_INFO_SERVICE_UUID;
import static com.xros.blesdk.BleConfig.SERVICE_UUID;
import static com.xros.blesdk.BleConfig.UUID_CHAR_READ_NOTIFY;
import static com.xros.blesdk.BleConfig.UUID_CHAR_WRITE;
import static com.xros.blesdk.BleConfig.UUID_Char_Write_Device_Name;
import static com.xros.blesdk.BleConfig.UUID_DESC_NOTIFY;
import static com.xros.blesdk.BleConfig.UUID_GAP_Service;
import static com.xros.blesdk.BleConfig.scanTimeout;

import android.bluetooth.BluetoothDevice;
import android.bluetooth.le.ScanResult;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.xros.blesdk.BleDevice;
import com.xros.blesdk.BleManager;
import com.xros.blesdk.callback.BleCallback;
import com.xros.blesdk.callback.MessageCallback;
import com.xros.blesdk.packet.PacketConfig;
import com.xros.blesdk.packet.PacketSender;
import com.xros.blesdk.packet.ProtocolTest;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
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
    private EditText writeDataEditText;
    private TextView outputDataTextView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        context = this;

        listViewDevices = findViewById(R.id.listView_devices);
        deviceListAdapter = new DeviceListAdapter(this, deviceList);
        listViewDevices.setAdapter(deviceListAdapter);

        outputDataTextView = findViewById(R.id.output_data);

        // 设置列表项点击事件
        listViewDevices.setOnItemClickListener((parent, view, position, id) -> {
            selectedDevice = deviceList.get(position);
            String deviceName = selectedDevice.getName();
            String deviceAddr = selectedDevice.getAddress();

            Toast.makeText(MainActivity.this,
                    "选中设备: " + deviceName + "\n地址: " + deviceAddr,
                    Toast.LENGTH_SHORT).show();

            // 高亮显示选中的设备
            deviceListAdapter.setSelectedPosition(position);
            deviceListAdapter.notifyDataSetChanged();
        });

        // 初始化BLE管理器
        bleManager = BleManager.getInstance(this);

        // 设置回调
        bleManager.setBleCallback(new BleCallback() {
            @Override
            public void onScanResult(ScanResult result, String manufacturerName) {
                if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    return;
                }
                if (deviceName != null) {
                    deviceName = result.getDevice().getName();
                } else {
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
                    Toast.makeText(MainActivity.this, "扫描失败: " + errorCode, Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onConnected(BluetoothDevice device) {
                if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    return;
                }
                Log.d(TAG, "连接成功: " + device.getName());
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "已连接到: " + device.getName(), Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onDisconnected(BluetoothDevice device) {
                if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    return;
                }
                Log.d(TAG, "设备断开连接: " + device.getName());
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "设备已断开", Toast.LENGTH_SHORT).show();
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
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "连接失败", Toast.LENGTH_SHORT).show();
                });

            }

            @Override
            public void onCharacteristicChanged(UUID serviceUuid, UUID charUuid, byte[] data) {
                String message = new String(data);
//                Log.d(TAG, "onCharacteristicChanged message: " + message);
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
                    outputDataTextView.setText(message);
                } else {
                    Log.e(TAG, "读取失败");
                }
            }
        });

        bleManager.setMessageCallback(new MessageCallback() {
            @Override
            public void onMessageReceived(UUID serviceUuid, UUID charUuid, byte[] completeData) {
                String message = new String(completeData, StandardCharsets.UTF_8);
                Log.d(TAG, "onMessageReceived: 收到消息，长度: " + completeData.length + " 字节");

                // TODO 验证消息一致性
                if (message.contains("=== 消息类型1")) {
                    Log.d(TAG, "onMessageReceived: ✓ 收到文本消息");
                } else if (message.contains("\"messageType\": \"JSON_DATA\"")) {
                    Log.d(TAG, "onMessageReceived: ✓ 收到JSON消息");
                }

                // 1. 生成与服务器相同的测试数据
                /*StringBuilder sb = new StringBuilder();
                for (int i = 0; i < 1000; i++) {
                    sb.append("Message ").append(i).append(": This is a test for split transmission.\n");
                }
                String expectedMessage = sb.toString();
                byte[] expectedData = expectedMessage.getBytes(java.nio.charset.StandardCharsets.UTF_8);

                // 2. 比较数据
                boolean isMatch = compareData(completeData, expectedData);

                String message2 = new String(completeData, java.nio.charset.StandardCharsets.UTF_8);
                Log.d(TAG, "onMessageReceived message length: " + message2.length());
                Log.d(TAG, "completeData.length: " + completeData.length + " 字节");
                Log.d(TAG, "数据验证结果: " + (isMatch ? "✓ 匹配成功" : "✗ 匹配失败"));

                if (!isMatch) {
                    Log.w(TAG, "数据不匹配！");
                    Log.w(TAG, "期望长度: " + expectedData.length + "，实际长度: " + completeData.length);
                }*/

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

            bleManager.startScan(new UUID[]{SERVICE_UUID}, 0);
//            bleManager.startScan(null, scanTimeout);

        });

        // 停止扫描
        findViewById(com.xros.bledemo.R.id.btn_stop_scan).setOnClickListener(v -> {
            bleManager.stopScan();
            Toast.makeText(MainActivity.this, "停止扫描", Toast.LENGTH_SHORT).show();
        });

        // 连接设备
        findViewById(com.xros.bledemo.R.id.btn_connect).setOnClickListener(v -> {
            if (selectedDevice != null) {
                deviceAddress = selectedDevice.getAddress();
                bleManager.connectDevice(deviceAddress);
                Toast.makeText(MainActivity.this, "正在连接: " + selectedDevice.getName(), Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(MainActivity.this, "请先在列表中选择一个设备", Toast.LENGTH_SHORT).show();
            }
        });

        // 发送消息
        writeDataEditText = findViewById(com.xros.bledemo.R.id.input_data);
        findViewById(com.xros.bledemo.R.id.btn_write).setOnClickListener(v -> {
            if (selectedDevice != null) {
                String writeText = writeDataEditText.getText().toString();
                byte[] bytes = writeText.getBytes();
                if (TextUtils.isEmpty(writeDataEditText.getText())) {
                    Toast.makeText(MainActivity.this, "The test number cannot be empty", Toast.LENGTH_SHORT).show();
                }else if (bytes.length > 20) {
                    Toast.makeText(MainActivity.this, "Write bytes must not be larger than 20", Toast.LENGTH_SHORT).show();
                } else {
                    int mid = 0x01;
                    int sid = 0x01;
                    byte ack = PacketConfig.ACK_REQUEST;
                    boolean isNeedSplit = true;
                    bleManager.writeData(UUID_CHAR_WRITE, mid, sid, ack, bytes, isNeedSplit);
                }
            } else {
                Toast.makeText(MainActivity.this, "请先连接设备", Toast.LENGTH_SHORT).show();
            }
        });

        // 读取消息
        findViewById(com.xros.bledemo.R.id.btn_read).setOnClickListener(v -> {
            if (selectedDevice != null) {
                bleManager.readCharacteristic(UUID_CHAR_READ_NOTIFY);
            } else {
                Toast.makeText(MainActivity.this, "请先连接设备", Toast.LENGTH_SHORT).show();
            }
        });

        // 设置通知
        findViewById(com.xros.bledemo.R.id.btn_notify).setOnClickListener(v -> {
            if (selectedDevice != null) {
                bleManager.setCharacteristicNotification(UUID_CHAR_READ_NOTIFY, UUID_DESC_NOTIFY, true);
            } else {
                Toast.makeText(MainActivity.this, "请先连接设备", Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(com.xros.bledemo.R.id.btn_disconnect).setOnClickListener(v -> {
            bleManager.disconnect();
        });

        findViewById(com.xros.bledemo.R.id.btn_test).setOnClickListener(v -> {
            ProtocolTest.main();
        });
    }

    private boolean compareData(byte[] actual, byte[] expected) {
        if (actual == null || expected == null) return false;
        if (actual.length != expected.length) return false;

        for (int i = 0; i < actual.length; i++) {
            if (actual[i] != expected[i]) {
                Log.w(TAG, "数据不匹配，位置: " + i +
                        "，期望: " + (expected[i] & 0xFF) +
                        "，实际: " + (actual[i] & 0xFF));
                return false;
            }
        }
        return true;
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