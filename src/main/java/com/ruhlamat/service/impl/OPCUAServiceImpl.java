package com.ruhlamat.service.impl;

import HslCommunication.Core.Types.OperateResult;
import com.ruhlamat.bean.*;
import com.ruhlamat.service.PlcService;
import com.ruhlamat.util.KeyStoreLoader;
import com.ruhlamat.util.PlcServiceCodeEnum;
import com.ruhlamat.util.PlcUtil;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
import org.eclipse.milo.opcua.sdk.client.api.config.OpcUaClientConfig;
import org.eclipse.milo.opcua.sdk.client.api.identity.AnonymousProvider;
import org.eclipse.milo.opcua.sdk.client.api.identity.UsernameProvider;
import org.eclipse.milo.opcua.stack.client.DiscoveryClient;
import org.eclipse.milo.opcua.stack.core.security.SecurityPolicy;
import org.eclipse.milo.opcua.stack.core.types.builtin.*;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UInteger;
import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;
import org.eclipse.milo.opcua.stack.core.types.structured.EndpointDescription;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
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
    @Value("${plc.cert.path}")
    private String certPath;
    /**
     * 连接opcua 客户端
     * @param plcBean
     * @return
     */
    @Override
    public ClientReturnBean connectionPlc(PlcBean plcBean) {
        ClientReturnBean clientReturnBean = new ClientReturnBean();
        clientReturnBean.setIsConnected(true);
        OpcUaClient opcClient = null;
        try {
            Path securityTempDir = Paths.get(certPath, "security");
            Files.createDirectories(securityTempDir);
            if (!Files.exists(securityTempDir)) {
                throw new Exception("不能够创建安全路径: " + securityTempDir);
            }
            KeyStoreLoader loader = new KeyStoreLoader().load(securityTempDir,plcBean.getCertPassword(),plcBean.getIp(),plcBean.getCertName());
            //安全策略选择
            OpcUaClientConfig config;
            if (Objects.equals(plcBean.getOpcuaEnableLogin(),1) && Objects.equals(plcBean.getOpcuaEnableCertificate(),0)){
                opcClient = OpcUaClient.create(plcBean.getEndpointUrl(),
                        endpoints ->
                                endpoints.stream()
                                        .filter(e -> e.getSecurityPolicyUri().equals(SecurityPolicy.None.getUri()))
                                        .findFirst(),
                        configBuilder ->
                                configBuilder
                                        .setApplicationName(LocalizedText.english("opcua"))
                                        .setApplicationUri("urn:JavaClient")
                                        //访问方式
                                        .setIdentityProvider(new UsernameProvider(plcBean.getUserName(),plcBean.getPassword()))
                                        .setRequestTimeout(UInteger.valueOf(5000))
                                        .build());
            }else if (Objects.equals(plcBean.getOpcuaEnableLogin(),1) && Objects.equals(plcBean.getOpcuaEnableCertificate(),1)){
                opcClient = OpcUaClient.create(plcBean.getEndpointUrl(),
                        endpoints ->
                                endpoints.stream()
                                        .filter(e -> e.getSecurityPolicyUri().equals(SecurityPolicy.None.getUri()))
                                        .findFirst(),
                        configBuilder ->
                                configBuilder
                                        .setApplicationName(LocalizedText.english("opcua"))
                                        .setApplicationUri("urn:JavaClient")
                                        .setCertificate(loader.getClientCertificate())
                                        .setKeyPair(loader.getClientKeyPair())
                                        //访问方式
                                        .setIdentityProvider(new UsernameProvider(plcBean.getUserName(),plcBean.getPassword()))
                                        .setRequestTimeout(UInteger.valueOf(5000))
                                        .build());
            }else if (Objects.equals(plcBean.getOpcuaEnableLogin(),0) && Objects.equals(plcBean.getOpcuaEnableCertificate(),1)){
                opcClient = OpcUaClient.create(plcBean.getEndpointUrl(),
                        endpoints ->
                                endpoints.stream()
                                        .filter(e -> e.getSecurityPolicyUri().equals(SecurityPolicy.None.getUri()))
                                        .findFirst(),
                        configBuilder ->
                                configBuilder
                                        .setApplicationName(LocalizedText.english("opcua"))
                                        .setApplicationUri("urn:JavaClient")
                                        .setCertificate(loader.getClientCertificate())
                                        .setKeyPair(loader.getClientKeyPair())
                                        //访问方式
                                        .setIdentityProvider(new AnonymousProvider())
                                        .setRequestTimeout(UInteger.valueOf(5000))
                                        .build());
            }else {
                //过滤掉不需要的安全策略，选择一个自己需要的安全策略
                opcClient = OpcUaClient.create(plcBean.getEndpointUrl(),
                        endpoints ->
                                endpoints.stream()
                                        .filter(e -> e.getSecurityPolicyUri().equals(SecurityPolicy.None.getUri()))
                                        .findFirst(),
                        configBuilder ->
                                configBuilder
                                        .setApplicationName(LocalizedText.english("opcua"))
                                        .setApplicationUri("urn:JavaClient")
                                        //访问方式
                                        .setIdentityProvider(new AnonymousProvider())
                                        .setRequestTimeout(UInteger.valueOf(5000))
                                        .build());
            }
            opcClient.connect().get();
        }catch (Exception e){
            StringWriter sw = PlcUtil.printError(e);
            log.error("connect opcua fail: " + sw);
            clientReturnBean.setIsConnected(false);
        }
        clientReturnBean.setObject(opcClient);
        return clientReturnBean;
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
            Map<String,Object> errorMap = new HashMap<>();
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
                    ParameterBean parameterBean = readDataFromPlcBean.getParameterBeanList().get(i);
                    if (dataValue.getStatusCode().getValue() == 0){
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
                        errorMap.put(parameterBean.getName(),dataValue.getStatusCode());
                        sb.append("read nodeId error: ").append(parameterBean.getName()).append(dataValue.getStatusCode()).append("\t");
                        log.error("read nodeId error: " + dataValue.getStatusCode());
                    }
                }
                if (Objects.equals(sb.toString(),"")){
                    readReturnBean.setReadStatus(true);
                    readReturnBean.setMessage("success");
                    readReturnBean.setReadMap(resultMap);
                }else {
                    readReturnBean.setErrorMap(errorMap);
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
