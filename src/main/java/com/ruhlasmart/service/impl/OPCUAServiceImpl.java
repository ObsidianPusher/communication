package com.ruhlasmart.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.ruhlasmart.bean.*;
import com.ruhlasmart.enums.EnctyptionEnum;
import com.ruhlasmart.service.PlcService;
import com.ruhlasmart.util.*;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
import org.eclipse.milo.opcua.sdk.client.api.identity.IdentityProvider;
import org.eclipse.milo.opcua.sdk.client.api.identity.UsernameProvider;
import org.eclipse.milo.opcua.stack.core.types.builtin.*;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UInteger;
import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.io.StringWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.KeyPair;
import java.security.cert.X509Certificate;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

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
    @Value("${plc.cert.path:}")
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
            KeyStoreLoader loader = new KeyStoreLoader().load(securityTempDir, plcBean.getCertPassword(), plcBean.getIp(), plcBean.getCertName());

            OpcUaClientBean opcUaClientBean = new OpcUaClientBean();
            opcUaClientBean.setEndpointUrl(plcBean.getEndpointUrl());
            opcUaClientBean.setSecurityPolicy(EnctyptionEnum.getEnctyption(plcBean.getEncryption()));
            if (plcBean.getOpcuaEnableLogin() == 1) {
                IdentityProvider identityProvider = new UsernameProvider(plcBean.getUserName(), plcBean.getPassword());
                opcUaClientBean.setIdentityProvider(identityProvider);
            }
            X509Certificate clientCertificate;
            KeyPair clientKeyPair;
            if (plcBean.getOpcuaEnableCertificate() == 1) {
                clientCertificate = loader.getClientCertificate();
                clientKeyPair = loader.getClientKeyPair();
            } else {
                clientKeyPair = null;
                clientCertificate = null;
            }

            opcClient = OpcUaClient.create(opcUaClientBean.getEndpointUrl(),
                    endpoints ->
                            endpoints.stream()
                                    .filter(e -> e.getSecurityPolicyUri().equals(opcUaClientBean.getSecurityPolicy()))
                                    .findFirst(),
                    configBuilder ->
                            configBuilder
                                    .setApplicationName(LocalizedText.english("opcua"))
                                    .setApplicationUri("urn:JavaClient")
                                    .setCertificate(clientCertificate)
                                    .setKeyPair(clientKeyPair)
                                    //访问方式
                                    .setIdentityProvider(opcUaClientBean.getIdentityProvider())
                                    .setRequestTimeout(UInteger.valueOf(5000))
                                    .build());
            opcClient.connect().get();
        } catch (Exception e) {
            String sw = PlcUtil.printError(e);
            log.error("connect opcua fail: " + sw);
            clientReturnBean.setIsConnected(false);
        }
        log.info("连接成功");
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
        JSONObject resultMap = new JSONObject();
        ReadReturnBean readReturnBean = new ReadReturnBean();
        readReturnBean.setReadStatus(false);
        int readNum = 0;
        if (readDataFromPlcBean.getClient() instanceof OpcUaClient){
            Map<String,Object> errorMap = new HashMap<>(8);
            try {
                // 批量参数列表读取
                List<NodeId> nodeIdList = new ArrayList<>();
                // 批量参数列表读取
                List<ParameterBean> nodeIdParameterBeanList = new ArrayList<>();
                // 存放结构体读取数据
                List<NodeId> nodeIdStructList = new ArrayList<>();
                // 存放结构体数据 及其参数列表
                List<OpcUaNodeIdBean> opcUaNodeIdBeans = new ArrayList<>();
                List<ParameterBean> parameterBeans = readDataFromPlcBean.getParameterBeanList();
                parameterBeans.forEach(parameterBean ->{
                    NodeId nodeId;
                    if (StringUtils.hasLength(parameterBean.getStruct())){
                        // 按结构体区分 如果结构体有值 则按结构体去读取数据
                        nodeId = new NodeId(parameterBean.getNamespace(), parameterBean.getStruct());
                        if (!nodeIdStructList.contains(nodeId)){
                            nodeIdStructList.add(nodeId);
                            // 按顺序排放 nodeId 和对应的 parameterStructList
                            List<ParameterBean> parameterList = parameterBeans.stream()
                                    .filter((ParameterBean parameter) -> parameterBean.getStruct().equals(parameter.getStruct()))
                                    .sorted(Comparator.comparing(ParameterBean::getSort).thenComparing(ParameterBean::getIsArraySort))
                                    .collect(Collectors.toList());
                            // 写入对象
                            OpcUaNodeIdBean opcUaNodeIdBean = new OpcUaNodeIdBean()
                                    .setNodeId(nodeId)
                                    .setParameterBeanList(parameterList);
                            opcUaNodeIdBeans.add(opcUaNodeIdBean);
                        }
                    }else {
                        // 不按结构体去读 单个读取
                        nodeId = new NodeId(parameterBean.getNamespace(),parameterBean.getIdentifier());
                        nodeIdList.add(nodeId);
                        nodeIdParameterBeanList.add(parameterBean);
                    }
                });

                OpcUaClient opcUaClient = (OpcUaClient) readDataFromPlcBean.getClient();
                StringBuilder sb = new StringBuilder();
                // 标签读取 处理返回值
                if (!nodeIdList.isEmpty()) {
                    // 单个读取 处理返回值
                    int readMaxSiz = 200;
                    List<NodeId> nodeIdListSub;
                    if (nodeIdList.size() > readMaxSiz) {
                        int flagValue = BigDecimal.valueOf(nodeIdList.size()).divide(BigDecimal.valueOf(readMaxSiz), 0, RoundingMode.CEILING).intValue();
                        for (int flag = 0; flag < flagValue; flag++) {
                            if ((flag + 1) * readMaxSiz > nodeIdList.size()) {
                                nodeIdListSub = nodeIdList.subList(flag * readMaxSiz, nodeIdList.size());
                            } else {
                                nodeIdListSub = nodeIdList.subList(flag * readMaxSiz, (flag + 1) * readMaxSiz);
                            }
                            List<DataValue> readDataValueList = opcUaClient.readValues(0.0, TimestampsToReturn.Both, nodeIdListSub).get();
                            for (int i = 0; i < readDataValueList.size(); i++) {
                                DataValue dataValue = readDataValueList.get(i);
                                ParameterBean parameterBean = nodeIdParameterBeanList.get(flag * readMaxSiz + i);
                                readNum = readOpcUa(resultMap, readNum, errorMap, sb, dataValue, parameterBean);
                            }
                        }
                    } else {
                        List<DataValue> readDataValueList = opcUaClient.readValues(0.0, TimestampsToReturn.Both, nodeIdList).get();
                        for (int i = 0; i < readDataValueList.size(); i++) {
                            DataValue dataValue = readDataValueList.get(i);
                            ParameterBean parameterBean = nodeIdParameterBeanList.get(i);
                            readNum = readOpcUa(resultMap, readNum, errorMap, sb, dataValue, parameterBean);
                        }
                    }
                }
                if (!nodeIdStructList.isEmpty()) {
                    // 批量读取 处理返回值
                    List<DataValue> readDataValueList = opcUaClient.readValues(0.0, TimestampsToReturn.Both, nodeIdStructList).get();
                    for (int i = 0; i < readDataValueList.size(); i++) {
                        readNum++;
                        // 获取对应结构体的参数列表
                        DataValue dataValue = readDataValueList.get(i);
                        OpcUaNodeIdBean opcUaNodeIdBean = opcUaNodeIdBeans.get(i);
                        List<ParameterBean> parameterBeanList = opcUaNodeIdBean.getParameterBeanList();
                        NodeId structNodeId = opcUaNodeIdBean.getNodeId();
                        if (null != dataValue.getStatusCode() && dataValue.getStatusCode().getValue() == 0) {
                            readNum++;
                            Object value = dataValue.getValue().getValue();
                            if (value instanceof ExtensionObject) {
                                // 结构体
                                PlcUtil.readPlc(resultMap, errorMap, sb, parameterBeanList, structNodeId, (ExtensionObject) value);
                            } else if (value instanceof ExtensionObject[]) {
                                // 结构体数组
                                ExtensionObject[] objList = (ExtensionObject[]) value;
                                Map<Integer, List<ParameterBean>> paramBeanGroupMap = parameterBeanList.stream().collect(Collectors.groupingBy(ParameterBean::getArrayGroup));
                                for (int j = 0; j < objList.length; j++) {
                                    ExtensionObject obj = objList[j];
                                    List<ParameterBean> parameterBeanGroup = paramBeanGroupMap.get(j);
                                    if (!CollectionUtils.isEmpty(parameterBeanGroup)) {
                                        List<ParameterBean> parameterList = parameterBeanGroup.stream().sorted(Comparator.comparing(ParameterBean::getSort)).collect(Collectors.toList());
                                        PlcUtil.readPlc(resultMap, errorMap, sb, parameterList, structNodeId, obj);
                                    }
                                }
                            } else if (value instanceof Boolean[]) {
                                try {
                                    ArrayProcessor.processArray((Boolean[]) value, parameterBeanList, resultMap, b -> b ? 1 : 0);
                                } catch (Exception e) {
                                    PlcUtil.printError(e);
                                }
                            } else if (value instanceof Integer[]) {
                                try {
                                    ArrayProcessor.processArray((Integer[]) value, parameterBeanList, resultMap, Function.identity());
                                } catch (Exception e) {
                                    PlcUtil.printError(e);
                                }
                            } else if (value instanceof Float[]) {
                                try {
                                    ArrayProcessor.processArray((Float[]) value, parameterBeanList, resultMap, Function.identity());
                                } catch (Exception e) {
                                    PlcUtil.printError(e);
                                }
                            } else if (value instanceof Short[]) {
                                try {
                                    ArrayProcessor.processArray((Short[]) value, parameterBeanList, resultMap, Function.identity());
                                } catch (Exception e) {
                                    PlcUtil.printError(e);
                                }
                            }
                        } else {
                            errorMap.put(String.valueOf(structNodeId.getIdentifier()), "读取出错，code:" + dataValue.getStatusCode());
                            sb.append("read nodeId error: ").append(structNodeId.getIdentifier()).append(dataValue.getStatusCode()).append("\t");
                        }
                    }
                }
                if (sb.length() == 0){
                    readReturnBean.setReadStatus(true);
                    readReturnBean.setMessage("success");
                    readReturnBean.setReadMap(resultMap);
                }else {
                    readReturnBean.setErrorMap(errorMap);
                    readReturnBean.setMessage(sb.toString());
                }
            }catch (Exception e){
                String sw = PlcUtil.printError(e);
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
            OpcUaClient opcUaClient = (OpcUaClient) client;
            if (opcUaClient == null) {
                log.error("opcUa Invalid client, client is null");
                throw new IllegalArgumentException("opcUa Invalid client, client is null");
            }
            if (parameterBean.getNamespace() == null || parameterBean.getIdentifier() == null) {
                log.error("parameter param Invalid. " + parameterBean);
                throw new IllegalArgumentException("parameter param Invalid" + parameterBean);
            }
            NodeId nodeId = new NodeId(parameterBean.getNamespace(),parameterBean.getIdentifier());
            Object value = PlcUtil.setValue(parameterBean);
            DataValue dataValue = new DataValue(new Variant(value),null,null);
            statusCode = opcUaClient.writeValue(nodeId, dataValue).get(10, TimeUnit.SECONDS);
        } catch (Exception e){
            log.error("write opcua data error.", e);
            PlcUtil.printError(e);
        }
        return statusCode;
    }

    /**
     * 批量写入plc
     * @param client
     * @param parameterBeanList
     * @return
     */
    @Override
    public Object writeDataListToPlc(Object client, List<ParameterBean> parameterBeanList) {
        List<StatusCode> statusCodeList = null;
        try {
            OpcUaClient opcUaClient = (OpcUaClient) client;
            if (opcUaClient == null) {
                log.error("opcUa Invalid client, client is null");
                throw new IllegalArgumentException("opcUa Invalid client, client is null");
            }
            List<NodeId> nodeIdList = new ArrayList<>();
            List<DataValue> dataValueList = new ArrayList<>();
            for (ParameterBean parameterBean : parameterBeanList) {
                NodeId nodeId = new NodeId(parameterBean.getNamespace(), parameterBean.getIdentifier());
                Object value = PlcUtil.setValue(parameterBean);
                DataValue dataValue = new DataValue(new Variant(value), null, null);
                nodeIdList.add(nodeId);
                dataValueList.add(dataValue);
            }
            if (nodeIdList.isEmpty()) {
                log.error("nodeIdList is Empty");
                throw new IllegalArgumentException("nodeIdList is Empty");
            }
            statusCodeList = opcUaClient.writeValues(nodeIdList, dataValueList).get(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.error("write opcua data error", e);
            PlcUtil.printError(e);
        }
        return statusCodeList;
    }

    @Override
    public String getCode() {
        return PlcServiceCodeEnum.OPCUA.protocolName();
    }

    private int readOpcUa(JSONObject resultMap, int readNum, Map<String, Object> errorMap, StringBuilder sb, DataValue dataValue, ParameterBean parameterBean) {
        if (null != dataValue.getStatusCode() && dataValue.getStatusCode().getValue() == 0) {
            readNum++;
            Object value;
            try {
                value = PlcUtil.setOpcUaValue(parameterBean, dataValue);
            } catch (Exception e) {
                log.error("-=-=Wrong point： {}", parameterBean.getName());
                throw new RuntimeException("-=ERROR", e);
            }
            resultMap.put(parameterBean.getName(), value);
        } else {
            errorMap.put(parameterBean.getStruct(), dataValue.getStatusCode());
            sb.append("read nodeId error: ").append(parameterBean.getName()).append(dataValue.getStatusCode()).append("\t");
        }
        return readNum;
    }
}
