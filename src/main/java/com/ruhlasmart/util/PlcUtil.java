package com.ruhlasmart.util;

import com.alibaba.fastjson.JSONObject;
import com.ruhlasmart.bean.ParameterBean;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.milo.opcua.stack.core.types.builtin.ByteString;
import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
import org.eclipse.milo.opcua.stack.core.types.builtin.ExtensionObject;
import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.Charset;
import java.util.*;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：communcation
 * 类 名 称：PlcUtil
 * 创建时间：2022/8/10 13:47
 *
 * @author ：施凯
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * 施凯 2022/8/10 create
 */
@Slf4j
public class PlcUtil {

    /**
     * 类型转换
     * @param parameterBean
     * @param buffer
     * @return
     */
    public static Object typeConversion(ParameterBean parameterBean, byte[] buffer){
        Object obj = null;
        switch (Objects.requireNonNull(DataTypeEnum.getValues(parameterBean.getDataType()))){
            case Int8:
                obj = buffer[0] & 0xFF;
                break;
            case Int16:
            case Int32:
                obj = parameterBean.getIsBigEndian()==1?Utility.ByteArray2Int(buffer,true):Utility.ByteArray2Int(buffer,false);
                break;
            case Float:
                obj = Utility.ByteArray2FloatNoChange(buffer);
                break;
            case String:
                obj = new String(buffer, Charset.forName("GBK"));
                break;
            case Boolean:
                obj = Utility.byteToBoolean(buffer,parameterBean.getBitNumber());
                break;
            case ByteArray:
                obj = buffer;
                break;
            default:
                break;
        }
        return obj;
    }

    /**
     * opcUa类型转换
     * @param parameterBean
     * @param buffer
     * @return
     */
    public static Object opcUaTypeConversion(ParameterBean parameterBean, byte[] buffer){
        Object obj = null;
        switch (Objects.requireNonNull(DataTypeEnum.getValues(parameterBean.getDataType()))){
            case Int8:
                obj = buffer[0] & 0xFF;
                break;
            case Int16:
            case Int32:
                obj = parameterBean.getIsBigEndian()==1?Utility.ByteArray2Int(buffer,true):Utility.ByteArray2Int(buffer,false);
                break;
            case Float:
                obj = Utility.ByteArray2Float(buffer);
                break;
            case String:
                obj = new String(buffer);
                break;
            case Boolean:
                obj = Utility.byteToBoolean(buffer,parameterBean.getBitNumber());
                break;
            case ByteArray:
                obj = buffer;
                break;
            default:
                break;
        }
        return obj;
    }

    public static Object melsecTypeConversion(ParameterBean parameterBean, byte[] buffer){
        Object obj = null;
        switch (Objects.requireNonNull(DataTypeEnum.getValues(parameterBean.getDataType()))){
            case Int8:
                obj = buffer[0] & 0xFF;
                break;
            case Int16:
                obj = parameterBean.getIsBigEndian()==1?Utility.ByteArray2IntSymbol16(buffer,true):Utility.ByteArray2IntSymbol16(buffer,false);
                break;
            case Int32:
                obj = parameterBean.getIsBigEndian()==1?Utility.ByteArray2IntSymbol32(buffer,true):Utility.ByteArray2IntSymbol32(buffer,false);
                break;
            case Float:
                byte[] bytes = new byte[4];
                System.arraycopy(buffer, 0, bytes, 0, buffer.length);
                if (Objects.equals(parameterBean.getIsBigEndian(),1)){
                    for (int i=0;i< buffer.length;i++){
                        bytes[i] = buffer[buffer.length-1-i];
                    }
                }
                obj = Utility.ByteArray2FloatNoChange(bytes);
                break;
            case String:
                obj = new String(buffer);
                break;
            case Boolean:
                obj = Utility.byteToBoolean(buffer,parameterBean.getBitNumber());
                break;
            case ByteArray:
                obj = buffer;
                break;
            default:
                break;
        }
        return obj;
    }


    /**
     * modbus类型转换
     * @param parameterBean
     * @param buffer
     * @return
     */
    public static Object modbusTypeConversion(ParameterBean parameterBean, byte[] buffer, int strLength){
        Object obj = null;
        switch (Objects.requireNonNull(DataTypeEnum.getValues(parameterBean.getDataType()))){
            case Int8:
            case Int16:
                obj = Utility.ByteArray2Int(buffer,true);
                break;
            case Int32:
                buffer = Utility.isBigEnding(buffer,true);
                obj = Utility.ByteArray2Int(buffer,false);
                break;
            case Float:
                buffer = Utility.isBigEnding(buffer,true);
                buffer = Utility.isBigEndingByte(buffer,true);
                obj = Utility.ByteArray2FloatNoChange(buffer);
                break;
            case String:
                buffer = Utility.isBigEnding(buffer,true);
                buffer = Arrays.copyOfRange(buffer, 0, strLength);
                obj = new String(buffer);
                break;
            case Boolean:
                obj = Utility.modbusByteToBoolean(buffer);
                break;
            default:
                break;
        }
        return obj;
    }

    /**
     * 输出Exception错误
     * @param e
     * @return
     */
//    public static StringWriter printError(Exception e){
//        StringWriter sw = new StringWriter();
//        PrintWriter printWriter = new PrintWriter(sw);
//        e.printStackTrace(printWriter);
//        return sw;
//    }
    public static String printError(Exception e) {
        StackTraceElement stackTraceElement;
        StringWriter sw = new StringWriter();
        e.printStackTrace(new PrintWriter(sw));
        String errorMessage = sw.toString();
        if (e.getStackTrace().length > 0) {
            stackTraceElement = e.getStackTrace()[0];
            errorMessage = String.format("\nFile========== %s\nLine========== %d\nMethod========== %s\n程序异常栈信息========== %s",
                    stackTraceElement.getFileName(),
                    stackTraceElement.getLineNumber(),
                    stackTraceElement.getMethodName(),
                    sw
            );
        }
        log.error(errorMessage);
        return errorMessage;
    }

    /**
     * opcua 根据数据类型转换
     * @param parameterBean
     * @return
     */
    public static Object setValue(ParameterBean parameterBean) {
        Object obj = null;
        switch (Objects.requireNonNull(DataTypeEnum.getValues(parameterBean.getDataType()))){
            case Int16:
                obj = Short.parseShort(parameterBean.getValue().toString());
                break;
            case Int32:
                obj = Integer.parseInt(parameterBean.getValue().toString());
                break;
            case Float:
                obj = Float.parseFloat(parameterBean.getValue().toString());
                break;
            case String:
                obj = parameterBean.getValue();
                break;
            case Boolean:
                if (Objects.equals(String.valueOf(parameterBean.getValue()),"1")){
                    obj = true;
                }else {
                    obj = false;
                }
                break;
            case Double:
                obj = Double.parseDouble(parameterBean.getValue().toString());
            default:
                break;
        }
        return obj;
    }

    public static <T> List<List<T>> splistList(List<T> list, int subNum) {
        List<List<T>> tNewList = new ArrayList<List<T>>();
        List<T> subList = new ArrayList<>(subNum);
        for (int i=0;i<list.size();i++){
            if (subList.size() >= subNum){
                tNewList.add(subList);
                subList = new ArrayList<>(subNum);
            }
            subList.add(list.get(i));
        }
        if (subList.size() > 0) {
            tNewList.add(subList);
        }
        return tNewList;
    }

    /**
     * 解析opcua标签结果
     * @param parameterBean
     * @param dataValue
     * @return
     */
    public static Object setOpcUaValue(ParameterBean parameterBean, DataValue dataValue) {
        Object value;
        switch (Objects.requireNonNull(DataTypeEnum.getValues(parameterBean.getDataType()))){
            case Int:
            case UInt:
            case Int8:
            case UInt8:
            case Int16:
            case UInt16:
            case Int32:
            case UInt32:
                value = Integer.parseInt(dataValue.getValue().getValue().toString());
                break;
            case Float:
                value = Float.valueOf(dataValue.getValue().getValue().toString());
                break;
            case Double:
                value = Double.valueOf(dataValue.getValue().getValue().toString());
                break;
            case BooleanArray:
                Boolean[] booleanList = (Boolean[]) dataValue.getValue().getValue();
                boolean data = booleanList[parameterBean.getSingleSort()];
                if (data){
                    value = 1;
                }else {
                    value = 0;
                }
                break;
            case IntegerArray:
                Integer[] integerList = (Integer[]) dataValue.getValue().getValue();
                value = integerList[parameterBean.getSingleSort()];
                break;
            case FloatArray:
                Float[] floatList = (Float[]) dataValue.getValue().getValue();
                value = floatList[parameterBean.getSingleSort()];
                break;
            case DoubleArray:
                Double[] doubleList = (Double[]) dataValue.getValue().getValue();
                value = doubleList[parameterBean.getSingleSort()];
                break;
            case ShortArray:
                Short[] shortList = (Short[]) dataValue.getValue().getValue();
                value = shortList[parameterBean.getSingleSort()];
                break;
            case Boolean:
                boolean bool = Boolean.parseBoolean(dataValue.getValue().getValue().toString());
                if (bool){
                    value = 1;
                }else {
                    value = 0;
                }
                break;
            default:
                value = String.valueOf(dataValue.getValue().getValue()).replaceAll("\u0000","").trim();
                break;
        }
        return value;
    }

    public static void readPlc(JSONObject resultMap, Map<String, Object> errorMap, StringBuilder sb, List<ParameterBean> parameterBeanList, NodeId structNodeId, ExtensionObject value) {
        ByteString body = (ByteString) value.getBody();
        byte[] bytes = body.bytes();
        Integer isArraySort = null;
        // 遍历参数列表 将返回的结构体的值与参数列表对应
        for (ParameterBean parameterBean : parameterBeanList) {
            if (null == bytes || bytes.length == 0) {
                errorMap.put(String.valueOf(structNodeId.getIdentifier()), "byte数组为空");
                sb.append("read nodeId error: ").append(structNodeId.getIdentifier()).append("byte数组为空").append("\t");
                break;
            }
            if (!Objects.equals(isArraySort, parameterBean.getIsArraySort()) && parameterBean.getIsArraySort() != null) {
                bytes = Arrays.copyOfRange(bytes, 4, bytes.length);
            }
            isArraySort = parameterBean.getIsArraySort();
            // 解析byte数组
            try {
                bytes = bytesToObj(resultMap, bytes, parameterBean);
            } catch (Exception e) {
                log.error("readPlc error", e);
                if (e instanceof ArrayIndexOutOfBoundsException) {
                    errorMap.put(String.valueOf(structNodeId.getIdentifier()), "解析数组越界");
                } else {
                    errorMap.put(String.valueOf(structNodeId.getIdentifier()), "数组解析失败" + e.getMessage());
                }
            }
        }
    }


    /**
     * 方法描述: opcuabyte转对应类型
     * 创建时间: 2022/11/23 11:34
     * @author: jinchf
     * 修改历史: Who When What ---------- ------------- -----------------------------------
     *
     * @param resultMap
     * @param bytes
     * @param parameterBean
     * @return byte[]
     */
    private static byte[] bytesToObj(JSONObject resultMap, byte[] bytes, ParameterBean parameterBean) {
        switch (Objects.requireNonNull(DataTypeEnum.getValues(parameterBean.getDataType()))){
            case Int8:
                // int 读2位
                byte[] int8Byte = Arrays.copyOfRange(bytes, 0, 1);
                // 解析int
                ParameterBean parameterBeanInt8 = new ParameterBean();
                parameterBeanInt8.setDataType(DataTypeEnum.Int8.getValue());
                parameterBeanInt8.setIsBigEndian(parameterBean.getIsBigEndian());
                resultMap.put(parameterBean.getName(), Integer.parseInt(PlcUtil.typeConversion(parameterBeanInt8,int8Byte).toString()));
                if (1 < bytes.length){
                    bytes = Arrays.copyOfRange(bytes, 1, bytes.length);
                }
                break;
            case Int16:
                // int 读2位
                byte[] int16Byte = Arrays.copyOfRange(bytes, 0, 2);
                // 解析int
                ParameterBean parameterBeanInt16 = new ParameterBean();
                parameterBeanInt16.setDataType(DataTypeEnum.Int16.getValue());
                parameterBeanInt16.setIsBigEndian(parameterBean.getIsBigEndian());
                resultMap.put(parameterBean.getName(), Integer.parseInt(PlcUtil.opcUaTypeConversion(parameterBeanInt16,int16Byte).toString()));
                if (2 < bytes.length){
                    bytes = Arrays.copyOfRange(bytes, 2, bytes.length);
                }
                break;
            case Int32:
                // dint 读4位
                byte[] int32Byte = Arrays.copyOfRange(bytes, 0, 4);
                // 解析dint
                ParameterBean parameterBeanInt32 = new ParameterBean();
                parameterBeanInt32.setDataType(DataTypeEnum.Int32.getValue());
                parameterBeanInt32.setIsBigEndian(parameterBean.getIsBigEndian());
                resultMap.put(parameterBean.getName(), Integer.parseInt(PlcUtil.opcUaTypeConversion(parameterBeanInt32,int32Byte).toString()));
                if (4 <  bytes.length){
                    bytes = Arrays.copyOfRange(bytes, 4, bytes.length);
                }
                break;
            case Float:
            case Double:
                // float 读4位
                byte[] floatByte = Arrays.copyOfRange(bytes, 0, 4);
                // 解析float
                ParameterBean length = new ParameterBean();
                length.setDataType(DataTypeEnum.Float.getValue());
                resultMap.put(parameterBean.getName(), Float.parseFloat(PlcUtil.opcUaTypeConversion(length,floatByte).toString()));
                if (4 <  bytes.length){
                    bytes = Arrays.copyOfRange(bytes, 4, bytes.length);
                }
                break;
            case String:
                // 如果是String 按顺序读4位 拿实际长度   根据实际长度 再往后拿几位 转string
                byte[] strLengthByte = Arrays.copyOfRange(bytes, 0, 4);
                // 解析字符串长度
                int strLength = (strLengthByte[0] & 0xFF) | (strLengthByte[1] & 0xFF) | (strLengthByte[2] & 0xFF)| (strLengthByte[3] & 0xFF);
                bytes = Arrays.copyOfRange(bytes, 4, bytes.length);
                if (0 != strLength){
                    // 截取对应长度转为string
                    byte[] strByte = Arrays.copyOfRange(bytes, 0, strLength);
                    // 截取前后空格
                    resultMap.put(parameterBean.getName(), new String(strByte).replaceAll("\u0000","").trim());
                }else {
                    resultMap.put(parameterBean.getName(), "");
                }
                if (strLength < bytes.length){
                    bytes = Arrays.copyOfRange(bytes, strLength, bytes.length);
                }
                break;
            case Boolean:
                // 如果是布尔类型 按顺序 读1位
                Integer b = Integer.parseInt(String.valueOf(bytes[0]));
                resultMap.put(parameterBean.getName(), b);
                // 截取剩下的
                if (1 < bytes.length){
                    bytes = Arrays.copyOfRange(bytes, 1, bytes.length);
                }
                break;
            default:
                break;
        }
        return bytes;
    }
}
