package com.xros.bledemo;

import static com.xros.bledemo.HexUtil.parseHexStringToByte;
import static com.xros.blesdk.BleConfig.NOTIFY_CHAR_UUID;
import static com.xros.blesdk.BleConfig.VITRUE_SERVICE_UUID;
import static com.xros.blesdk.BleConfig.WRITE_NO_RESPONSE_CHAR_UUID;
import static com.xros.blesdk.packet.PacketConfig.ACK_REQUEST;

import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.le.ScanResult;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.xros.blesdk.BleDevice;
import com.xros.blesdk.BleManager;
import com.xros.blesdk.callback.BleCallback;
import com.xros.blesdk.callback.MessageCallback;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class VitureActivity extends AppCompatActivity {
    private static final String TAG = "BleSdk-VitureActivity";
    private TextView tvInfo;
    private Button btnScan, btnStop, btnConnect, btnDisconnect, btnQuery;
    private EditText etMsgId, etPayload;
    private BleManager bleManager;
    private Context context;
    private String deviceName;
    private String deviceAddress;

    private ListView listViewDevices;
    private List<BleDevice> deviceList = new ArrayList<>();
    private DeviceListAdapter deviceListAdapter;
    private BleDevice selectedDevice;
    private boolean isConnected = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_viture);
        // 初始化
        initViews();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        bleManager.disconnect();
        tvInfo.setText("蓝牙已断开");
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 设置按钮点击事件
        setupClickListeners();
        setCallback();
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

    private void initViews() {
        tvInfo = findViewById(R.id.tv_msg);
        btnScan = findViewById(R.id.btn_scan);
        btnStop = findViewById(R.id.btn_stop);
        btnConnect = findViewById(R.id.btn_connect);
        btnDisconnect = findViewById(R.id.btn_disconnect);
        btnQuery = findViewById(R.id.btn_query);
        etMsgId = findViewById(R.id.et_msgid);
        etPayload = findViewById(R.id.et_payload);
        init();
    }

    private void init() {
        context = this;
        listViewDevices = findViewById(R.id.listView_devices);
        deviceListAdapter = new DeviceListAdapter(this, deviceList);
        listViewDevices.setAdapter(deviceListAdapter);
        // 设置列表项点击事件
        listViewDevices.setOnItemClickListener((parent, view, position, id) -> {
            selectedDevice = deviceList.get(position);
            String deviceName = selectedDevice.getName();
            String deviceAddr = selectedDevice.getAddress();
            tvInfo.setText(String.format("选中设备: %s\n地址: %s", deviceName, deviceAddr));
            // 高亮显示选中的设备
            deviceListAdapter.setSelectedPosition(position);
            deviceListAdapter.notifyDataSetChanged();
        });
        bleManager = BleManager.getInstance(this);
    }

    private void setupClickListeners() {
        btnScan.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tvInfo.setText("正在扫描蓝牙设备...");
                // 扫描蓝牙
                deviceList.clear();
                deviceListAdapter.notifyDataSetChanged();
                selectedDevice = null;
                bleManager.startScan(new UUID[]{VITRUE_SERVICE_UUID}, 0);
//                bleManager.startScan(null, 0);
            }
        });

        btnStop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tvInfo.setText("已停止扫描");
                // 停止扫描
                bleManager.stopScan();
            }
        });

        btnConnect.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                // 连接蓝牙
                if (selectedDevice != null) {
                    deviceAddress = selectedDevice.getAddress();
                    bleManager.connectDevice(deviceAddress);
                    tvInfo.setText(new StringBuilder().append("正在连接: ").append(selectedDevice.getName()).toString());
                } else {
                    tvInfo.setText("请先在扫描列表中选择一个设备");
                }
            }
        });

        btnDisconnect.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // 断开连接
                bleManager.disconnect();
                tvInfo.setText("已断开蓝牙连接");
                isConnected = false;
            }
        });

        btnQuery.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isConnected) {
                    String strMsgId = etMsgId.getText().toString();
                    String strPayload = etPayload.getText().toString();

                    if (strMsgId.isEmpty()) {
                        tvInfo.setText("请输入对应值");
                        return;
                    }

                    // 验证输入格式
                    if (!HexUtil.isValidHexFormat(strMsgId)) {
                        tvInfo.setText("MsgID 请输入0x开头的16进制格式（支持两位），如：0x01, 0xFF");
                        return;
                    }

                    int reserved = -1;
                    byte ack = ACK_REQUEST;

                    byte byteMsgId = parseHexStringToByte(strMsgId);
                    byte[] bytes = new byte[]{};

                    int intMsgId = byteMsgId & 0xFF;  // 转为无符号整数

                    if (!strPayload.isEmpty()) {
                        int intPayload = Integer.parseInt(strPayload);
                        bytes = new byte[] { (byte) intPayload };
                    }

                    bleManager.writeData(WRITE_NO_RESPONSE_CHAR_UUID, intMsgId, reserved, ack, bytes);
                } else {
                    tvInfo.setText("请先进行蓝牙连接");
                }
            }
        });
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

    private void setCallback() {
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
                    tvInfo.setText(new StringBuilder().append("扫描失败: ").append(errorCode).toString());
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
                    tvInfo.setText(new StringBuilder().append("已连接到: ").append(device.getName()).toString());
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

                    // 服务发现成功设置通知
                    if (selectedDevice != null) {
                        Log.d(TAG, "onConnected: selectedDevice != null");
                        bleManager.setCharacteristicNotification(NOTIFY_CHAR_UUID, WRITE_NO_RESPONSE_CHAR_UUID, true);
                    } else {
                        Log.d(TAG, "onConnected: selectedDevice == null");
                    }
                }
            }

            @Override
            public void onDisconnected(BluetoothDevice device) {
                if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    return;
                }
                Log.d(TAG, "设备断开连接: " + device.getName());
                runOnUiThread(() -> {
                    tvInfo.setText("设备已断开");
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
                Log.e(TAG, "连接: " + device.getName() + ", 错误码: " + error);
                if (error == -2) {
                    isConnected = true;
                    tvInfo.setText("设备已连接，不重复连接");
                }
                isConnected = false;
                runOnUiThread(() -> {
                    tvInfo.setText("连接失败");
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
                    if (charUuid.equals(NOTIFY_CHAR_UUID)) {
                        String stringMsg = "";
                        int intMsg = -1;
                        switch (msgId) {
                            case 0x01:
                                // 获取固件版本
                                stringMsg = new String(completeData);
                                break;
                            case 0x02:
                                // 获取BLE Mac地址
                                stringMsg = HexUtil.formatHexString(completeData, true);
                                break;
                            case 0x03:
                                // 获取眼镜 SN
                                stringMsg = new String(completeData);
                                break;
                            case 0x04:
                                // 写入眼镜 SN
                                break;
                            case 0x05:
                                // 获取眼镜 PSN
                                stringMsg = new String(completeData);
                                break;
                            case 0x06:
                                // 写入眼镜 PSN
                                break;
                            case 0x07:
                                // 获取眼镜状态
                                intMsg = completeData[0] & 0xFF;
                                int recordStatus = completeData[1] & 0xFF;
                                int recordTime = ((completeData[2] & 0xFF) << 8) | (completeData[3] & 0xFF);
                                if (intMsg == 0x01) {
                                    stringMsg = "Idle: " + intMsg;
                                } else if (intMsg == 0x02) {
                                    stringMsg = "通话中: " + intMsg;
                                } else if (intMsg == 0x03) {
                                    stringMsg = "会议录制中: " + intMsg + " " + recordStatus + " " + recordTime;
                                }
                                break;
                            case 0x08:
                                // 获取充电、电量信息
                                int leftChargeStatus = completeData[0] & 0xFF;
                                int rightChargeStatus = completeData[1] & 0xFF;
                                int leftBatteryLevel = completeData[2] & 0xFF;
                                int rightBatteryLevel = completeData[3] & 0xFF;
                                stringMsg = "左充电状态：" + leftChargeStatus + " 右充电状态: " + rightChargeStatus
                                        + " 左电量值: " + leftBatteryLevel + " 右电量值: " + rightBatteryLevel;
                                break;
                            case 0x09:
                                // 清除眼镜连接记录
                                break;
                            case 0x0a:
                                // 获取眼镜唯一标识
                                stringMsg = new String(completeData);
                                break;
                            case 0x0b:
                                // 同步时间戳
                                intMsg = ((completeData[0] & 0xFF) << 24) |
                                        ((completeData[1] & 0xFF) << 16) |
                                        ((completeData[2] & 0xFF) << 8) |
                                        (completeData[3] & 0xFF);
                                stringMsg = String.valueOf(intMsg);
                                break;
                            case 0x0c:
                                // 眼镜事件通知
                                intMsg = completeData[0] & 0xFF;
                                stringMsg = String.valueOf(intMsg);
                                break;
                            case 0x10:
                                // 获取当前预设音效
                                intMsg = completeData[0] & 0xFF;
                                if (intMsg == 0x00) {
                                    stringMsg = "Custom EQ: " + intMsg;
                                } else if (intMsg == 0x01) {
                                    stringMsg = "Pop(流行): " + intMsg;
                                } else if (intMsg == 0x02) {
                                    stringMsg = "Rock(摇滚): " + intMsg;
                                } else if (intMsg == 0x03) {
                                    stringMsg = "Classical(古典): " + intMsg;
                                } else if (intMsg == 0x04) {
                                    stringMsg = "Jazz(爵士): " + intMsg;
                                } else if (intMsg == 0x05) {
                                    stringMsg = "Folk(民谣): " + intMsg;
                                } else if (intMsg == 0x06) {
                                    stringMsg = "Electronic(电子): " + intMsg;
                                } else if (intMsg == 0x07) {
                                    stringMsg = "Bass Boost(低音增强): " + intMsg;
                                } else if (intMsg == 0x08) {
                                    stringMsg = "Treble Boost(高音增强): " + intMsg;
                                } else if (intMsg == 0x09) {
                                    stringMsg = "Privacy防漏音(隐私模式): " + intMsg;
                                } else if (intMsg == 0x0a) {
                                    stringMsg = "Night(夜间模式): " + intMsg;
                                } else if (intMsg == 0x20) {
                                    stringMsg = "Music(音乐模式): " + intMsg;
                                } else if (intMsg == 0x21) {
                                    stringMsg = "Voice(人声模式): " + intMsg;
                                } else if (intMsg == 0x22) {
                                    stringMsg = "Theater(影院模式): " + intMsg;
                                }
                                break;
                            case 0x11:
                                //设置当前预设音效
                                break;
                            case 0x12:
                                //获取 10 段均衡增益
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x13:
                                //设置均衡增益
                                intMsg = completeData[0] & 0xFF;
                                int add = ((completeData[1] & 0xFF) << 8) | (completeData[2] & 0xFF);
                                stringMsg = intMsg + " " + add;
                                break;
                            case 0x14:
                                // 获取眼镜音量
                                intMsg = completeData[0] & 0xFF;
                                stringMsg = "眼镜音量: " + intMsg;
                                break;
                            case 0x15:
                                // 设置眼镜音量
                                break;
                            case 0x20:
                                // 获取唤醒词开关状态
                                stringMsg = new String(completeData);
                                break;
                            case 0x21:
                                // 设置唤醒词开关状态
                                stringMsg = new String(completeData);
                                break;
                            case 0x22:
                                // 开始语音传输
                                // TODO
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x23:
                                // 传输语音数据分包
                                // TODO
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x24:
                                // 结束语音传输
                                // TODO
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x25:
                                // 获取 Post TTS Timeout
                                stringMsg = new String(completeData);
                                break;
                            case 0x26:
                                // 设置 Post TTS Timeout
                                stringMsg = new String(completeData);
                                break;
                            case 0x27:
                                // 发送 TTS 心跳
                                break;
                            case 0x30:
                                // 获取剩余存储空间
                                intMsg = ((completeData[0] & 0xFF) << 24) |
                                        ((completeData[1] & 0xFF) << 16) |
                                        ((completeData[2] & 0xFF) << 8) |
                                        (completeData[3] & 0xFF);
                                stringMsg = String.valueOf(intMsg);
                                break;
                            case 0x31:
                                // 获取录音 ID 列表
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x32:
                                // 批量获取录音元数据(文件创建时间戳、时长、存储空间)
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x33:
                                // 开始同步录音文件
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x34:
                                // 传输录音数据分包
                                // TODO
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x35:
                                // 结束同步录音
                                // TODO
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x36:
                                // 删除录音文件
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x37:
                                // 获取录音文件总数量
                                intMsg = ((completeData[0] & 0xFF) << 24) |
                                        ((completeData[1] & 0xFF) << 16) |
                                        ((completeData[2] & 0xFF) << 8) |
                                        (completeData[3] & 0xFF);
                                stringMsg = String.valueOf(intMsg);
                                break;
                            case 0x38:
                                // 获取接听电话自动录音开关
                                stringMsg = new String(completeData);
                                break;
                            case 0x39:
                                // 设置接听电话自动录音开关
                                stringMsg = new String(completeData);
                                break;
                            case 0x3a:
                                // 上报电话录音开始事件
                                break;
                            case 0x40:
                                // 获取剩余存储空间
                                intMsg = ((completeData[0] & 0xFF) << 24) |
                                        ((completeData[1] & 0xFF) << 16) |
                                        ((completeData[2] & 0xFF) << 8) |
                                        (completeData[3] & 0xFF);
                                stringMsg = String.valueOf(intMsg);
                                break;
                            case 0x41:
                                // 获取录音 ID 列表
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x42:
                                // 批量获取录音元数据(文件创建时间戳、时长、存储空间)
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x43:
                                // 开始同步录音文件
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x44:
                                // 传输录音数据分包
                                // TODO
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x45:
                                // 结束同步录音
                                // TODO
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x46:
                                // 删除录音文件
                                // TODO
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x47:
                                // 获取录音文件总数量
                                intMsg = ((completeData[0] & 0xFF) << 24) |
                                        ((completeData[1] & 0xFF) << 16) |
                                        ((completeData[2] & 0xFF) << 8) |
                                        (completeData[3] & 0xFF);
                                stringMsg = String.valueOf(intMsg);
                                break;
                            case 0x4a:
                                // 上报会议录音开始事件
                                intMsg = ((completeData[0] & 0xFF) << 24) |
                                        ((completeData[1] & 0xFF) << 16) |
                                        ((completeData[2] & 0xFF) << 8) |
                                        (completeData[3] & 0xFF);
                                stringMsg = String.valueOf(intMsg);
                                break;
                            case 0x50:
                                // 开始传输 OTA 固件
                                intMsg = ((completeData[0] & 0xFF) << 24) |
                                        ((completeData[1] & 0xFF) << 16) |
                                        ((completeData[2] & 0xFF) << 8) |
                                        (completeData[3] & 0xFF);
                                stringMsg = String.valueOf(intMsg);
                                break;
                            case 0x51:
                                // 传输 OTA 固件数据分包
                                // TODO
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x52:
                                // 结束传输 OTA 固件
                                // TODO
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x53:
                                // 升级结果反馈
                                stringMsg = new String(completeData);
                                break;
                            case 0x60:
                                // 设置 IMU 上报开关
                                stringMsg = new String(completeData);
                                break;
                            case 0x61:
                                // 查询 IMU 上报频率
                                stringMsg = new String(completeData);
                                break;
                            case 0x62:
                                // 设置 IMU 上报频率
                                stringMsg = new String(completeData);
                                break;
                            case 0x63:
                                // IMU 上报
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x64:
                                // 获取点头接听通话开关
                                stringMsg = new String(completeData);
                                break;
                            case 0x65:
                                // 设置点头接听通话开关
                                stringMsg = new String(completeData);
                                break;
                            case 0x66:
                                // 获取摇头拒接通话开关
                                stringMsg = new String(completeData);
                                break;
                            case 0x67:
                                // 设置摇头拒接通话开关
                                stringMsg = new String(completeData);
                                break;
                            case 0x68:
                                // 获取佩戴检测开关
                                stringMsg = new String(completeData);
                                break;
                            case 0x69:
                                // 设置佩戴检测开关
                                stringMsg = new String(completeData);
                                break;
                            case 0x70:
                                // 查询自定义操作
                                int eventId = completeData[0] & 0xFF;
                                int actionTd = completeData[1] & 0xFF;

                                stringMsg = "eventId: " + eventId + " ,actionTd: " + actionTd;
                                break;
                            case 0x71:
                                // 设置自定义操作
                                break;
                            case 0x72:
                                // 执行自定义操作
                                stringMsg = new String(completeData);
                                break;
                            case 0x73:
                                break;
                            case 0x74:
                                // 开始同步日志文件
                                intMsg = ((completeData[0] & 0xFF) << 24) |
                                        ((completeData[1] & 0xFF) << 16) |
                                        ((completeData[2] & 0xFF) << 8) |
                                        (completeData[3] & 0xFF);
                                stringMsg = String.valueOf(intMsg);
                                break;
                            case 0x75:
                                // 传输日志数据分包
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x76:
                                // 结束同步日志
                                stringMsg = Arrays.toString(completeData);
                                break;
                            case 0x77:
                                break;
                            case 0x78:
                                // 获取双连接开关状态
                                stringMsg = new String(completeData);
                                break;
                            case 0x79:
                                // 设置双连接开关状态
                                stringMsg = new String(completeData);
                                break;
                            case 0x80:
                                // App 事件通知
                                stringMsg = new String(completeData);
                                break;

                            default:
                        }
                        tvInfo.setText(stringMsg);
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
    }
}
