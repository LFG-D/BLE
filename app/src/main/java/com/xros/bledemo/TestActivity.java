package com.xros.bledemo;

import static com.xros.blesdk.BleConfig.RX_CHAR_UUID;
import static com.xros.blesdk.BleConfig.TX_CHAR_UUID;
import static com.xros.blesdk.packet.PacketConfig.ACK_REQUEST;
import static com.xros.blesdk.packet.PacketConfig.ACK_RESPONSE;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.xros.blesdk.BleManager;
import com.xros.blesdk.callback.MessageCallback;

import java.util.UUID;

public class TestActivity extends AppCompatActivity {
    private static final String TAG = "BleSdk-TestActivity";
    private TextView responseTextView;
    private TextView sendTextView;
    private Button fwVersionButton;
    private Button bleMacButton;
    private Button getStatusButton;
    private Button getBatteryButton;
    private Button getInfoButton;
    private Button getIdentifierButton;

    private Button getPresetButton;
    private Button getVolumeButton;
    private Button setPresetButton;
    private Button setVolumeButton;
    private EditText setPresetEditText;
    private EditText setVolumeEditText;

    private EditText eventIdEditText;
    private EditText actionIdEditText;
    private EditText queryEventEditText;
    private Button setEventActionButton;
    private Button queryCustomActionButton;

    private Button logoutButton;
    private BleManager bleManager;

    public TestActivity() {
        super();
    }

    private void init() {
        responseTextView = findViewById(R.id.tv_response);
        sendTextView = findViewById(R.id.tv_send);
        // glass
        fwVersionButton = findViewById(R.id.btn_get_fw_version);
        bleMacButton = findViewById(R.id.btn_get_ble_mac);
        getStatusButton = findViewById(R.id.btn_get_status);
        getBatteryButton = findViewById(R.id.btn_get_battery);
        getInfoButton = findViewById(R.id.btn_get_info);
        getIdentifierButton = findViewById(R.id.btn_get_identifier);
        // audio
        getPresetButton = findViewById(R.id.btn_get_preset);
        getVolumeButton = findViewById(R.id.btn_get_volume);
        setPresetButton = findViewById(R.id.btn_set_preset);
        setVolumeButton = findViewById(R.id.btn_set_volume);
        setPresetEditText = findViewById(R.id.et_set_preset);
        setVolumeEditText = findViewById(R.id.et_set_volume);

        //event-action
        eventIdEditText = findViewById(R.id.et_custom_event);
        actionIdEditText = findViewById(R.id.et_action_id);
        setEventActionButton = findViewById(R.id.btn_set_custom_action);
        queryEventEditText = findViewById(R.id.et_query_event);
        queryCustomActionButton = findViewById(R.id.btn_query_custom_action);

        logoutButton = findViewById(R.id.btn_logout);
        bleManager = BleManager.getInstance(this);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_test);

        init();
    }

    @Override
    protected void onResume() {
        super.onResume();

        bleManager.setMessageCallback(new MessageCallback() {
            @Override
            public void onMessageReceived(UUID serviceUuid, UUID charUuid, int msgId, byte[] completeData) {
                runOnUiThread(() -> {
                    Log.d(TAG, "onMessageReceived: 收到消息，长度: " + completeData.length + " 字节");
                    if (charUuid.equals(RX_CHAR_UUID)) {
                        String stringMsg = "";
                        int intMsg = -1;
                        switch (msgId) {
                            case 0x03:
                                // 获取固件版本
                                stringMsg = new String(completeData);
                                break;
                            case 0x04:
                                // 获取BLE Mac地址
//                                stringMsg = new String(completeData);

                                stringMsg = HexUtil.formatHexString(completeData, true);
                                break;
                            case 0x05:
                                // 获取眼镜状态
                                intMsg = completeData[0] & 0xFF;
                                if (intMsg == 0x01) {
                                    stringMsg = "Idle: " + intMsg;
                                } else if (intMsg == 0x02) {
                                    stringMsg = "通话中: " + intMsg;
                                } else if (intMsg == 0x03) {
                                    stringMsg = "实时翻译: " + intMsg;
                                } else if (intMsg == 0x04) {
                                    stringMsg = "实时听译: " + intMsg;
                                } else if (intMsg == 0x05) {
                                    stringMsg = "AI速记: " + intMsg;
                                } else if (intMsg == 0x06) {
                                    stringMsg = "AI导游: " + intMsg;
                                } else if (intMsg == 0x07) {
                                    stringMsg = "AI畅聊: " + intMsg;
                                } else if (intMsg == 0x08) {
                                    stringMsg = "录音: " + intMsg;
                                }
                                break;
                            case 0x06:
                                // 获取充电、电量信息
                                int leftChargeStatus = completeData[0] & 0xFF;
                                int rightChargeStatus = completeData[1] & 0xFF;
                                int leftBatteryLevel = completeData[2] & 0xFF;
                                int rightBatteryLevel = completeData[3] & 0xFF;
                                stringMsg = "左充电状态：" + leftChargeStatus + " 右充电状态: " + rightChargeStatus
                                        + " 左电量值: " + leftBatteryLevel + " 右电量值: " + rightBatteryLevel;
                                break;
                            case 0x07:
                                // 获取眼镜佩戴信息
                                int leftStatus = completeData[0] & 0xFF;
                                int rightStatus = completeData[1] & 0xFF;
                                stringMsg = "左耳佩戴状态：" + leftStatus + " 右耳佩戴状态: " + rightStatus;
                                break;
                            case 0x08:
                                // 获取眼镜唯一标识
                                stringMsg = new String(completeData);
                                break;
                            case 0x10:
                                // 获取当前预设音效
                                intMsg = completeData[0] & 0xFF;
                                if (intMsg == 0x00) {
                                    stringMsg = "Custom EQ: " + intMsg;
                                } else if (intMsg == 0x01) {
                                    stringMsg = "Pop(流行): " + intMsg;
                                } else if (intMsg == 0x02) {
                                    stringMsg = "Bass Boost(低音增强): " + intMsg;
                                } else if (intMsg == 0x03) {
                                    stringMsg = "Treble Boost(高音增强): " + intMsg;
                                } else if (intMsg == 0x04) {
                                    stringMsg = "Privacy(隐私模式): " + intMsg;
                                }
                                break;
                            case 0x11:
                                break;
                            case 0x12:
                                // 获取眼镜音量
                                intMsg = completeData[0] & 0xFF;
                                stringMsg = "眼镜音量: " + intMsg;
                                break;
                            case 0x13:
                                break;

                            case 0x20:
                                // 查询自定义操作
                                int eventId = completeData[0] & 0xFF;
                                int actionTd = completeData[1] & 0xFF;

                                stringMsg = "eventId: " + eventId + " ,actionTd: " + actionTd;
                                break;
                            case 0x21:
                                break;

                            default:
                        }
                        responseTextView.setText(stringMsg);
                    }
                });
            }

            @Override
            public void onMessageSendProgress(UUID charUuid, int progress, int total) {

            }

            @Override
            public void onMessageSendComplete(UUID charUuid, boolean success) {

            }
        });

        fwVersionButton.setOnClickListener(v -> {
            String messageName = "MSG_GET_FW_VERSION";
            int msgId = 0x03;
            int reserved = -1;
            byte ack = ACK_REQUEST;
            byte[] emptyBytes = new byte[0];

            bleManager.writeData(TX_CHAR_UUID, msgId, reserved, ack, emptyBytes);
            Log.d(TAG, "onResume: 获取固件版本");
            sendTextView.setText(messageName + " + " + msgId);

        });

        bleMacButton.setOnClickListener(v -> {
            String messageName = "MSG_GET_BLE_MAC";
            int msgId = 0x04;
            int reserved = -1;
            byte ack = ACK_REQUEST;
            byte[] emptyBytes = new byte[0];

            bleManager.writeData(TX_CHAR_UUID, msgId, reserved, ack, emptyBytes);
            sendTextView.setText(messageName + " + " + msgId);

        });

        getStatusButton.setOnClickListener(v -> {
            String messageName = "MSG_GET_GLASS_STATE";
            int msgId = 0x05;
            int reserved = -1;
            byte ack = ACK_REQUEST;
            byte[] emptyBytes = new byte[0];

            bleManager.writeData(TX_CHAR_UUID, msgId, reserved, ack, emptyBytes);
            sendTextView.setText(messageName + " + " + msgId);
        });

        getBatteryButton.setOnClickListener(v -> {
            String messageName = "MSG_GET_BATTERY_INFO";
            int msgId = 0x06;
            int reserved = -1;
            byte ack = ACK_REQUEST;
            byte[] emptyBytes = new byte[0];

            bleManager.writeData(TX_CHAR_UUID, msgId, reserved, ack, emptyBytes);
            sendTextView.setText(messageName + " + " + msgId);
        });

        getInfoButton.setOnClickListener(v -> {
            String messageName = "MSG_GLASS_WEAR_EVENT";
            int msgId = 0x07;
            int reserved = -1;
            byte ack = ACK_REQUEST;
            byte[] emptyBytes = new byte[0];

            bleManager.writeData(TX_CHAR_UUID, msgId, reserved, ack, emptyBytes);
            sendTextView.setText(messageName + " + " + msgId);
        });

        getIdentifierButton.setOnClickListener(v -> {
            String messageName = "MSG_GET_GLASS_IDENTIFIER";
            int msgId = 0x08;
            int reserved = -1;
            byte ack = ACK_REQUEST;
            byte[] emptyBytes = new byte[0];

            bleManager.writeData(TX_CHAR_UUID, msgId, reserved, ack, emptyBytes);
            sendTextView.setText(messageName + " + " + msgId);
        });

        getPresetButton.setOnClickListener(v -> {
            String messageName = "MSG_GET_PRESET_EQ";
            int msgId = 0x10;
            int reserved = -1;
            byte ack = ACK_REQUEST;
            byte[] emptyBytes = new byte[0];

            bleManager.writeData(TX_CHAR_UUID, msgId, reserved, ack, emptyBytes);
            sendTextView.setText(messageName + " + " + msgId);
        });

        getVolumeButton.setOnClickListener(v -> {
            String messageName = "MSG_GET_VOLUME";
            int msgId = 0x12;
            int reserved = -1;
            byte ack = ACK_REQUEST;
            byte[] emptyBytes = new byte[0];

            bleManager.writeData(TX_CHAR_UUID, msgId, reserved, ack, emptyBytes);
            sendTextView.setText(messageName + " + " + msgId);
        });

        setPresetButton.setOnClickListener(v -> {
            String presetValue = setPresetEditText.getText().toString().trim();

            if (presetValue.isEmpty()) {
                sendTextView.setText("请输入预设音效值(0x00~0x04)");
                return;
            }

            // 验证输入格式
            if (!isValidHexFormat(presetValue)) {
                sendTextView.setText("请输入0x开头的16进制格式（支持两位），如：0x01, 0xFF");
                return;
            }

            String messageName = "MSG_SET_PRESET_EQ";
            int msgId = 0x11;
            int reserved = -1;
            byte ack = ACK_REQUEST;

            byte byteValue = parseHexStringToByte(presetValue);

            byte[] bytes = new byte[1];
            bytes[0] = byteValue;

            bleManager.writeData(TX_CHAR_UUID, msgId, reserved, ack, bytes);
            sendTextView.setText(messageName + " + " + msgId + " + EQ value: " + presetValue);
        });

        setVolumeButton.setOnClickListener(v -> {
            String volumeValue = setVolumeEditText.getText().toString().trim();
            if (volumeValue.isEmpty()) {
                sendTextView.setText("请输入音量值(0x00~0x10)");
                return;
            }

            // 验证输入格式
            if (!isValidHexFormat(volumeValue)) {
                sendTextView.setText("请输入0x开头的16进制格式（支持两位），如：0x01, 0xFF");
                return;
            }

            String messageName = "MSG_SET_VOLUME";
            int msgId = 0x13;
            int reserved = -1;
            byte ack = ACK_REQUEST;

            byte byteValue = parseHexStringToByte(volumeValue);

            // 额外检查音量范围 (0x00~0x10 = 0~16)
            int intValue = byteValue & 0xFF;  // 转为无符号整数
            if (intValue > 16) {  // 0x10 = 16
                sendTextView.setText(String.format("音量值超出范围 (0x00~0x10)，当前: 0x%02X (%d)",
                        intValue, intValue));
                return;
            }

            byte[] bytes = new byte[1];
            bytes[0] = byteValue;

            bleManager.writeData(TX_CHAR_UUID, msgId, reserved, ack, bytes);
            sendTextView.setText(messageName + " + " + msgId + " + volume value: " + volumeValue);
        });

        setEventActionButton.setOnClickListener(v -> {
            String eventId = eventIdEditText.getText().toString().trim();
            String actionId = actionIdEditText.getText().toString().trim();

            if (eventId.isEmpty() || actionId.isEmpty()) {
                sendTextView.setText("请输入eventId和actionId");
                return;
            }

            // 验证输入格式
            if (!isValidHexFormat(eventId) || !isValidHexFormat(actionId)) {
                sendTextView.setText("请输入0x开头的16进制格式（支持两位），如：0x01, 0xFF");
                return;
            }

            String messageName = "MSG_SET_CUSTOM_ACTION";
            int msgId = 0x21;
            int reserved = -1;
            byte ack = ACK_REQUEST;

            byte byteEventIdValue = parseHexStringToByte(eventId);
            byte byteActionIdValue = parseHexStringToByte(actionId);

            byte[] bytes = new byte[2];
            bytes[0] = byteEventIdValue;
            bytes[1] = byteActionIdValue;

            bleManager.writeData(TX_CHAR_UUID, msgId, reserved, ack, bytes);

            sendTextView.setText(messageName + " + " + msgId + " + " +
                    "eventId: " + eventId + " + " +
                    "actionId: " + actionId);
        });

        queryCustomActionButton.setOnClickListener(v -> {
            String queryEvent = queryEventEditText.getText().toString().trim();
            if (queryEvent.isEmpty()) {
                sendTextView.setText("请输入要查询的eventId");
                return;
            }

            // 验证输入格式
            if (!isValidHexFormat(queryEvent)) {
                sendTextView.setText("请输入0x开头的16进制格式（支持两位），如：0x01, 0xFF");
                return;
            }

            String messageName = "MSG_GET_CUSTOM_ACTION";
            int msgId = 0x20;
            int reserved = -1;
            byte ack = ACK_REQUEST;

            byte byteEventIdValue = parseHexStringToByte(queryEvent);
            byte[] bytes = new byte[]{byteEventIdValue};

            bleManager.writeData(TX_CHAR_UUID, msgId, reserved, ack, bytes);
            sendTextView.setText(messageName + " + " + msgId + " + " +
                    "eventId: " + queryEvent);
        });

        logoutButton.setOnClickListener(v -> {
            finish();
            sendTextView.setText("退出登录");
        });

    }

    /**
     * 验证是否为有效的0x开头16进制格式
     */
    private boolean isValidHexFormat(String input) {
        if (input == null || input.trim().isEmpty()) {
            return false;
        }

        String trimmed = input.trim();

        // 必须以0x开头
        if (!trimmed.toLowerCase().startsWith("0x")) {
            return false;
        }

        // 0x后面必须有内容
        String hexPart = trimmed.substring(2);
        if (hexPart.isEmpty()) {
            return false;
        }

        // 检查长度（最多2位16进制数，对应0-255）
        if (hexPart.length() > 2) {
            return false;
        }

        // 只能包含0-9, A-F, a-f
        return hexPart.matches("[0-9A-Fa-f]+");
    }

    /**
     * 将0x开头的16进制字符串转换为字节
     */
    private byte parseHexStringToByte(String hexString) throws NumberFormatException {
        if (hexString == null || hexString.trim().isEmpty()) {
            throw new NumberFormatException("输入为空");
        }

        String trimmed = hexString.trim().toLowerCase();

        // 必须包含0x前缀
        if (!trimmed.startsWith("0x")) {
            throw new NumberFormatException("必须以0x开头");
        }

        // 提取16进制部分
        String hexPart = trimmed.substring(2);
        if (hexPart.isEmpty()) {
            throw new NumberFormatException("缺少16进制数值");
        }

        // 检查长度（最多2位16进制数，对应0-255）
        if (hexPart.length() > 2) {
            throw new NumberFormatException("16进制数值太长，应为1-2位");
        }

        try {
            int value = Integer.parseInt(hexPart, 16);

            // 检查范围（0-255）
            if (value < 0 || value > 255) {
                throw new NumberFormatException("数值超出范围 (0x00-0xFF)");
            }

            return (byte) (value & 0xFF);

        } catch (NumberFormatException e) {
            throw new NumberFormatException("无效的16进制数值: " + hexPart);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Activity不可见时移除回调
        if (bleManager != null) {
            bleManager.setMessageCallback(null);
            Log.d(TAG, "TestActivity移除回调");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }
}
