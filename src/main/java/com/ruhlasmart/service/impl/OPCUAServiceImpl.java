package com.ruhlasmart.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson2.JSON;
import com.ruhlasmart.bean.*;
import com.ruhlasmart.service.PlcService;
import com.ruhlasmart.util.*;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
import org.eclipse.milo.opcua.sdk.client.api.config.OpcUaClientConfig;
import org.eclipse.milo.opcua.sdk.client.api.identity.AnonymousProvider;
import org.eclipse.milo.opcua.sdk.client.api.identity.UsernameProvider;
import org.eclipse.milo.opcua.stack.core.security.SecurityPolicy;
import org.eclipse.milo.opcua.stack.core.types.builtin.*;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UInteger;
import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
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
        JSONObject resultMap = new JSONObject();
        ReadReturnBean readReturnBean = new ReadReturnBean();
        readReturnBean.setReadStatus(false);
        int readNum = 0;
        if (readDataFromPlcBean.getClient() instanceof OpcUaClient){
            Map<String,Object> errorMap = new HashMap<>();
            try {
                // 批量参数列表读取
                List<NodeId> nodeIdList = new ArrayList<>();
                // 批量参数列表读取
                List<ParameterBean> nodeIdParameterBeanList = new ArrayList<>();
                // 存放结构体读取数据
                List<NodeId> nodeIdStructList = new ArrayList<>();
                Map<NodeId, Integer> structGroup = new HashMap<>();
                // 存放结构体数据 及其参数列表
                List<OpcUaNodeIdBean> opcUaNodeIdBeans = new ArrayList<>();
                List<ParameterBean> parameterBeans = readDataFromPlcBean.getParameterBeanList();
                parameterBeans.forEach(parameterBean ->{
                    NodeId nodeId;
                    if (StringUtils.hasLength(parameterBean.getStruct())){
                        // 按结构体区分 如果结构体有值 则按结构体去读取数据
                        nodeId = new NodeId(parameterBean.getNamespace(),parameterBean.getStruct());
                        if (!nodeIdStructList.contains(nodeId)){
                            nodeIdStructList.add(nodeId);
                            // 按顺序排放 nodeId 和对应的 parameterStructList
                            List<ParameterBean> parameterList = parameterBeans.stream()
                                    .filter((ParameterBean parameter) -> parameterBean.getStruct().equals(parameter.getStruct()))
                                    .sorted(Comparator.comparing(ParameterBean :: getSort))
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
                if (!nodeIdList.isEmpty()){
                    // 单个读取 处理返回值
                    List<DataValue> readDataValueList = opcUaClient.readValues(0.0, TimestampsToReturn.Both,nodeIdList).get();
                    for (int i = 0;i < readDataValueList.size();i++){
                        DataValue dataValue = readDataValueList.get(i);
                        ParameterBean parameterBean = nodeIdParameterBeanList.get(i);
                        if (null != dataValue.getStatusCode() && dataValue.getStatusCode().getValue() == 0){
                            readNum++;
                            if (Objects.equals(dataValue.getValue().getValue(),true)){
                                resultMap.put(parameterBean.getName(),1);
                            }else if (Objects.equals(dataValue.getValue().getValue(),false)){
                                resultMap.put(parameterBean.getName(),0);
                            }else {
                                Object value = null;
                                switch (Objects.requireNonNull(DataTypeEnum.getValues(parameterBean.getDataType()))){
                                    case Int:
                                    case UInt:
                                    case Int8:
                                    case UInt8:
                                    case Int16:
                                    case UInt16:
                                    case Int32:
                                    case UInt32:
                                        value = Integer.parseInt(dataValue.getValue().getValue().toString());
                                        break;
                                    case Float:
                                        value = Float.valueOf(dataValue.getValue().getValue().toString());
                                        break;
                                    case Double:
                                        value = Double.valueOf(dataValue.getValue().getValue().toString());
                                        break;
                                    default:
                                        value = String.valueOf(dataValue.getValue().getValue()).replaceAll("\u0000","").trim();
                                        break;
                                }
                                resultMap.put(parameterBean.getName(),value);
                            }
                        }else {
                            errorMap.put(parameterBean.getStruct(),dataValue.getStatusCode());
                            sb.append("read nodeId error: ").append(parameterBean.getName()).append(dataValue.getStatusCode()).append("\t");
                        }
                    }
                }
                if (!nodeIdStructList.isEmpty()){
                    // 批量读取 处理返回值
                    List<DataValue> readDataValueList = opcUaClient.readValues(0.0, TimestampsToReturn.Both, nodeIdStructList).get();
                    for (int i = 0;i < readDataValueList.size();i++){
                        readNum++;
                        // 获取对应结构体的参数列表
                        DataValue dataValue = readDataValueList.get(i);
                        OpcUaNodeIdBean opcUaNodeIdBean = opcUaNodeIdBeans.get(i);
                        List<ParameterBean> parameterBeanList = opcUaNodeIdBean.getParameterBeanList();
                        NodeId structNodeId = opcUaNodeIdBean.getNodeId();
                        if (null != dataValue.getStatusCode() && dataValue.getStatusCode().getValue() == 0){
                            readNum++;
                            Object value = dataValue.getValue().getValue();
                            if (value instanceof ExtensionObject){
                                // 结构体
                                readPlc(resultMap, errorMap, sb, parameterBeanList, structNodeId, (ExtensionObject) value);
                            }else {
                                // 结构体数组
                                ExtensionObject[] objList = (ExtensionObject[]) value;
                                Map<Integer, List<ParameterBean>> paramBeanGroupMap = parameterBeanList.stream().collect(Collectors.groupingBy(ParameterBean :: getArrayGroup));
                                for (int j = 0; j < objList.length; j++){
                                    ExtensionObject obj = objList[j];
                                    List<ParameterBean> parameterBeanGroup = paramBeanGroupMap.get(j);
                                    if (!CollectionUtils.isEmpty(parameterBeanGroup)){
                                        List<ParameterBean> parameterList = parameterBeanGroup.stream().sorted(Comparator.comparing(ParameterBean :: getSort)).collect(Collectors.toList());
                                        readPlc(resultMap, errorMap, sb, parameterList, structNodeId, obj);
                                    }
                                }
                            }
                        }else {
                            errorMap.put(String.valueOf(structNodeId.getIdentifier()),"读取出错，code:"+ dataValue.getStatusCode());
                            sb.append("read nodeId error: ").append(structNodeId.getIdentifier()).append(dataValue.getStatusCode()).append("\t");
                        }
                    }
                }
                if (readNum > 0){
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

    private static void readPlc(JSONObject resultMap, Map<String, Object> errorMap, StringBuilder sb, List<ParameterBean> parameterBeanList, NodeId structNodeId, ExtensionObject value) {
        ByteString body = (ByteString) value.getBody();
        byte[] bytes = body.bytes();
        Integer isArraySort = null;
        // 遍历参数列表 将返回的结构体的值与参数列表对应
        for (int j = 0; j < parameterBeanList.size(); j++){
            ParameterBean parameterBean = parameterBeanList.get(j);
            if (null == bytes || bytes.length == 0){
                errorMap.put(String.valueOf(structNodeId.getIdentifier()), "byte数组为空");
                sb.append("read nodeId error: ").append(structNodeId.getIdentifier()).append("byte数组为空").append("\t");
                break;
            }
            if (!Objects.equals(isArraySort,parameterBean.getIsArraySort()) && parameterBean.getIsArraySort() != null){
                bytes = Arrays.copyOfRange(bytes, 4, bytes.length);
            }
            isArraySort = parameterBean.getIsArraySort();
            // 解析byte数组
            try {
                bytes = bytesToObj(resultMap, bytes, parameterBean);
            }catch (Exception e){
                if (e instanceof ArrayIndexOutOfBoundsException){
                    errorMap.put(String.valueOf(structNodeId.getIdentifier()),"解析数组越界");
                } else {
                    errorMap.put(String.valueOf(structNodeId.getIdentifier()),"数组解析失败");
                }
            }
        }
    }

    /**
     * 方法描述: opcuabyte转对应类型
     * 创建时间: 2022/11/23 11:34
     * @author: jinchf
     * 修改历史: Who When What ---------- ------------- -----------------------------------
     *
     * @param resultMap
 * @param bytes
 * @param parameterBean
     * @return byte[]
     */
    private static byte[] bytesToObj(JSONObject resultMap, byte[] bytes, ParameterBean parameterBean) {
        switch (Objects.requireNonNull(DataTypeEnum.getValues(parameterBean.getDataType()))){
            case Int8:
                // int 读2位
                byte[] int8Byte = Arrays.copyOfRange(bytes, 0, 1);
                // 解析int
                ParameterBean parameterBeanInt8 = new ParameterBean();
                parameterBeanInt8.setDataType(DataTypeEnum.Int8.getValue());
                parameterBeanInt8.setIsBigEndian(parameterBean.getIsBigEndian());
                resultMap.put(parameterBean.getName(), Integer.parseInt(PlcUtil.typeConversion(parameterBeanInt8,int8Byte).toString()));
                if (1 < bytes.length){
                    bytes = Arrays.copyOfRange(bytes, 1, bytes.length);
                }
                break;
            case Int16:
                // int 读2位
                byte[] int16Byte = Arrays.copyOfRange(bytes, 0, 2);
                // 解析int
                ParameterBean parameterBeanInt16 = new ParameterBean();
                parameterBeanInt16.setDataType(DataTypeEnum.Int16.getValue());
                parameterBeanInt16.setIsBigEndian(parameterBean.getIsBigEndian());
                resultMap.put(parameterBean.getName(), Integer.parseInt(PlcUtil.opcUaTypeConversion(parameterBeanInt16,int16Byte).toString()));
                if (2 < bytes.length){
                    bytes = Arrays.copyOfRange(bytes, 2, bytes.length);
                }
                break;
            case Int32:
                // dint 读4位
                byte[] int32Byte = Arrays.copyOfRange(bytes, 0, 4);
                // 解析dint
                ParameterBean parameterBeanInt32 = new ParameterBean();
                parameterBeanInt32.setDataType(DataTypeEnum.Int32.getValue());
                parameterBeanInt32.setIsBigEndian(parameterBean.getIsBigEndian());
                resultMap.put(parameterBean.getName(), Integer.parseInt(PlcUtil.opcUaTypeConversion(parameterBeanInt32,int32Byte).toString()));
                if (4 <  bytes.length){
                    bytes = Arrays.copyOfRange(bytes, 4, bytes.length);
                }
                break;
            case Float:
            case Double:
                // float 读4位
                byte[] floatByte = Arrays.copyOfRange(bytes, 0, 4);
                // 解析float
                ParameterBean length = new ParameterBean();
                length.setDataType(DataTypeEnum.Float.getValue());
                resultMap.put(parameterBean.getName(), Float.parseFloat(PlcUtil.opcUaTypeConversion(length,floatByte).toString()));
                if (4 <  bytes.length){
                    bytes = Arrays.copyOfRange(bytes, 4, bytes.length);
                }
                break;
            case String:
                // 如果是String 按顺序读4位 拿实际长度   根据实际长度 再往后拿几位 转string
                byte[] strLengthByte = Arrays.copyOfRange(bytes, 0, 4);
                // 解析字符串长度
                int strLength = (strLengthByte[0] & 0xFF) | (strLengthByte[1] & 0xFF) | (strLengthByte[2] & 0xFF)| (strLengthByte[3] & 0xFF);
                bytes = Arrays.copyOfRange(bytes, 4, bytes.length);
                if (0 != strLength){
                    // 截取对应长度转为string
                    byte[] strByte = Arrays.copyOfRange(bytes, 0, strLength);
                    // 截取前后空格
                    resultMap.put(parameterBean.getName(), new String(strByte).replaceAll("\u0000","").trim());
                }else {
                    resultMap.put(parameterBean.getName(), "");
                }
                if (strLength < bytes.length){
                    bytes = Arrays.copyOfRange(bytes, strLength, bytes.length);
                }
                break;
            case Boolean:
                // 如果是布尔类型 按顺序 读1位
                Integer b = Integer.parseInt(String.valueOf(bytes[0]));
                resultMap.put(parameterBean.getName(), b);
                // 截取剩下的
                if (1 < bytes.length){
                    bytes = Arrays.copyOfRange(bytes, 1, bytes.length);
                }
                break;
            default:
                break;
        }
        return bytes;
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
            List<NodeId> nodeIdList = new ArrayList<>();
            List<DataValue> dataValueList = new ArrayList<>();
            for (ParameterBean parameterBean : parameterBeanList){
                NodeId nodeId = new NodeId(parameterBean.getNamespace(),parameterBean.getIdentifier());
                Object value = PlcUtil.setValue(parameterBean);
                DataValue dataValue = new DataValue(new Variant(value), null, null);
                nodeIdList.add(nodeId);
                dataValueList.add(dataValue);
            }
            statusCodeList = opcUaClient.writeValues(nodeIdList,dataValueList).get();
        }catch (Exception e){
            StringWriter sw = PlcUtil.printError(e);
            log.error("write opcua data error:" + sw);
        }
        return statusCodeList;
    }

    @Override
    public String getCode() {
        return PlcServiceCodeEnum.OPCUA.protocolName();
    }
}
