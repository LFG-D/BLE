package com.xros.bledemo;

public class HexUtil {

    private static final char[] DIGITS_LOWER = {'0', '1', '2', '3', '4', '5',
            '6', '7', '8', '9', 'a', 'b', 'c', 'd', 'e', 'f'};

    private static final char[] DIGITS_UPPER = {'0', '1', '2', '3', '4', '5',
            '6', '7', '8', '9', 'A', 'B', 'C', 'D', 'E', 'F'};

    public static char[] encodeHex(byte[] data) {
        return encodeHex(data, true);
    }

    public static char[] encodeHex(byte[] data, boolean toLowerCase) {
        return encodeHex(data, toLowerCase ? DIGITS_LOWER : DIGITS_UPPER);
    }

    protected static char[] encodeHex(byte[] data, char[] toDigits) {
        if (data == null)
            return null;
        int l = data.length;
        char[] out = new char[l << 1];
        for (int i = 0, j = 0; i < l; i++) {
            out[j++] = toDigits[(0xF0 & data[i]) >>> 4];
            out[j++] = toDigits[0x0F & data[i]];
        }
        return out;
    }


    public static String encodeHexStr(byte[] data) {
        return encodeHexStr(data, true);
    }

    public static String encodeHexStr(byte[] data, boolean toLowerCase) {
        return encodeHexStr(data, toLowerCase ? DIGITS_LOWER : DIGITS_UPPER);
    }


    protected static String encodeHexStr(byte[] data, char[] toDigits) {
        return new String(encodeHex(data, toDigits));
    }

    public static String formatHexString(byte[] data) {
        return formatHexString(data, false);
    }

    public static String formatHexString(byte[] data, boolean addSpace) {
        if (data == null || data.length < 1)
            return null;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < data.length; i++) {
            String hex = Integer.toHexString(data[i] & 0xFF);
            if (hex.length() == 1) {
                hex = '0' + hex;
            }
            sb.append(hex);
            if (addSpace)
                sb.append(" ");
        }
        return sb.toString().trim();
    }

    public static byte[] decodeHex(char[] data) {
        int len = data.length;

        if ((len & 0x01) != 0) {
            throw new RuntimeException("Odd number of characters.");
        }

        byte[] out = new byte[len >> 1];

        // two characters form the hex value.
        for (int i = 0, j = 0; j < len; i++) {
            int f = toDigit(data[j], j) << 4;
            j++;
            f = f | toDigit(data[j], j);
            j++;
            out[i] = (byte) (f & 0xFF);
        }

        return out;
    }


    protected static int toDigit(char ch, int index) {
        int digit = Character.digit(ch, 16);
        if (digit == -1) {
            throw new RuntimeException("Illegal hexadecimal character " + ch
                    + " at index " + index);
        }
        return digit;
    }


    public static byte[] hexStringToBytes(String hexString) {
        if (hexString == null || hexString.equals("")) {
            return null;
        }
        hexString = hexString.trim();
        hexString = hexString.toUpperCase();
        int length = hexString.length() / 2;
        char[] hexChars = hexString.toCharArray();
        byte[] d = new byte[length];
        for (int i = 0; i < length; i++) {
            int pos = i * 2;
            d[i] = (byte) (charToByte(hexChars[pos]) << 4 | charToByte(hexChars[pos + 1]));
        }
        return d;
    }

    public static byte charToByte(char c) {
        return (byte) "0123456789ABCDEF".indexOf(c);
    }

    public static String extractData(byte[] data, int position) {
        return HexUtil.formatHexString(new byte[]{data[position]});
    }

    /**
     * 验证是否为有效的0x开头16进制格式
     */
    public static boolean isValidHexFormat(String input) {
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
    public static byte parseHexStringToByte(String hexString) throws NumberFormatException {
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

}
