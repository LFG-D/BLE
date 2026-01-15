package com.xros.blesdk.spp;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 经典蓝牙连接管理器
 */
public class ClassicBluetoothConnector {
    private static final String TAG = "ClassicBluetoothConnector";
    private static final int CONNECTION_TIMEOUT = 10000; // 连接超时10秒

    private BluetoothSocket bluetoothSocket;
    private BluetoothDevice connectedDevice;
    private SppConnectionCallback connectionCallback;
    private ConnectionThread connectionThread;
    private DataTransferThread dataTransferThread;
    private Handler mainHandler;
    private ExecutorService executorService;

    // 连接状态
    public enum ConnectionState {
        DISCONNECTED,
        CONNECTING,
        CONNECTED
    }

    private ConnectionState currentState = ConnectionState.DISCONNECTED;

    public ClassicBluetoothConnector() {
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.executorService = Executors.newSingleThreadExecutor();
    }

    /**
     * 连接设备
     */
    @SuppressLint("MissingPermission")
    public void connect(BluetoothDevice device, SppConnectionCallback callback) {
        if (currentState == ConnectionState.CONNECTED ||
                currentState == ConnectionState.CONNECTING) {
            Log.w(TAG, "Already connected or connecting, ignoring connect request");
            return;
        }

        this.connectionCallback = callback;
        this.connectedDevice = device;

        // 更新状态
        setConnectionState(ConnectionState.CONNECTING);

        // 通知正在连接
        notifyConnecting();

        // 开始连接线程
        connectionThread = new ConnectionThread(device);
        connectionThread.start();
    }

    /**
     * 断开连接
     */
    public void disconnect() {
        Log.d(TAG, "Disconnecting from device");

        // 停止连接线程
        if (connectionThread != null) {
            connectionThread.cancel();
            connectionThread = null;
        }

        // 停止数据传输线程
        if (dataTransferThread != null) {
            dataTransferThread.cancel();
            dataTransferThread = null;
        }

        // 关闭Socket
        if (bluetoothSocket != null) {
            try {
                bluetoothSocket.close();
            } catch (IOException e) {
                Log.e(TAG, "Error closing bluetooth socket: " + e.getMessage());
            }
            bluetoothSocket = null;
        }

        // 更新状态
        setConnectionState(ConnectionState.DISCONNECTED);

        // 通知连接断开
        notifyDisconnected();

        connectedDevice = null;
    }

    /**
     * 发送数据
     */
    public boolean sendData(byte[] data) {
        if (currentState != ConnectionState.CONNECTED || dataTransferThread == null) {
            Log.w(TAG, "Not connected, cannot send data");
            return false;
        }

        return dataTransferThread.write(data);
    }

    /**
     * 获取连接状态
     */
    public ConnectionState getConnectionState() {
        return currentState;
    }

    /**
     * 是否已连接
     */
    public boolean isConnected() {
        return currentState == ConnectionState.CONNECTED;
    }

    /**
     * 获取连接的设备
     */
    public BluetoothDevice getConnectedDevice() {
        return connectedDevice;
    }

    /**
     * 设置连接状态
     */
    private void setConnectionState(ConnectionState state) {
        this.currentState = state;
        Log.d(TAG, "Connection state changed to: " + state);
    }

    /**
     * 连接线程
     */
    private class ConnectionThread extends Thread {
        private final BluetoothDevice device;
        private boolean isCancelled = false;

        public ConnectionThread(BluetoothDevice device) {
            this.device = device;
            setName("BluetoothConnectionThread");
        }

        @SuppressLint("MissingPermission")
        @Override
        public void run() {
            Log.d(TAG, "Connection thread started for device: " + device.getName());

            BluetoothSocket tmpSocket = null;

            try {
                // 创建RFCOMM Socket
                tmpSocket = device.createRfcommSocketToServiceRecord(ClassicBluetoothScanner.SPP_UUID);

                // 取消设备发现以加快连接速度
                BluetoothAdapter.getDefaultAdapter().cancelDiscovery();

                // 连接Socket（带超时处理）
                if (!isCancelled) {
                    tmpSocket.connect();
                }

            } catch (IOException connectException) {
                Log.e(TAG, "Failed to connect: " + connectException.getMessage());

                // 尝试回退方法
                try {
                    tmpSocket = (BluetoothSocket) device.getClass()
                            .getMethod("createRfcommSocket", int.class)
                            .invoke(device, 1);

                    if (!isCancelled) {
                        tmpSocket.connect();
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Fallback connection also failed: " + e.getMessage());

                    // 关闭Socket
                    try {
                        if (tmpSocket != null) {
                            tmpSocket.close();
                        }
                    } catch (IOException closeException) {
                        Log.e(TAG, "Error closing socket: " + closeException.getMessage());
                    }

                    // 连接失败
                    if (!isCancelled) {
                        notifyConnectionFailed("Connection failed: " + e.getMessage());
                        disconnect();
                    }
                    return;
                }
            }

            // 检查是否被取消
            if (isCancelled) {
                try {
                    if (tmpSocket != null) {
                        tmpSocket.close();
                    }
                } catch (IOException e) {
                    Log.e(TAG, "Error closing socket after cancellation: " + e.getMessage());
                }
                return;
            }

            // 连接成功
            bluetoothSocket = tmpSocket;
            Log.d(TAG, "Connected to device: " + device.getName());

            // 更新状态
            setConnectionState(ConnectionState.CONNECTED);

            // 通知连接成功
            notifyConnected();

            // 启动数据传输线程
            dataTransferThread = new DataTransferThread(bluetoothSocket);
            dataTransferThread.start();
        }

        /**
         * 取消连接
         */
        public void cancel() {
            isCancelled = true;
            interrupt();

            // 尝试关闭Socket
            try {
                if (bluetoothSocket != null) {
                    bluetoothSocket.close();
                }
            } catch (IOException e) {
                Log.e(TAG, "Error closing socket in cancel: " + e.getMessage());
            }
        }
    }

    /**
     * 数据传输线程
     */
    private class DataTransferThread extends Thread {
        private final BluetoothSocket socket;
        private final InputStream inputStream;
        private final OutputStream outputStream;
        private boolean isRunning = true;

        public DataTransferThread(BluetoothSocket socket) {
            this.socket = socket;
            InputStream tmpIn = null;
            OutputStream tmpOut = null;

            try {
                tmpIn = socket.getInputStream();
                tmpOut = socket.getOutputStream();
            } catch (IOException e) {
                Log.e(TAG, "Error getting streams: " + e.getMessage());
            }

            inputStream = tmpIn;
            outputStream = tmpOut;
            setName("BluetoothDataTransferThread");
        }

        @Override
        public void run() {
            Log.d(TAG, "Data transfer thread started");

            byte[] buffer = new byte[1024];
            int bytes;

            // 持续监听输入流
            while (isRunning) {
                try {
                    // 读取数据
                    bytes = inputStream.read(buffer);
                    if (bytes > 0) {
                        // 复制接收到的数据
                        byte[] receivedData = new byte[bytes];
                        System.arraycopy(buffer, 0, receivedData, 0, bytes);

                        // 通知接收到数据
                        notifyDataReceived(receivedData);

                        Log.d(TAG, "Received " + bytes + " bytes");
                    }
                } catch (IOException e) {
                    if (isRunning) {
                        Log.e(TAG, "Error reading from input stream: " + e.getMessage());
                        break;
                    }
                }
            }

            Log.d(TAG, "Data transfer thread ended");
        }

        /**
         * 写入数据
         */
        public boolean write(byte[] data) {
            if (outputStream == null || !isRunning) {
                return false;
            }

            try {
                outputStream.write(data);
                outputStream.flush();

                // 通知数据发送成功
                notifyDataSent(data);

                Log.d(TAG, "Sent " + data.length + " bytes");
                return true;
            } catch (IOException e) {
                Log.e(TAG, "Error writing to output stream: " + e.getMessage());

                // 通知数据发送失败
                notifyDataSendFailed(data, e.getMessage());

                return false;
            }
        }

        /**
         * 取消数据传输
         */
        public void cancel() {
            isRunning = false;
            interrupt();

            // 关闭流
            try {
                if (inputStream != null) {
                    inputStream.close();
                }
                if (outputStream != null) {
                    outputStream.close();
                }
            } catch (IOException e) {
                Log.e(TAG, "Error closing streams: " + e.getMessage());
            }
        }
    }

    /**
     * 通知正在连接
     */
    private void notifyConnecting() {
        if (connectionCallback != null) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        connectionCallback.onConnecting();
                    } catch (Exception e) {
                        Log.e(TAG, "Error in onConnecting callback: " + e.getMessage());
                    }
                }
            });
        }
    }

    /**
     * 通知连接成功
     */
    private void notifyConnected() {
        if (connectionCallback != null) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        connectionCallback.onConnected();
                    } catch (Exception e) {
                        Log.e(TAG, "Error in onConnected callback: " + e.getMessage());
                    }
                }
            });
        }
    }

    /**
     * 通知连接断开
     */
    private void notifyDisconnected() {
        if (connectionCallback != null) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        connectionCallback.onDisconnected();
                    } catch (Exception e) {
                        Log.e(TAG, "Error in onDisconnected callback: " + e.getMessage());
                    }
                }
            });
        }
    }

    /**
     * 通知连接失败
     */
    private void notifyConnectionFailed(final String errorMessage) {
        Log.e(TAG, "Connection failed: " + errorMessage);

        if (connectionCallback != null) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        connectionCallback.onConnectionFailed(errorMessage);
                    } catch (Exception e) {
                        Log.e(TAG, "Error in onConnectionFailed callback: " + e.getMessage());
                    }
                }
            });
        }
    }

    /**
     * 通知接收到数据
     */
    private void notifyDataReceived(final byte[] data) {
        if (connectionCallback != null) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        connectionCallback.onDataReceived(data);
                    } catch (Exception e) {
                        Log.e(TAG, "Error in onDataReceived callback: " + e.getMessage());
                    }
                }
            });
        }
    }

    /**
     * 通知数据发送成功
     */
    private void notifyDataSent(final byte[] data) {
        if (connectionCallback != null) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        connectionCallback.onDataSent(data);
                    } catch (Exception e) {
                        Log.e(TAG, "Error in onDataSent callback: " + e.getMessage());
                    }
                }
            });
        }
    }

    /**
     * 通知数据发送失败
     */
    private void notifyDataSendFailed(final byte[] data, final String errorMessage) {
        if (connectionCallback != null) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        connectionCallback.onDataSendFailed(data, errorMessage);
                    } catch (Exception e) {
                        Log.e(TAG, "Error in onDataSendFailed callback: " + e.getMessage());
                    }
                }
            });
        }
    }

    /**
     * 释放资源
     */
    public void release() {
        disconnect();
        connectionCallback = null;

        if (executorService != null) {
            executorService.shutdown();
            executorService = null;
        }
    }
}
