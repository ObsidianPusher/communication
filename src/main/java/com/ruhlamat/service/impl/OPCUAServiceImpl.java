package com.ruhlamat.service.impl;

import HslCommunication.Core.Types.OperateResult;
import com.ruhlamat.bean.ParameterBean;
import com.ruhlamat.bean.PlcBean;
import com.ruhlamat.bean.ReadDataFromPlcBean;
import com.ruhlamat.bean.ReadReturnBean;
import com.ruhlamat.service.PlcService;
import com.ruhlamat.util.PlcServiceCodeEnum;
import com.ruhlamat.util.PlcUtil;
import com.ruhlamat.util.Utility;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
import org.eclipse.milo.opcua.sdk.client.api.config.OpcUaClientConfig;
import org.eclipse.milo.opcua.stack.client.UaTcpStackClient;
import org.eclipse.milo.opcua.stack.core.security.SecurityPolicy;
import org.eclipse.milo.opcua.stack.core.types.builtin.*;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UInteger;
import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;
import org.eclipse.milo.opcua.stack.core.types.structured.EndpointDescription;
import org.springframework.stereotype.Service;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.*;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：communication
 * 类 名 称：OPCUAServiceImpl
 * 创建时间：2022/9/23 09:52
 *
 * @author ：施凯
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * 施凯 2022/9/23 create
 */
@Service
@Slf4j
public class OPCUAServiceImpl implements PlcService {

    /**
     * 连接opcua 客户端
     * @param plcBean
     * @return
     */
    @Override
    public Object connectionPlc(PlcBean plcBean) {
        OpcUaClient opcClient = null;
        try {
            //安全策略选择
            EndpointDescription[] endpointDescription = UaTcpStackClient.getEndpoints(plcBean.getIp()).get();
            //过滤掉不需要的安全策略，选择一个自己需要的安全策略
            EndpointDescription endpoint = Arrays.stream(endpointDescription)
                    .filter(e -> e.getSecurityPolicyUri().equals(SecurityPolicy.None.getSecurityPolicyUri()))
                    .findFirst().orElseThrow(() -> new Exception("no desired endpoints returned"));
            // 设置配置信息
            OpcUaClientConfig config = OpcUaClientConfig.builder()
                    .setApplicationName(LocalizedText.english("opcua"))
                    .setApplicationUri(plcBean.getIp())
                    .setEndpoint(endpoint)
                    .setRequestTimeout(UInteger.valueOf(50000))
                    .build();

            opcClient = new OpcUaClient(config);
            opcClient.connect().get();
        }catch (Exception e){
            StringWriter sw = PlcUtil.printError(e);
            log.error("connect opcua fail: " + sw);
        }
        return opcClient;
    }

    /**
     * 重连opcua客户端
     * @param client
     * @return
     */
    @Override
    public Object reconnectionPlc(Object client) {
        if (client instanceof OpcUaClient){
            OpcUaClient opcUaClient = (OpcUaClient) client;
            opcUaClient.connect();
            return opcUaClient;
        }else {
            log.error("not opcua client");
            return null;
        }
    }

    /**
     * 批量读取plc数据
     * @param readDataFromPlcBean
     * @return
     */
    @Override
    public ReadReturnBean readDataFromPlc(ReadDataFromPlcBean readDataFromPlcBean) {
        Map<String,Object> resultMap = new HashMap<>(readDataFromPlcBean.getParameterBeanList().size());
        ReadReturnBean readReturnBean = new ReadReturnBean();
        readReturnBean.setReadStatus(false);
        if (readDataFromPlcBean.getClient() instanceof OpcUaClient){
            try {
                List<NodeId> nodeIdList = new ArrayList<>();
                NodeId nodeId;
                for (ParameterBean parameterBean : readDataFromPlcBean.getParameterBeanList()){
                    nodeId = new NodeId(parameterBean.getNamespace(),parameterBean.getIdentifier());
                    nodeIdList.add(nodeId);
                }
                OpcUaClient opcUaClient = (OpcUaClient) readDataFromPlcBean.getClient();
                List<DataValue> readDataValueList = opcUaClient.readValues(0.0, TimestampsToReturn.Both,nodeIdList).get();
                StringBuilder sb = new StringBuilder();
                for (int i = 0;i < readDataValueList.size();i++){
                    DataValue dataValue = readDataValueList.get(i);
                    if (dataValue.getStatusCode().getValue() == 0){
                        ParameterBean parameterBean = readDataFromPlcBean.getParameterBeanList().get(i);
                        if (Objects.equals(12,parameterBean.getDataType())){
                            if (Objects.equals(dataValue.getValue().getValue(),true)){
                                resultMap.put(parameterBean.getName(),1);
                            }else {
                                resultMap.put(parameterBean.getName(),0);
                            }
                        }else {
                            resultMap.put(parameterBean.getName(),dataValue.getValue().getValue());
                        }
                    }else {
                        sb.append("read nodeId error: " + dataValue.getStatusCode() + "\t");
                        log.error("read nodeId error: " + dataValue.getStatusCode());
                    }
                }
                if (Objects.equals(sb.toString(),"")){
                    readReturnBean.setReadStatus(true);
                    readReturnBean.setMessage("success");
                    readReturnBean.setReadMap(resultMap);
                }else {
                    readReturnBean.setMessage(sb.toString());
                }
            }catch (Exception e){
                StringWriter sw = PlcUtil.printError(e);
                log.error("read opcua error:" + sw);
                readReturnBean.setMessage("read opcua error:" + sw);
            }
        }else {
            readReturnBean.setMessage("not OPCUAClient client");
        }

        return readReturnBean;
    }

    /**
     * 写入plc
     * @param client
     * @param parameterBean
     * @return
     */
    @Override
    public StatusCode writeDataToPlc(Object client, ParameterBean parameterBean) {
        StatusCode statusCode = null;
        try {
            NodeId nodeId = new NodeId(parameterBean.getNamespace(),parameterBean.getIdentifier());
            Object value = PlcUtil.setValue(parameterBean);
            DataValue dataValue = new DataValue(new Variant(value),null,null);
            OpcUaClient opcUaClient = (OpcUaClient) client;
            statusCode = opcUaClient.writeValue(nodeId, dataValue).get();
        } catch (Exception e){
            StringWriter sw = PlcUtil.printError(e);
            log.error("write opcua data error:" + sw);
        }
        return statusCode;
    }

    @Override
    public String getCode() {
        return PlcServiceCodeEnum.OPCUA.protocolName();
    }
}
