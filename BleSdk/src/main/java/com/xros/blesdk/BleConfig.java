package com.xros.blesdk;

import java.util.UUID;

public class BleConfig {
    public static final long scanTimeout = 5 * 1000; // 扫描超时时间
    private int maxRetryCount = 3;    // 最大重试次数
    private int mtuSize = 512;        // MTU大小
    private boolean autoReconnect = true; // 自动重连

    /**
     * GAP
     */
    public static final UUID GAP_SERVICE_UUID = UUID.fromString("00001800-0000-1000-8000-00805F9B34FB");
    public static final UUID GAP_CHAR_DEVICE_NAME_UUID = UUID.fromString("00002A00-0000-1000-8000-00805F9B34FB"); // Read,Write
    public static final UUID GAP_CHAR_APPEARANCE_UUID = UUID.fromString("00002A01-0000-1000-8000-00805F9B34FB"); // Read
    public static final UUID GAP_CHAR_PERIPHERAL_PREFERRED_CONNECTION_UUID = UUID.fromString("00002A04-0000-1000-8000-00805F9B34FB"); // Read
    /**
     * Device Information Service
     */
    public static final UUID DEVICE_INFO_SERVICE_UUID = UUID.fromString("0000180A-0000-1000-8000-00805F9B34FB");
    public static final UUID DIS_CHAR_MANUFACTURER_NAME = UUID.fromString("00002A29-0000-1000-8000-00805F9B34FB"); // all Read-only
    public static final UUID DIS_CHAR_MODEL_NUMBER = UUID.fromString("00002A24-0000-1000-8000-00805F9B34FB");
    public static final UUID DIS_CHAR_SERIAL_NUMBER = UUID.fromString("00002A25-0000-1000-8000-00805F9B34FB");
    public static final UUID DIS_CHAR_HARDWARE_REVISION = UUID.fromString("00002A27-0000-1000-8000-00805F9B34FB");
    public static final UUID DIS_CHAR_FIRMWARE_REVISION = UUID.fromString("00002A26-0000-1000-8000-00805F9B34FB");
    public static final UUID DIS_CHAR_SOFTWARE_REVISION = UUID.fromString("00002A28-0000-1000-8000-00805F9B34FB");
    /**
     * Generalized Payload Communications Service
     */
    public static final UUID GENERALIZED_PAYLOAD_COMMUNICATION_SERVICE_UUID = UUID.fromString("6E400001-B5A3-F393-E0A9-E50E24DCCA9E");
    public static final UUID GPCS_CHAR_NOTIFICATION_PAYLOAD_UUID = UUID.fromString("6E400002-B5A3-F393-E0A9-E50E24DCCA9E"); // WRITE,WRITE_NO_RESPONSE
    public static final UUID GPCS_CHAR_RESPONSE_PAYLOAD_UUID = UUID.fromString("6E400003-B5A3-F393-E0A9-E50E24DCCA9E"); // READ,NOTIFY
    /**
     * Settings Synchronization Service
     */
    public static final UUID SETTING_SYNCHRONIZATION_SERVICE_UUID = UUID.fromString("6E420002-B5A3-F393-E0A9-E50E24DCCA9E");
    public static final UUID SSS_CHAR_SETTING_PAYLOAD_UUID = UUID.fromString("6E420002-B5A3-F393-E0A9-E50E24DCCA9E"); // READ,WRITE
    public static final UUID SSS_CHAR_SETTING_STATUS_UUID = UUID.fromString("6E420003-B5A3-F393-E0A9-E50E24DCCA9E"); // NOTIFY
    /**
     * File Transfer Service
     */
    public static final UUID FILE_TRANSFER_SERVICE_UUID = UUID.fromString("6E430001-B5A3-F393-E0A9-E50E24DCCA9E");
    public static final UUID FTS_CHAR_FILE_METADATA_UUID = UUID.fromString("6E430002-B5A3-F393-E0A9-E50E24DCCA9E"); // READ,WRITE
    public static final UUID FTS_CHAR_FILE_DATA_UUID = UUID.fromString("6E430003-B5A3-F393-E0A9-E50E24DCCA9E"); // WRITE,NOTIFY
    public static final UUID FTS_CHAR_TRANSFER_CONTROL_UUID = UUID.fromString("6E430004-B5A3-F393-E0A9-E50E24DCCA9E"); // WRITE
    public static final UUID FTS_CHAR_TRANSFER_STATUS_UUID = UUID.fromString("6E430005-B5A3-F393-E0A9-E50E24DCCA9E"); // NOTIFY
    /**
     * WiFi Control Service
     */
    public static final UUID WIFI_CONTROL_SERVICE_UUID = UUID.fromString("7A430001-B5A3-F393-E0A9-E50E24DCCA9E");
    public static final UUID WCS_CHAR_WIFI_COMMAND_UUID = UUID.fromString("7A430002-B5A3-F393-E0A9-E50E24DCCA9E"); // WRITE
    public static final UUID WCS_CHAR_WIFI_STATUS_UUID = UUID.fromString("7A430003-B5A3-F393-E0A9-E50E24DCCA9E"); // NOTIFY
    public static final UUID WCS_CHAR_WIFI_CREDENTIALS_UUID = UUID.fromString("7A430004-B5A3-F393-E0A9-E50E24DCCA9E"); // READ,NOTIFY
    public static final UUID WCS_CHAR_CONNECTION_INFO_UUID = UUID.fromString("7A430005-B5A3-F393-E0A9-E50E24DCCA9E"); // READ,NOTIFY
    /**
     * Diagnostics Service
     */
    public static final UUID DIAGNOSTICS_SERVICE_UUID = UUID.fromString("6E440001-B5A3-F393-E0A9-E50E24DCCA9E");
    public static final UUID DS_CHAR_SELF_TEST_COMMAND_UUID = UUID.fromString("6E440002-B5A3-F393-E0A9-E50E24DCCA9E"); // WRITE
    public static final UUID DS_SELF_TEST_COMMAND_DESCRIPTOR_SPEAKER_UUID = UUID.fromString("00000001-0000-1000-8000-00805F9B34FB");
    public static final UUID DS_SELF_TEST_COMMAND_DESCRIPTOR_MIC_UUID = UUID.fromString("00000002-0000-1000-8000-00805F9B34FB");
    public static final UUID DS_SELF_TEST_COMMAND_DESCRIPTOR_CAMERA_UUID = UUID.fromString("00000003-0000-1000-8000-00805F9B34FB");
    public static final UUID DS_SELF_TEST_COMMAND_DESCRIPTOR_DISPLAY_UUID = UUID.fromString("00000004-0000-1000-8000-00805F9B34FB");
    public static final UUID DS_SELF_TEST_COMMAND_DESCRIPTOR_TP_UUID = UUID.fromString("00000005-0000-1000-8000-00805F9B34FB");
    public static final UUID DS_SELF_TEST_COMMAND_DESCRIPTOR_BUTTON_UUID = UUID.fromString("00000006-0000-1000-8000-00805F9B34FB");
    public static final UUID DS_SELF_TEST_COMMAND_DESCRIPTOR_BATTERY_UUID = UUID.fromString("00000007-0000-1000-8000-00805F9B34FB");
    public static final UUID DS_SELF_TEST_COMMAND_DESCRIPTOR_BLUETOOTH_UUID = UUID.fromString("00000008-0000-1000-8000-00805F9B34FB");
    public static final UUID DS_CHAR_SELF_TEST_RESULT_UUID = UUID.fromString("6E440003-B5A3-F393-E0A9-E50E24DCCA9E"); // READ,NOTIFY
    /**
     * ADB
     */
    public static final UUID ADB_SERVICE_UUID = UUID.fromString("6E450001-B5A3-F393-E0A9-E50E24DCCA9E");
    public static final UUID ADB_AUTHORIZATION_INSTRUCTION_UUID = UUID.fromString("6E450002-B5A3-F393-E0A9-E50E24DCCA9E"); // WRITE
    public static final UUID ADB_AUTHORIZATION_STATUS_UUID = UUID.fromString("6E450003-B5A3-F393-E0A9-E50E24DCCA9E"); // READ,NOTIFY

    public static final UUID UUID_GAP_Service = UUID.fromString("0000180B-0000-1000-8000-00805F9B34FB");
    public static final UUID UUID_Char_Write_Device_Name = UUID.fromString("00002A30-0000-1000-8000-00805F9B34FB");

    /**
     * CS
     */
    public static final UUID GATT_DEVICE_CUSTOM_UUID = UUID.fromString("0000180A-0000-1000-8000-00805F9B34FB");
    public static final UUID RX_CHAR_UUID = UUID.fromString("00002A01-0000-1000-8000-00805F9B34FB");
    public static final UUID TX_CHAR_UUID = UUID.fromString("00002A00-0000-1000-8000-00805F9B34FB");

    /**
     * vitrue
     */
    public static final UUID VITRUE_SERVICE_UUID = UUID.fromString("00008080-0000-1000-8000-00805f9b34bf");
    public static final UUID WRITE_NO_RESPONSE_CHAR_UUID = UUID.fromString("00001010-0000-1000-8000-00805f9b34fb");
    public static final UUID NOTIFY_CHAR_UUID = UUID.fromString("00001011-0000-1000-8000-00805f9b34f");


    public int getMaxRetryCount() {
        return maxRetryCount;
    }

    public void setMaxRetryCount(int maxRetryCount) {
        this.maxRetryCount = maxRetryCount;
    }

    public int getMtuSize() {
        return mtuSize;
    }

    public void setMtuSize(int mtuSize) {
        this.mtuSize = mtuSize;
    }

    public boolean isAutoReconnect() {
        return autoReconnect;
    }

    public void setAutoReconnect(boolean autoReconnect) {
        this.autoReconnect = autoReconnect;
    }
}
