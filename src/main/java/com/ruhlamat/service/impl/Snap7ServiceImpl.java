package com.ruhlamat.service.impl;

import HslCommunication.Core.Types.OperateResult;
import HslCommunication.Core.Types.OperateResultExOne;
import HslCommunication.Profinet.Siemens.SiemensPLCS;
import HslCommunication.Profinet.Siemens.SiemensS7Net;
import com.ruhlamat.bean.*;
import com.ruhlamat.service.PlcService;
import com.ruhlamat.util.DataTypeEnum;
import com.ruhlamat.util.PlcServiceCodeEnum;
import com.ruhlamat.util.PlcUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：communcation
 * 类 名 称：Snap7Service
 * 创建时间：2022/8/10 13:13
 *
 * @author ：施凯
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * 施凯 2022/8/10 create
 */
@Service
@Slf4j
public class Snap7ServiceImpl implements PlcService {

    /**
     * 连接plc
     * @param plcBean
     * @return
     */
    @Override
    public ClientReturnBean connectionPlc(PlcBean plcBean){
        ClientReturnBean clientReturnBean = new ClientReturnBean();
        SiemensS7Net siemensS7Net = new SiemensS7Net(SiemensPLCS.S1500);
        siemensS7Net.setIpAddress(plcBean.getIp());
        siemensS7Net.setSlot(plcBean.getSlot());
        siemensS7Net.setRack(plcBean.getRack());
        clientReturnBean.setIsConnected(true);
        try {
            OperateResult result = siemensS7Net.ConnectServer();
            if (!result.IsSuccess){
                clientReturnBean.setIsConnected(false);
                log.error("ip:"+plcBean.getIp()+"；端口:"+plcBean.getPort()+":"+result.ToMessageShowString());
            }
        }catch (Exception e){
            e.printStackTrace();
            clientReturnBean.setIsConnected(false);
        }
        clientReturnBean.setObject(siemensS7Net);
        return clientReturnBean;
    }

    /**
     * 重连plc
     * @param siemensS7Net
     * @return
     */
    @Override
    public Object reconnectionPlc(Object siemensS7Net){
        if (siemensS7Net instanceof SiemensS7Net){
            ((SiemensS7Net) siemensS7Net).ConnectServer();
            return siemensS7Net;
        }else {
            log.error("not SiemensS7Net client");
            return null;
        }
    }

    /**
     * 读取plc参数
     * @param readDataFromPlcBean
     * @return
     */
    @Override
    public ReadReturnBean readDataFromPlc(ReadDataFromPlcBean readDataFromPlcBean) {
        Object client = readDataFromPlcBean.getClient();
        List<ParameterBean> parameterBeanList = readDataFromPlcBean.getParameterBeanList();
        ReadReturnBean readReturnBean = new ReadReturnBean();
        readReturnBean.setReadStatus(false);
        if (client instanceof SiemensS7Net){
            SiemensS7Net siemensS7Net = (SiemensS7Net) client;
            // 按读取地址排序parameterBeanList，获取起始地址 读取地址长度
            Integer startAddress;
            ParameterBean lastBean;
            int size;
            try {
                parameterBeanList.sort(Comparator.comparingInt(ParameterBean::getSnap7StartAddress));
                startAddress = parameterBeanList.get(0).getSnap7StartAddress();
                lastBean = parameterBeanList.get(parameterBeanList.size() - 1);
                size = lastBean.getSnap7StartAddress() + lastBean.getSize() - startAddress;
            } catch (Exception e){
                readReturnBean.setReadStatus(false);
                readReturnBean.setMessage(e.getMessage());
                log.error("SiemensS7Net analysis data exception error : " + e.getMessage());
                return readReturnBean;
            }
            // 调用siemensS7Net协议读取信息
            OperateResultExOne<byte[]> read = siemensS7Net.Read("DB" + lastBean.getDbAddress() + ".DBB" + startAddress, (short) Integer.parseInt(Integer.toString(size)));
            if (read.IsSuccess){
                try {
                    Map<String, Object> readMap = readPlc(parameterBeanList, read.Content, startAddress);
                    readReturnBean.setReadStatus(true);
                    readReturnBean.setReadMap(readMap);
                    readReturnBean.setMessage("success");
                }catch (Exception e){
                    readReturnBean.setMessage(e.getMessage());
                    StackTraceElement stackTraceElement = e.getStackTrace()[0];
                    StringWriter sw = new StringWriter();
                    PrintWriter printWriter = new PrintWriter(sw);
                    e.printStackTrace(printWriter);
                    String message = "File=====" + stackTraceElement.getFileName() +
                            "Line=====" + stackTraceElement.getLineNumber() +
                            "Method=====" + stackTraceElement.getMethodName() +
                            "程序异常栈信息=========" + sw;
                    log.error(message);
                    log.error("SiemensS7Net analysis data exception error : " + e.getMessage());
                }
            }else {
                readReturnBean.setMessage(read.Message);
                log.error("SiemensS7Net read error :" + read.Message + " dbAddress : " + lastBean.getDbAddress() + " plc ip :" + siemensS7Net.getIpAddress());
            }
        }else {
            readReturnBean.setMessage("not SiemensS7Net client");
            log.error("not SiemensS7Net client");
        }
        return readReturnBean;
    }

    /**
     * 解析读取到的数据成map结构
     * @param parameterBeanList
     * @param content
     * @param startAddress
     * @return
     */
    private Map<String, Object> readPlc(List<ParameterBean> parameterBeanList, byte[] content, Integer startAddress) {
        Map<String,Object> resultMap = new HashMap<>();
        for (ParameterBean parameterBean : parameterBeanList){
            // 遍历parameterBeanList，将获取来的参数进行处理
            int start = parameterBean.getSnap7StartAddress() - startAddress;
            Object value;
            // 数据类型 string类型
            if (parameterBean.getDataType().equals(DataTypeEnum.String.getValue())){
                byte[] buffer = Arrays.copyOfRange(content, start + 1,start + 2);
                ParameterBean length = new ParameterBean();
                length.setDataType(3);
                int strLength = Integer.parseInt(PlcUtil.typeConversion(length,buffer).toString());
                if (strLength == 0){
                    value = "";
                }else {
                    byte[] str = Arrays.copyOfRange(content, start + 2, start + 2 + strLength);
                    value = PlcUtil.typeConversion(parameterBean,str);
                }
            }else {
                byte[] buffer = Arrays.copyOfRange(content, start, start + parameterBean.getSize());
                value = PlcUtil.typeConversion(parameterBean,buffer);
            }
            // 如果为float 则四舍五入
            if (value instanceof Float && parameterBean.getMachineNumber() != null){
                BigDecimal bigDecimal = BigDecimal.valueOf((float) value);
                value = bigDecimal.setScale(parameterBean.getMaxDecimal(), RoundingMode.HALF_UP).floatValue();
            }
            // 如果为string 移除 空格
            if (value instanceof String){
                value = value.toString().replaceAll("\u0000","").trim();
            }
            resultMap.put(parameterBean.getName(),value);
        }
        return resultMap;
    }

    /**
     * 写入参数到plc
     * @param client
     * @param parameterBean
     */
    @Override
    public OperateResult writeDataToPlc(Object client, ParameterBean parameterBean) {
        if (client instanceof SiemensS7Net){
            SiemensS7Net siemensS7Net = (SiemensS7Net) client;
            OperateResult result = null;
            try {
                result = writePlc(siemensS7Net,parameterBean);
                return result;
            }catch (Exception e){
                log.error("SiemensS7Net write data error: " + e.getMessage());
            }
        }
        return null;
    }

    /**
     * 批量写入plc
     * @param client
     * @param parameterBeanList
     * @return
     */
    @Override
    public Object writeDataListToPlc(Object client, List<ParameterBean> parameterBeanList) {
        List<OperateResult> operateResultList = null;
        if (client instanceof SiemensS7Net){
            operateResultList = new ArrayList<>();
            for (ParameterBean parameterBean : parameterBeanList){
                OperateResult operateResult = writeDataToPlc(client, parameterBean);
                operateResultList.add(operateResult);
            }
        }
        return operateResultList;
    }

    @Override
    public String getCode() {
        return PlcServiceCodeEnum.SNAP7.protocolName();
    }

    /**
     * 写入参数到plc
     * @param siemensS7Net
     * @param parameterBean
     * @return
     */
    private OperateResult writePlc(SiemensS7Net siemensS7Net, ParameterBean parameterBean) {
        String dbAddress = "DB" + parameterBean.getDbAddress();
        OperateResult result = null;
        switch (Objects.requireNonNull(DataTypeEnum.getValues(parameterBean.getDataType()))){
            case Int8:
            case Int16:
                dbAddress = dbAddress + ".DBW" + parameterBean.getSnap7StartAddress() + "." + parameterBean.getSize();
                result = siemensS7Net.Write(dbAddress, Short.parseShort(parameterBean.getValue().toString()));
                break;
            case Int32:
                dbAddress = dbAddress + ".DBW" + parameterBean.getSnap7StartAddress() + ".0";
                result = siemensS7Net.Write(dbAddress,Integer.parseInt(parameterBean.getValue().toString()));
                break;
            case Float:
                dbAddress = dbAddress + ".DBD" + parameterBean.getSnap7StartAddress() + "." + parameterBean.getSize();
                result = siemensS7Net.Write(dbAddress,Float.parseFloat(parameterBean.getValue().toString()));
                break;
            case String:
                String size = dbAddress + ".DBW" + (parameterBean.getSnap7StartAddress() + 2) + ".0";
                int length = parameterBean.getValue().toString().length();
                siemensS7Net.Write(size,length);
                if (length > 0){
                    dbAddress = dbAddress + ".DBB" + parameterBean.getSnap7StartAddress() + ".2";
                    result = siemensS7Net.Write(dbAddress,parameterBean.getValue().toString());
                }
                break;
            case Boolean:
                dbAddress = dbAddress + "." + parameterBean.getSnap7StartAddress() + "." + parameterBean.getBitNumber();
                boolean boolValue = Objects.equals(String.valueOf(parameterBean.getValue()), "1");
                byte[] buffer = new byte[1];
                if (boolValue){
                    buffer[0] = 1;
                }
                result = siemensS7Net.Write(dbAddress,buffer);
            default:
                break;
        }
        return result;
    }

}
