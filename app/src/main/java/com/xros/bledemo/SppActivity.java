package com.xros.bledemo;

import android.app.Activity;
import android.bluetooth.BluetoothDevice;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.core.app.ActivityCompat;

import com.xros.blesdk.spp.ClassicBluetoothConnector;
import com.xros.blesdk.spp.ClassicBluetoothScanner;
import com.xros.blesdk.spp.SppConnectionCallback;
import com.xros.blesdk.spp.SppScanCallback;

import java.util.List;

public class SppActivity extends Activity {
    private static final String TAG = "MainActivity";

    private ClassicBluetoothScanner bluetoothScanner;
    private ClassicBluetoothConnector bluetoothConnector;
    private TextView statusTextView;
    private Button scanButton;
    private Button connectButton;
    private Button disconnectButton;
    private Button sendButton;
    private Context context;

    private BluetoothDevice selectedDevice;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_spp);

        context = this;

        // 初始化UI
        statusTextView = findViewById(R.id.status_text);
        scanButton = findViewById(R.id.scan_button);
        connectButton = findViewById(R.id.connect_button);
        disconnectButton = findViewById(R.id.disconnect_button);
        sendButton = findViewById(R.id.send_button);

        // 初始化蓝牙管理器
        bluetoothScanner = ClassicBluetoothScanner.getInstance(this);
        bluetoothConnector = new ClassicBluetoothConnector();

        // 设置按钮点击监听器
        scanButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startBluetoothScan();
            }
        });

        connectButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                connectToDevice();
            }
        });

        disconnectButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                disconnectDevice();
            }
        });

        sendButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendTestData();
            }
        });

        // 更新UI状态
        updateUI();
    }

    /**
     * 开始蓝牙扫描
     */
    private void startBluetoothScan() {
        Log.d(TAG, "Starting bluetooth scan");
        updateStatus("开始扫描...");

        bluetoothScanner.startScan(new SppScanCallback() {
            @Override
            public void onScanStarted() {
                Log.d(TAG, "Bluetooth scan started");
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        updateStatus("扫描中...");
                        scanButton.setText("停止扫描");
                    }
                });
            }

            @Override
            public void onDeviceFound(BluetoothDevice device, int rssi, String deviceName) {
                Log.d(TAG, "lfg ------------- Device found: " + deviceName + " (" + device.getAddress() + ")");
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        // 这里可以更新设备列表
//                        updateStatus("发现设备: " + deviceName);
//                        Log.d(TAG, "run: lfg ---------------------- deviceName: " + deviceName);

                        // 选择第一个设备作为示例
                        if (selectedDevice == null) {
                            selectedDevice = device;
                        }
                    }
                });
            }

            @Override
            public void onScanFinished(List<BluetoothDevice> devices) {
                Log.d(TAG, "Bluetooth scan finished, found " + devices.size() + " devices");
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        updateStatus("扫描完成，发现 " + devices.size() + " 个设备");
                        scanButton.setText("开始扫描");
                        updateUI();
                    }
                });
            }

            @Override
            public void onScanFailed(int errorCode, String errorMessage) {
                Log.e(TAG, "Bluetooth scan failed: " + errorMessage);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        updateStatus("扫描失败: " + errorMessage);
                        scanButton.setText("开始扫描");
                    }
                });
            }
        });
    }

    /**
     * 连接到设备
     */
    private void connectToDevice() {
        if (selectedDevice == null) {
            updateStatus("请先选择设备");
            return;
        }

        if (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        Log.d(TAG, "Connecting to device: " + selectedDevice.getName());
        updateStatus("正在连接...");

        bluetoothConnector.connect(selectedDevice, new SppConnectionCallback() {
            @Override
            public void onConnecting() {
                Log.d(TAG, "Connecting to device...");
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        updateStatus("正在连接...");
                    }
                });
            }

            @Override
            public void onConnected() {
                Log.d(TAG, "Connected to device");
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                            return;
                        }
                        updateStatus("已连接到: " + selectedDevice.getName());
                        updateUI();
                    }
                });
            }

            @Override
            public void onDisconnected() {
                Log.d(TAG, "Disconnected from device");
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        updateStatus("连接已断开");
                        updateUI();
                    }
                });
            }

            @Override
            public void onConnectionFailed(String errorMessage) {
                Log.e(TAG, "Connection failed: " + errorMessage);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        updateStatus("连接失败: " + errorMessage);
                        updateUI();
                    }
                });
            }

            @Override
            public void onDataReceived(byte[] data) {
                Log.d(TAG, "Data received: " + data.length + " bytes");
                final String receivedText = new String(data);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        updateStatus("收到数据: " + receivedText);
                    }
                });
            }

            @Override
            public void onDataSent(byte[] data) {
                Log.d(TAG, "Data sent: " + data.length + " bytes");
            }

            @Override
            public void onDataSendFailed(byte[] data, String errorMessage) {
                Log.e(TAG, "Data send failed: " + errorMessage);
            }
        });
    }

    /**
     * 断开设备连接
     */
    private void disconnectDevice() {
        Log.d(TAG, "Disconnecting device");
        bluetoothConnector.disconnect();
        updateStatus("已断开连接");
        updateUI();
    }

    /**
     * 发送测试数据
     */
    private void sendTestData() {
        if (!bluetoothConnector.isConnected()) {
            updateStatus("未连接，无法发送数据");
            return;
        }

        String testMessage = "Hello Bluetooth!";
        byte[] data = testMessage.getBytes();

        boolean success = bluetoothConnector.sendData(data);
        if (success) {
            updateStatus("数据发送成功: " + testMessage);
        } else {
            updateStatus("数据发送失败");
        }
    }

    /**
     * 更新状态显示
     */
    private void updateStatus(final String message) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                statusTextView.setText(message);
                Log.d(TAG, "Status: " + message);
            }
        });
    }

    /**
     * 更新UI状态
     */
    private void updateUI() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                boolean isScanning = bluetoothScanner.isScanning();
                boolean isConnected = bluetoothConnector.isConnected();

                // 更新按钮状态
                scanButton.setText(isScanning ? "停止扫描" : "开始扫描");
                scanButton.setEnabled(!isConnected);
                connectButton.setEnabled(!isConnected && selectedDevice != null);
                disconnectButton.setEnabled(isConnected);
                sendButton.setEnabled(isConnected);

                // 更新按钮文本
                if (selectedDevice != null) {
                    if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                        return;
                    }
                    connectButton.setText("连接到 " + selectedDevice.getName());
                } else {
                    connectButton.setText("连接设备");
                }
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        // 释放资源
        if (bluetoothScanner != null) {
            bluetoothScanner.release();
        }

        if (bluetoothConnector != null) {
            bluetoothConnector.release();
        }
    }
}
