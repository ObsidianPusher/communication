package com.ruhlamat.service.impl;

import HslCommunication.Core.Transfer.IByteTransform;
import HslCommunication.Core.Types.OperateResult;
import HslCommunication.Core.Types.OperateResultExOne;
import HslCommunication.Profinet.AllenBradley.AllenBradleyNet;
import HslCommunication.Utilities;
import com.alibaba.fastjson.JSONObject;
import com.ruhlamat.bean.*;
import com.ruhlamat.service.PlcService;
import com.ruhlamat.util.DataTypeEnum;
import com.ruhlamat.util.PlcServiceCodeEnum;
import com.ruhlamat.util.PlcUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 类 描 述：读写AB协议PLC
 * <p>
 * 项目名称：communcation
 * 类 名 称：ABServiceImpl
 * 创建时间：2023/4/21 15:40
 *
 * @author ：xyl
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * xyl 2023/4/21 create
 */
@Service
@Slf4j
public class ABServiceImpl implements PlcService {

    /**
     * 连接plc
     * @param plcBean
     * @return
     */
    @Override
    public ClientReturnBean connectionPlc(PlcBean plcBean) {
        ClientReturnBean clientReturnBean = new ClientReturnBean();
        AllenBradleyNet allenBradleyNet = new AllenBradleyNet();
        allenBradleyNet.setIpAddress(plcBean.getIp());
        allenBradleyNet.setPort(plcBean.getPort());
        clientReturnBean.setIsConnected(true);
        try {
            OperateResult result = allenBradleyNet.ConnectServer();
            if (!result.IsSuccess){
                clientReturnBean.setIsConnected(false);
                log.error("{} connectServer fail:{}", allenBradleyNet, result.ToMessageShowString());
            }
        } catch (Exception e){
            log.error("{} connectServer error:{}", allenBradleyNet, e.getMessage());
            clientReturnBean.setIsConnected(false);
        }
        clientReturnBean.setObject(allenBradleyNet);
        return clientReturnBean;
    }

    @Override
    public Object reconnectionPlc(Object client) {
        if (client instanceof AllenBradleyNet){
            ((AllenBradleyNet)client).ConnectServer();
            return client;
        } else {
            log.error("not AllenBradleyNet client");
            return null;
        }
    }

    @Override
    public ReadReturnBean readDataFromPlc(ReadDataFromPlcBean readDataFromPlcBean) {
        ReadReturnBean readReturnBean = new ReadReturnBean();
        readReturnBean.setReadStatus(false);
        Object client = readDataFromPlcBean.getClient();
        if (client instanceof AllenBradleyNet) {
            AllenBradleyNet allenBradleyNet = (AllenBradleyNet)client;
            JSONObject resultMap = new JSONObject();
            StringBuilder errorMessage = new StringBuilder();
            List<ParameterBean> parameterBeanList = readDataFromPlcBean.getParameterBeanList();
            List<ParameterBean> strParamList = parameterBeanList.stream().filter(parameterBean -> Objects.equals(parameterBean.getDataType(), DataTypeEnum.String.getValue())).collect(Collectors.toList());
            List<ParameterBean> otherParamList = parameterBeanList.stream().filter(parameterBean -> !Objects.equals(parameterBean.getDataType(), DataTypeEnum.String.getValue())).collect(Collectors.toList());
            // 非字符串批量读
            if (!otherParamList.isEmpty()) {
                List<List<ParameterBean>> listList = PlcUtil.splistList(otherParamList, 8);
                for (int i=0;i<listList.size();i++){
                    List<ParameterBean> readParameterList = listList.get(i);
                    String[] tags = readParameterList.stream().map(ParameterBean::getEthernet_name).toArray(String[]::new);
                    // 批量读
                    OperateResultExOne<byte[]> resultExOne = allenBradleyNet.Read(tags);
                    // 解析数据
                    if (resultExOne.IsSuccess) {
                        byte[] content = resultExOne.Content;
                        IByteTransform byteTransform = allenBradleyNet.getByteTransform();
                        int bitIndex = 0;
                        int byteIndex = 0;
                        for (ParameterBean parameterBean : readParameterList) {
                            Object value = null;
                            switch (Objects.requireNonNull(DataTypeEnum.getValues(parameterBean.getDataType()))){
                                case Int16:
                                    value = byteTransform.TransInt16(content, byteIndex);
                                    byteIndex += 2;
                                    bitIndex += (2 * 8);
                                    break;
                                case Int32:
                                    value = byteTransform.TransInt32(content, byteIndex);
                                    byteIndex += 4;
                                    bitIndex += (4 * 8);
                                    break;
                                case Float:
                                    value = byteTransform.TransSingle(content, byteIndex);
                                    byteIndex += 4;
                                    bitIndex += (4 * 8);
                                    break;
                                case Double:
                                    value = byteTransform.TransDouble(content, byteIndex);
                                    byteIndex += 8;
                                    bitIndex += (8 * 8);
                                    break;
                                case String:
                                    String originalValue = byteTransform.TransString(content, byteIndex, 90, StandardCharsets.UTF_8);
                                    log.info("value original:{}", originalValue);
                                    byte[] tmp = byteTransform.TransByte(content, byteIndex, 90);
                                    if (tmp.length >= 6) {
                                        int strLength = Utilities.getInt(tmp, 2);
                                        value = new String(tmp, 6, strLength, StandardCharsets.UTF_8);
                                    } else {
                                        value = new String(tmp, StandardCharsets.UTF_8);
                                    }
                                    log.info("value after:{}", value);
                                    byteIndex += 90;
                                    bitIndex += (90 * 8);
                                    break;
                                case Boolean:
                                    // 位索引
                                    boolean result = byteTransform.TransBool(content, bitIndex);
                                    value = result ? 1 : 0;
                                    byteIndex += 1;
                                    bitIndex += 8;
                                default:
                                    break;
                            }
                            resultMap.put(parameterBean.getName(), value);
                        }
                    } else {
                        log.error("read error:" + resultExOne.Message);
                        errorMessage.append("read error:").append(resultExOne.Message).append("\t");
                    }
                }
            }
            // 字符串单个读
            for (ParameterBean parameterBean : strParamList) {
                OperateResultExOne<String> resultExOne = allenBradleyNet.ReadString(parameterBean.getEthernet_name());
                if (resultExOne.IsSuccess) {
                    String value = resultExOne.Content;
                    resultMap.put(parameterBean.getName(), value);
                } else {
                    log.error("read error:" + resultExOne.Message);
                    errorMessage.append("read error:").append(resultExOne.Message).append("\t");
                }
            }
            // 整合返回值
            if (errorMessage.toString().isEmpty()){
                readReturnBean.setReadStatus(true);
                readReturnBean.setReadMap(resultMap);
                readReturnBean.setMessage("success");
            }else {
                readReturnBean.setMessage(errorMessage.toString());
            }
        } else {
            readReturnBean.setMessage("not AllenBradleyNet client");
            log.error("not AllenBradleyNet client");
        }
        return readReturnBean;
    }

    /**
     * 单个写plc
     * @param client
     * @param parameterBean
     * @return
     */
    @Override
    public OperateResult writeDataToPlc(Object client, ParameterBean parameterBean) {
        OperateResult result;
        if (client instanceof AllenBradleyNet){
            AllenBradleyNet allenBradleyNet = (AllenBradleyNet)client;
            result = writeToPlc(allenBradleyNet, parameterBean);
            return result;
        } else {
            log.error("not AllenBradleyNet client");
        }
        return null;
    }

    /**
     * 批量写plc
     * @param client
     * @param parameterBeanList
     * @return
     */
    @Override
    public List<OperateResult> writeDataListToPlc(Object client, List<ParameterBean> parameterBeanList) {
        List<OperateResult> operateResultList = null;
        if (client instanceof AllenBradleyNet){
            operateResultList = new ArrayList<>();
            for (ParameterBean parameterBean : parameterBeanList){
                OperateResult result = writeDataToPlc(client, parameterBean);
                operateResultList.add(result);
            }
        }
        return operateResultList;
    }

    @Override
    public String getCode() {
        return PlcServiceCodeEnum.ETHERNETIP.protocolName();
    }

    private OperateResult writeToPlc(AllenBradleyNet allenBradleyNet, ParameterBean parameterBean) {
        OperateResult result = new OperateResult();
        String value = parameterBean.getValue().toString();
        switch (Objects.requireNonNull(DataTypeEnum.getValues(parameterBean.getDataType()))){
            case Int16:
                result = allenBradleyNet.Write(parameterBean.getEthernet_name(), Short.parseShort(value));
                break;
            case Int32:
                result = allenBradleyNet.Write(parameterBean.getEthernet_name(), Integer.parseInt(value));
                break;
            case Float:
                result = allenBradleyNet.Write(parameterBean.getEthernet_name(), Float.parseFloat(value));
                break;
            case Double:
                result = allenBradleyNet.Write(parameterBean.getEthernet_name(), Double.parseDouble(value));
                break;
            case String:
                result = allenBradleyNet.Write(parameterBean.getEthernet_name(), value);
                break;
            case Boolean:
                result = allenBradleyNet.Write(parameterBean.getEthernet_name(), Integer.parseInt(value) == 1);
            default:
                break;
        }
        return result;
    }
}
