package com.ruhlamat.service.impl;

import HslCommunication.Core.Types.OperateResult;
import HslCommunication.Profinet.Siemens.SiemensS7Net;
import com.alibaba.fastjson.JSONObject;
import com.ruhlamat.bean.*;
import com.ruhlamat.service.PlcService;
import com.ruhlamat.util.*;
import de.beckhoff.jni.Convert;
import de.beckhoff.jni.JNIByteBuffer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.*;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：communication
 * 类 名 称：AdsServiceImpl
 * 创建时间：2022/11/4 13:14
 *
 * @author ：施凯
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * 施凯 2022/11/4 create
 */
@Service
@Slf4j
public class AdsServiceImpl implements PlcService {
    /**
     * 连接ads plc
     * @param plcBean
     * @return
     */
    @Override
    public ClientReturnBean connectionPlc(PlcBean plcBean) {
        ClientReturnBean clientReturnBean = new ClientReturnBean();
        clientReturnBean.setIsConnected(true);
        AdsFunctions adsFunctions = new AdsFunctions();
        try {
            adsFunctions.openPort(true,plcBean.getIp(),plcBean.getPort());
        } catch (AdsException e){
            log.error("ip:"+plcBean.getIp()+"；端口:"+plcBean.getPort()+":"+e.getErrorCode());
            clientReturnBean.setIsConnected(false);
        }
        clientReturnBean.setObject(adsFunctions);
        return clientReturnBean;
    }

    /**
     * 重连ads plc
     * @param client
     * @return
     */
    @Override
    public Object reconnectionPlc(Object client) {
        if (client instanceof AdsFunctions){
            AdsFunctions adsFunctions = (AdsFunctions) client;
//            adsFunctions.
        }
        return client;
    }

    /**
     * 读取ads plc参数
     * @param readDataFromPlcBean
     * @return
     */
    @Override
    public ReadReturnBean readDataFromPlc(ReadDataFromPlcBean readDataFromPlcBean) {
        Object client = readDataFromPlcBean.getClient();
        ReadReturnBean readReturnBean = new ReadReturnBean();
        readReturnBean.setReadStatus(false);
        if (client instanceof AdsFunctions){
            try {
                List<ParameterBean> parameterBeanList = readDataFromPlcBean.getParameterBeanList();
                AdsFunctions adsFunctions = (AdsFunctions) client;
                JSONObject resultMap = new JSONObject();
                for (ParameterBean parameterBean : parameterBeanList){
                    JNIByteBuffer dataBuff = new JNIByteBuffer(parameterBean.getSize());
                    JNIByteBuffer symBuff = new JNIByteBuffer(Convert.StringToByteArr(parameterBean.getName()));
                    adsFunctions.readBySymbol(dataBuff,symBuff);
                    Object value = PlcUtil.typeConversion(parameterBean, dataBuff.getByteArray());
                    if (value instanceof String){
                        value = value.toString().trim();
                    }
                    resultMap.put(parameterBean.getName(),value);
                }
                readReturnBean.setReadMap(resultMap);
                readReturnBean.setReadStatus(true);
                readReturnBean.setMessage("success");
            } catch (Exception e){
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
                readReturnBean.setMessage(message);
            }

        }else {
            readReturnBean.setMessage("not AdsFunctions client");
            log.error("not SiemensS7Net client");
        }
        return readReturnBean;
    }

    /**
     * 写入ads plc
     * @param client
     * @param parameterBean
     * @return
     */
    @Override
    public OperateResult writeDataToPlc(Object client, ParameterBean parameterBean) {
        if (client instanceof AdsFunctions){
            AdsFunctions adsFunctions = (AdsFunctions) client;
            OperateResult result = new OperateResult();
            try {
                writePlc(adsFunctions,parameterBean);
                return result;
            } catch (Exception e){
                log.error("AdsFunctions write data error: " + e.getMessage());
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
        if (client instanceof AdsFunctions){
            operateResultList = new ArrayList<>();
            for (ParameterBean parameterBean : parameterBeanList){
                OperateResult result = writeDataToPlc(client, parameterBean);
                operateResultList.add(result);
            }
        }
        return operateResultList;
    }

    /**
     * 真正写入ads plc的方法
     * @param adsFunctions
     * @param parameterBean
     */
    private void writePlc(AdsFunctions adsFunctions, ParameterBean parameterBean) throws AdsException {
        JNIByteBuffer dataBuff = null;
        JNIByteBuffer symBuff = new JNIByteBuffer(Convert.StringToByteArr(parameterBean.getName()));
        byte[] bytes = null;
        switch (Objects.requireNonNull(DataTypeEnum.getValues(parameterBean.getDataType()))){
            case Int8:
            case Int16:
            case Int32:
                bytes = Convert.IntToByteArr(Integer.parseInt(parameterBean.getValue().toString()));
                byte[] buffer = new byte[parameterBean.getSize()];
                for (int i=0;i<parameterBean.getSize();i++){
                    buffer[i] = bytes[i];
                }
                dataBuff = new JNIByteBuffer(buffer);
                break;
            case String:
                bytes = Convert.StringToByteArr(parameterBean.getValue().toString(),true);
                dataBuff = new JNIByteBuffer(bytes);
                break;
            case Boolean:
                boolean value = Integer.parseInt(parameterBean.getValue().toString()) == 1;
                bytes = Convert.BoolToByteArr(value);
                dataBuff = new JNIByteBuffer(bytes);
            default:
                break;
        }
        adsFunctions.writeBySymbol(dataBuff,symBuff);
    }

    @Override
    public String getCode() {
        return PlcServiceCodeEnum.ADS.protocolName();
    }
}
