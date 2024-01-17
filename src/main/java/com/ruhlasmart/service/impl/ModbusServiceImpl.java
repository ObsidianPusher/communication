package com.ruhlasmart.service.impl;

import HslCommunication.Core.Types.OperateResult;
import HslCommunication.Core.Types.OperateResultExOne;
import HslCommunication.ModBus.ModbusTcpNet;
import com.alibaba.fastjson.JSONObject;
import com.ruhlasmart.bean.*;
import com.ruhlasmart.service.PlcService;
import com.ruhlasmart.util.DataTypeEnum;
import com.ruhlasmart.util.PlcServiceCodeEnum;
import com.ruhlasmart.util.PlcUtil;
import com.ruhlasmart.util.Utility;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：communication
 * 类 名 称：ModbusServiceImpl
 * 创建时间：2022/8/11 10:11
 *
 * @author ：jinchf
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * jinchf 2022/8/11 create
 */
@Service
@Slf4j
public class ModbusServiceImpl  implements PlcService {
    @Override
    public ClientReturnBean connectionPlc(PlcBean plcBean) {
        ClientReturnBean clientReturnBean = new ClientReturnBean();
        ModbusTcpNet modbusTcpNet = new ModbusTcpNet();
        modbusTcpNet.setIpAddress(plcBean.getIp());
        modbusTcpNet.setPort(plcBean.getPort());
        modbusTcpNet.setStation(plcBean.getStation());
        clientReturnBean.setIsConnected(true);
        try {
            OperateResult result = modbusTcpNet.ConnectServer();
            if (!result.IsSuccess){
                clientReturnBean.setIsConnected(false);
                log.error("ip:"+plcBean.getIp()+"；端口:"+plcBean.getPort()+":"+result.ToMessageShowString());
            }
        }catch (Exception e){
            e.printStackTrace();
            clientReturnBean.setIsConnected(false);
        }
        clientReturnBean.setObject(modbusTcpNet);
        return clientReturnBean;
    }

    @Override
    public Object reconnectionPlc(Object client) {
        if (client instanceof ModbusTcpNet){
            ((ModbusTcpNet) client).ConnectServer();
            return client;
        }else {
            log.error("not ModbusTcpNet client");
            return null;
        }
    }

    @Override
    public ReadReturnBean readDataFromPlc(ReadDataFromPlcBean readDataFromPlcBean) {
        Object client = readDataFromPlcBean.getClient();
        List<ParameterBean> parameterBeans = readDataFromPlcBean.getParameterBeanList();
        List<ParameterBean> parameterBeanNoGroup = new ArrayList<>();
        List<ParameterBean> parameterBeanGroup = new ArrayList<>();
        // 拆分分组
        parameterBeans.forEach(parameterBean ->{
            if (null != parameterBean.getModbusGroup()){
                parameterBeanGroup.add(parameterBean);
            }else {
                parameterBeanNoGroup.add(parameterBean);
            }
        });
        ReadReturnBean readReturnBean = new ReadReturnBean();
        readReturnBean.setReadStatus(false);
        JSONObject readMap = new JSONObject();
        if (client instanceof ModbusTcpNet){
            ModbusTcpNet modbusTcpNet = (ModbusTcpNet) client;
            // 不按分组 一次读
            if (!parameterBeanNoGroup.isEmpty()){
                JSONObject noGroupMap = modbusReadPlc(modbusTcpNet, readReturnBean, parameterBeanNoGroup);
                if (null != noGroupMap){
                    readMap.putAll(noGroupMap);
                }
                if (!readReturnBean.getReadStatus()){
                    return readReturnBean;
                }
            }
            // 按分组 多次读
            if (!parameterBeanGroup.isEmpty()){
                Map<Integer, List<ParameterBean>> groupParameterBeans = parameterBeanGroup.stream().collect(Collectors.groupingBy(ParameterBean::getModbusGroup));
                for (Integer modbusGroup : groupParameterBeans.keySet()){
                    List<ParameterBean> parameterBeanList = groupParameterBeans.get(modbusGroup);
                    Map<String, Object> groupMap = modbusReadPlc(modbusTcpNet, readReturnBean, parameterBeanList);
                    if (null != groupMap){
                        readMap.putAll(groupMap);
                    }
                    if (!readReturnBean.getReadStatus()){
                        return readReturnBean;
                    }
                }
            }
            readReturnBean.setReadMap(readMap);
        }else {
            readReturnBean.setMessage("not ModbusTcpNet client");
            log.error("not ModbusTcpNet client");
        }
        return readReturnBean;
    }

    private JSONObject modbusReadPlc(ModbusTcpNet modbusTcpNet, ReadReturnBean readReturnBean, List<ParameterBean> parameterBeanList) {
        JSONObject readMap = null;
        // 按读取地址排序parameterBeanList，获取起始地址 读取地址长度
        parameterBeanList.sort(Comparator.comparingInt(ParameterBean::getModbusStartAddress));
        Integer startAddress = parameterBeanList.get(0).getModbusStartAddress();
        ParameterBean lastBean = parameterBeanList.get(parameterBeanList.size() - 1);
        int size = lastBean.getModbusStartAddress() + lastBean.getSize() - startAddress;
        // 调用modbus协议读取信息
        OperateResultExOne<byte[]> read = modbusTcpNet.Read(String.valueOf(startAddress), (short) Integer.parseInt(String.valueOf(size)));
        if (read.IsSuccess){
            try {
                readMap = readPlc(parameterBeanList, read.Content, startAddress);
                readReturnBean.setReadStatus(true);
                readReturnBean.setMessage("success");
            }catch (Exception e){
                readReturnBean.setReadStatus(false);
                readReturnBean.setMessage(e.getMessage());
                log.error("ModbusTcpNet analysis data exception error : " + e.getMessage());
            }
        }else {
            readReturnBean.setMessage(read.Message);
            log.error("ModbusTcpNet read error :" + read.Message + " plc ip :" + modbusTcpNet.getIpAddress());
        }
        return readMap;
    }

    /**
     * 解析读取到的数据成map结构
     * @param parameterBeanList
     * @param content
     * @param startAddress
     * @return
     */
    private JSONObject readPlc(List<ParameterBean> parameterBeanList, byte[] content, Integer startAddress) {
        JSONObject resultMap = new JSONObject();
        // 遍历parameterBeanList，将获取来的参数进行处理
        for (ParameterBean parameterBean : parameterBeanList){
            int start = (parameterBean.getModbusStartAddress() - startAddress) * 2;
            Object value;
            if (parameterBean.getDataType().equals(DataTypeEnum.String.getValue())){
                // content中 第一位是全量长度 第二位是实际长度
                byte[] lengthBuffer = Arrays.copyOfRange(content, start + 1,start + 2);
                // 获取str返回中的实际字符串长度
                int strLength = Utility.ByteArray2Int(lengthBuffer,true);
                // 长度处理 奇数需要加一 进行高低位置换
                int useLength = Utility.parityProcessing(strLength);
                if (useLength == 0){
                    value = "";
                }else {
                    // 处理字符串
                    byte[] buffer = Arrays.copyOfRange(content, start + 2, start + 2 + useLength);
                    value =  PlcUtil.modbusTypeConversion(parameterBean, buffer, strLength);
                }
            }else {
                // parameterBean.getSize() * 2 库中存的是short 一个short为2个byte content为byte
                byte[] buffer = Arrays.copyOfRange(content, start, start + (parameterBean.getSize() * 2));
                value = PlcUtil.modbusTypeConversion(parameterBean,buffer, 0);
            }
            if (value instanceof Float && parameterBean.getMachineNumber() != null){
                BigDecimal bigDecimal = BigDecimal.valueOf((float) value);
                value = bigDecimal.setScale(parameterBean.getMaxDecimal(), RoundingMode.HALF_UP).floatValue();
            }
            if (value instanceof String){
                value = value.toString().replaceAll("\u0000","").trim();
            }
            resultMap.put(parameterBean.getName(),value);
        }
        return resultMap;
    }

    @Override
    public OperateResult writeDataToPlc(Object client, ParameterBean parameterBean) {
        OperateResult result = null;
        if (client instanceof ModbusTcpNet){
            ModbusTcpNet modbusTcpNet = (ModbusTcpNet) client;
            result = writeData(modbusTcpNet,parameterBean);
            return result;
        }else {
                log.error("not ModbusTcpNet client");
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
        if (client instanceof ModbusTcpNet){
            operateResultList = new ArrayList<>();
            for (ParameterBean parameterBean : parameterBeanList){
                OperateResult result = writeDataToPlc(client,parameterBean);
                operateResultList.add(result);
            }
        }
        return operateResultList;
    }

    private OperateResult writeData(ModbusTcpNet modbusTcpNet,ParameterBean parameterBean){
        OperateResult result = new OperateResult();
        String address = String.valueOf(parameterBean.getModbusStartAddress());
        String strAddress = String.valueOf(parameterBean.getModbusStartAddress() + 1);
        switch (Objects.requireNonNull(DataTypeEnum.getValues(parameterBean.getDataType()))){
            case Int8:
            case Int16:
                result = modbusTcpNet.Write(address, Short.parseShort(parameterBean.getValue().toString()));
                break;
            case Int32:
                int int32Value = Integer.parseInt(String.valueOf(parameterBean.getValue()));
                byte[] int32Bytes = Utility.intToByteArr(int32Value,false);
                int32Bytes = Utility.isBigEnding(int32Bytes,true);
                result = modbusTcpNet.Write(address, int32Bytes);
                break;
            case Float:
                float floatValue = Float.parseFloat(String.valueOf(parameterBean.getValue()));
                byte[] floatBytes = Utility.Float2ByteArray(floatValue);
                floatBytes = Utility.isBigEnding(floatBytes, true);
                floatBytes = Utility.isBigEndingByte(floatBytes, true);
                result = modbusTcpNet.Write(address, floatBytes);
                break;
            case String:
                // 写入string长度
                int totalSize = parameterBean.getSize() * 2 - 2;
                String stringValue = String.valueOf(parameterBean.getValue());
                int realSize = stringValue.length();
                modbusTcpNet.Write(address,new byte[]{(byte) totalSize, (byte) realSize});
                byte[] writeStringBytes = stringValue.getBytes(StandardCharsets.UTF_8);
                modbusTcpNet.Write(strAddress, Utility.isBigEnding(writeStringBytes,true));
                break;
            case Boolean:
                int booleanValue = Integer.parseInt(String.valueOf(parameterBean.getValue()));
                result = modbusTcpNet.Write(address, Utility.booleanIntToByteArray(booleanValue));
            default:
                break;
        }
        return result;
    }

    @Override
    public String getCode() {
        return PlcServiceCodeEnum.MODBUS.protocolName();
    }
}
