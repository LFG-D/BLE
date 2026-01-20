package com.xros.bledemo;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.xros.blesdk.BleDevice;

import java.util.List;

/**
 * 设备列表适配器
 */
public class DeviceListAdapter extends ArrayAdapter<BleDevice> {
    private Context context;
    private List<BleDevice> devices;
    private int selectedPosition = -1;

    public DeviceListAdapter(Context context, List<BleDevice> devices) {
        super(context, R.layout.device_list_item, devices);
        this.context = context;
        this.devices = devices;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        DeviceListAdapter.ViewHolder holder;

        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.device_list_item, parent, false);
            holder = new DeviceListAdapter.ViewHolder();
            holder.deviceName = convertView.findViewById(R.id.tv_device_name);
            holder.deviceAddress = convertView.findViewById(R.id.tv_device_address);
            holder.rssi = convertView.findViewById(R.id.tv_rssi);
            convertView.setTag(holder);
        } else {
            holder = (DeviceListAdapter.ViewHolder) convertView.getTag();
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
