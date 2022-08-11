package com.ruhlamat.service.impl;

import HslCommunication.Core.Types.OperateResult;
import HslCommunication.Core.Types.OperateResultExOne;
import HslCommunication.ModBus.ModbusTcpNet;
import HslCommunication.Profinet.Siemens.SiemensS7Net;
import com.ruhlamat.bean.ParameterBean;
import com.ruhlamat.bean.PlcBean;
import com.ruhlamat.service.PlcService;
import com.ruhlamat.util.DataTypeEnum;
import com.ruhlamat.util.PlcServiceCode;
import com.ruhlamat.util.PlcUtil;
import com.ruhlamat.util.Utility;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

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
    public Object connectionPlc(PlcBean plcBean) {
        ModbusTcpNet modbusTcpNet = new ModbusTcpNet();
        modbusTcpNet.setIpAddress(plcBean.getIp());
        modbusTcpNet.setPort(plcBean.getPort());
        modbusTcpNet.setStation(plcBean.getStation());
        return modbusTcpNet;
    }

    @Override
    public Object reconnectionPlc(Object client) {
        if (client instanceof ModbusTcpNet){
            return ((ModbusTcpNet) client);
        }else {
            log.error("not modbusTcpNet client");
            return null;
        }
    }

    @Override
    public Map<String, Object> readDataFromPlc(Object client, List<ParameterBean> parameterBeanList) {
        if (client instanceof ModbusTcpNet){
            // 按读取地址排序parameterBeanList，获取起始地址 读取地址长度
            parameterBeanList.sort(Comparator.comparingInt(ParameterBean::getStartAddress));
            Integer startAddress = parameterBeanList.get(0).getStartAddress();
            ParameterBean lastBean = parameterBeanList.get(parameterBeanList.size() - 1);
            int size = lastBean.getStartAddress() + lastBean.getSize() - startAddress;
            ModbusTcpNet modbusTcpNet = (ModbusTcpNet) client;
            // 调用modbus协议读取信息
            OperateResultExOne<byte[]> read = modbusTcpNet.Read(String.valueOf(startAddress), (short) Integer.parseInt(String.valueOf(size)));
            if (read.IsSuccess){
                try {
                    return readPlc(parameterBeanList,read.Content,startAddress);
                }catch (Exception e){
                    log.error("ModbusTcpNet analysis data exception error : " + e.getMessage());
                }
            }else {
                log.error("ModbusTcpNet read error :" + read.Message + " plc ip :" + modbusTcpNet.getIpAddress());
            }
        }
        return null;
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
        // todo 高低位互换？ 获取的批量数据进行高低位互换 or 将参数分割完之后再高低位互换
        // 遍历parameterBeanList，将获取来的参数进行处理
        for (ParameterBean parameterBean : parameterBeanList){
            int start = parameterBean.getStartAddress() - startAddress;
            Object value;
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
            if (value instanceof Float && parameterBean.getMachineNumber() != null){
                BigDecimal bigDecimal = new BigDecimal((float) value);
                value = bigDecimal.setScale(parameterBean.getMaxDecimal(),BigDecimal.ROUND_HALF_UP).floatValue();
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
        if (client instanceof ModbusTcpNet){

        }
        return null;
    }

    @Override
    public PlcServiceCode getCode() {
        return PlcServiceCode.MODBUS;
    }
}
