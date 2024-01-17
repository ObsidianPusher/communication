package com.ruhlasmart.service;

import com.ruhlasmart.bean.*;

import java.util.List;

/**
 * @author shikai
 */
public interface PlcService {
    /**
     * 连接plc
     * @param plcBean
     * @return
     */
    ClientReturnBean connectionPlc(PlcBean plcBean);

    /**
     * 重连plc
     * @param client
     * @return
     */
    Object reconnectionPlc(Object client);

    /**
     * 读取plc
     * @param readDataFromPlcBean
     * @return
     */
    ReadReturnBean readDataFromPlc(ReadDataFromPlcBean readDataFromPlcBean);

    /**
     * 写入参数到plc
     * @param client
     * @param parameterBean
     * @return
     */
    Object writeDataToPlc(Object client, ParameterBean parameterBean);

    /**
     * 批量写入plc
     * @param client
     * @param parameterBeanList
     * @return
     */
    Object writeDataListToPlc(Object client, List<ParameterBean> parameterBeanList);

    /**
     * 对应通讯协议code snap7 melsec modbus
     * @return
     */
    String getCode();
}
