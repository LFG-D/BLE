package com.xros.blesdk;

import java.util.Locale;

public class BleUtil {

    /**
     * byte数组转16进制字符串,无分隔符
     *
     * @param input byte数组
     * @param littleEndian 是不是小端序
     */
    public static String bytesToHexString(byte[] input, boolean littleEndian) {
        if (input == null || input.length == 0) {
            return "";
        }

        StringBuilder buf = new StringBuilder(input.length * 2);

        for (int i = 0; i < input.length; i++) {
            // 使用String的format方法进行转换
            if (!littleEndian) {
                buf.append(String.format("%02x", input[i] & 0xff));
            } else {
                buf.append(String.format("%02x", input[input.length - i - 1] & 0xff));
            }
        }

        return buf.toString().toUpperCase(Locale.getDefault());
    }

    public static byte[] copyByte(byte[] input, int srcPos, int length) {
        byte[] bytes = new byte[length];
        try {
            System.arraycopy(input, srcPos, bytes, 0, length);
        } catch (ArrayIndexOutOfBoundsException e) {
            if (srcPos < input.length) {
                return copyByte(input, srcPos, input.length - srcPos);
            } else {
                throw e;
            }
        }
        return bytes;
    }
}
