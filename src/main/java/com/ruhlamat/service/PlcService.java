package com.ruhlamat.service;

import HslCommunication.Core.Types.OperateResult;
import com.ruhlamat.bean.ParameterBean;
import com.ruhlamat.bean.PlcBean;
import com.ruhlamat.bean.ReadDataFromPlcBean;
import com.ruhlamat.bean.ReadReturnBean;
import com.ruhlamat.util.PlcServiceCodeEnum;

import java.util.List;
import java.util.Map;

/**
 * @author shikai
 */
public interface PlcService {
    /**
     * 连接plc
     * @param plcBean
     * @return
     */
    Object connectionPlc(PlcBean plcBean);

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
     * 对应通讯协议code snap7 melsec modbus
     * @return
     */
    String getCode();
}
