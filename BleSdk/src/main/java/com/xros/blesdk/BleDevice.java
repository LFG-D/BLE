package com.xros.blesdk;

import android.bluetooth.le.ScanResult;

public class BleDevice {
    private String name;
    private String address;
    private int rssi;
    private ScanResult scanResult;

    public BleDevice(String name, String address, int rssi, ScanResult scanResult) {
        this.name = name;
        this.address = address;
        this.rssi = rssi;
        this.scanResult = scanResult;
    }

    // Getters and Setters
    public String getName() {
        return name != null ? name : "未知设备";
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public int getRssi() {
        return rssi;
    }

    public void setRssi(int rssi) {
        this.rssi = rssi;
    }

    public ScanResult getScanResult() {
        return scanResult;
    }

    public void setScanResult(ScanResult scanResult) {
        this.scanResult = scanResult;
    }
}
