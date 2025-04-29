package com.ruhlasmart.util;

import com.ruhlasmart.bean.ParameterBean;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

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
                for (int i=0;i< buffer.length;i++){
                    bytes[i] = buffer[buffer.length-1-i];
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
    public static StringWriter printError(Exception e){
        StringWriter sw = new StringWriter();
        PrintWriter printWriter = new PrintWriter(sw);
        e.printStackTrace(printWriter);
        return sw;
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
}
