package com.ruhlasmart.util;

import lombok.extern.slf4j.Slf4j;

import java.nio.ByteBuffer;
import java.util.Arrays;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：pre-analyzer-event-line-mes
 * 类 名 称：Utility
 * 创建时间：2022/1/20 8:10 PM
 *
 * @author ：施凯
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * 施凯 2022/1/20 create
 */
@Slf4j
public class Utility {

    private static final byte[] BYTE_TRUE = new byte[]{0,1};


    private static final byte[] BYTE_FALSE = new byte[]{1,0};

    /**
     * 将byte[]转成boolean
     * @param ary
     * @return boolean
     */
    public static boolean byteArray2Boolean(byte[] ary) {
        byte[] data = new byte[4];
        int length = 4-ary.length;
        System.arraycopy(ary, 0, data, length, ary.length);
        int tmp = ByteBuffer.wrap(data, 0, 4).getInt();
        return tmp != 0;
    }

    /**
     * 将booleanInt转成byte[]
     * @param booleanInt
     * @return ary
     */
    public static byte[] booleanIntToByteArray(int booleanInt) {
        if (booleanInt == 1){
            return new byte[]{0,1};
        }else {
            return new byte[]{1,0};
        }
    }

    /**
     * modbus boolean转换
     * @param ary
     * @return
     */
    public static int modbusByteToBoolean(byte[] ary) {
        if (Arrays.equals(ary, BYTE_TRUE)){
            return 1;
        }else {
            return 0;
        }
    }


    /**
     * int转为byteArray
     * @param value
     * @param isBig
     * @return
     */
    public static byte[] intToByteArr(int value, boolean isBig) {
        return numberToByteArr(value, isBig, 4);
    }

    /**
     * 一个数值转为byte数组
     *
     * @param number 数值
     * @param isBig  是否大端模式
     * @param trim   长度 long=8, int=4, short=2
     * @return
     */
    public static byte[] numberToByteArr(Number number, boolean isBig, int trim) {
        if (number == null) {
            return null;
        }
        if (trim <= 0) {
            return null;
        }
        long value = number.longValue();
        byte[] arr = new byte[trim];
        for (int i = 0; i < trim; i++) {
            long val = value >> (i * 8);
            val &= 0xff;
            if (isBig) {
                arr[trim - i - 1] = (byte) val;
            } else {
                arr[i] = (byte) val;
            }
        }
        return arr;
    }


    /**
     * 将byte[]转成int
     * @param ary
     * @return int
     */
    public static int ByteArray2Int(byte[] ary,boolean big) {
        boolean isTrue = true;
        if (ary.length == 1){
            if (ary[0] < 0){
                isTrue = false;
            }else {
                isTrue = true;
            }
        }
        byte[] data;
        if (isTrue){
            data = new byte[4];
        }else {
            data  = new byte[4];
            data[0] = -1;
            data[1] = -1;
            data[2] = -1;
            data[3] = -1;
        }
        if (big){
            int length = 4-ary.length;
            for (int i=0;i<ary.length;i++){
                data[length+i] = ary[i];
            }
        }else {
            for (int i=0;i<ary.length;i++){
                data[3-i] = ary[i];
            }
        }
        return ByteBuffer.wrap(data, 0, 4).getInt();
    }

    /**
     * modbus高低位转换，获取字符串长度 如果为奇数则加1返回，偶数原样返回
     * @param ary
     * @param big
     * @return
     */
    public static int lengthDeal(byte[] ary,boolean big) {
        int length = ByteArray2Int(ary,big);
        return parityProcessing(length);
    }

    /**
     * 如果为奇数则加1返回，偶数原样返回
     * @param length
     * @return
     */
    public static int parityProcessing(int length){
        if (length % 2 == 0){
            return length;
        }else {
            return length + 1;
        }
    }

    /**
     * 将float转成byte[]
     * @param val
     * @return byte[]
     */
    public static byte[] Float2ByteArray(float val) {
        return ByteBuffer.allocate(4).putFloat(val).array();
    }


    /**
     * 将byte[]转成float
     * @param ary
     * @return float
     */
    public static float ByteArray2Float(byte[] ary) {
        byte[] bytes = new byte[4];
        for (int i =0;i<ary.length;i++){
            bytes[3-i] = ary[i];
        }
        return ByteBuffer.wrap(bytes).getFloat();
    }

    public static int ByteArray2IntSymbol16(byte[] ary,boolean big) {
        boolean isTrue = true;
        if (ary.length == 1){
            if (ary[0] < 0){
                isTrue = false;
            }else {
                isTrue = true;
            }
        }
        byte[] data;
        if (isTrue){
            data = new byte[2];
        }else {
            data  = new byte[2];
            data[0] = -1;
            data[1] = -1;
        }
        if (big){
            int length = 2-ary.length;
            for (int i=0;i<ary.length;i++){
                data[length+i] = ary[i];
            }
        }else {
            for (int i=0;i<ary.length;i++){
                data[1-i] = ary[i];
            }
        }
        return (int) ((data[0] << 8) | (data[1] & 0xFF));
    }

    /**
     * 将byte[]转成int 32位有符号
     * @param ary
     * @return int
     */
    public static int ByteArray2IntSymbol32(byte[] ary,boolean big) {
        boolean isTrue = true;
        if (ary.length == 1){
            if (ary[0] < 0){
                isTrue = false;
            }else {
                isTrue = true;
            }
        }
        byte[] data;
        if (isTrue){
            data = new byte[4];
        }else {
            data  = new byte[4];
            data[0] = -1;
            data[1] = -1;
            data[2] = -1;
            data[3] = -1;
        }
        if (big){
            int length = 4-ary.length;
            for (int i=0;i<ary.length;i++){
                data[length+i] = ary[i];
            }
        }else {
            for (int i=0;i<ary.length;i++){
                data[3-i] = ary[i];
            }
        }
        return (int) (( (data[0] & 0xFF) << 24) | ((data[1] & 0xFF) << 16) | ((data[2] & 0xFF) << 8) | (data[3] & 0xFF));
    }



    /**
     * 将byte[]转成float 不高地位转换
     * @param ary
     * @return float
     */
    public static float ByteArray2FloatNoChange(byte[] ary) {
        return ByteBuffer.wrap(ary).getFloat();
    }

    /**
     * boolean类型，byte转int
     * @param buffer
     * @param bitNumber
     * @return
     */
    public static Integer byteToBoolean(byte[] buffer,int bitNumber){
        int val = buffer[0];
        String str = Integer.toBinaryString(val);
        str = addZeroForNum(str,8);
        str = str.substring(str.length()-8);
        String[] strs = str.split("");
        return Integer.parseInt(strs[7-bitNumber]);
    }

    /**
     * 数组翻转
     * @param array
     */
    public static void reverseArray(String[] array) {
        int n = array.length;
        for (int i = 0; i < n / 2; i++) {
            String temp = array[i];
            array[i] = array[n - 1 - i];
            array[n - 1 - i] = temp;
        }
    }


    /**
     * 字符串前面补0
     * @param str
     * @param strLength
     * @return
     */
    public static String addZeroForNum(String str, int strLength) {
        int strLen = str.length();
        if (strLen < strLength) {
            while (strLen < strLength) {
                StringBuffer sb = new StringBuffer();
                //右补0
                sb.append("0").append(str);
                str = sb.toString();
                strLen = str.length();
            }
        }
        return str;
    }

    /**
     * byte数组高低位互换
     * @param buffer
     * @param isBig
     * @return
     */
    public static byte[] isBigEndingByte(byte[] buffer,boolean isBig){
        if (!isBig){
            return buffer;
        }else {
            byte[] result = new byte[buffer.length];
            for (int i=0;i<buffer.length;i++){
                result[i] = buffer[buffer.length-1-i];
            }
            return result;
        }
    }

    /**
     * short的2位byte互换
     * @param buffer
     * @param isBig
     * @return
     */
    public static byte[] isBigEnding(byte[] buffer, boolean isBig){
        if (!isBig){
            return buffer;
        }else {
            int length = 0;
            if (buffer.length % 2 != 0){
                length = buffer.length + 1;
            }else {
                length = buffer.length;
            }
            byte[] result = new byte[length];
            for (int i=0;i<buffer.length;i++){
                if (i % 2 == 0){
                    result[i+1] = buffer[i];
                }else {
                    result[i-1] = buffer[i];
                }
            }
            return result;
        }
    }

    /**
     * 数组添加元素
     * @param arr
     * @param elements
     * @return
     */
    public static short[] addShort(short[] arr,short... elements){
        short[] tempArr = new short[arr.length + elements.length];
        System.arraycopy(arr,0,tempArr,0,arr.length);
        for (int i=0;i<elements.length;i++){
            tempArr[arr.length + i] = elements[i];
        }
        return tempArr;
    }

    /**
     * 数组添加元素
     * @param arr
     * @param elements
     * @return
     */
    public static String[] addString(String[] arr,String... elements){
        String[] tempArr = new String[arr.length + elements.length];
        System.arraycopy(arr,0,tempArr,0,arr.length);
        for (int i=0;i<elements.length;i++){
            tempArr[arr.length + i] = elements[i];
        }
        return tempArr;
    }
}
