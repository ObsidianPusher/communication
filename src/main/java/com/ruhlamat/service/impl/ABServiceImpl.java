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
import etherip.EtherNetIP;
import etherip.types.CIPData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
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
    private ExecutorService executorService = Executors.newCachedThreadPool();

    /**
     * 连接plc
     * @param plcBean
     * @return
     */
    @Override
    public ClientReturnBean connectionPlc(PlcBean plcBean) {
        ClientReturnBean clientReturnBean = new ClientReturnBean();
        EtherNetIP etherNetIP = new EtherNetIP(plcBean.getIp(), 0);
        clientReturnBean.setIsConnected(true);
        try {
            etherNetIP.connectTcp();
            clientReturnBean.setIsConnected(true);
        } catch (Exception e){
            log.error("{} connectServer error:{}", etherNetIP, e.getMessage());
            clientReturnBean.setIsConnected(false);
        }
        clientReturnBean.setObject(etherNetIP);
        return clientReturnBean;
    }

    @Override
    public Object reconnectionPlc(Object client) {
        if (client instanceof EtherNetIP){
            try {
                ((EtherNetIP)client).connectTcp();
            } catch (Exception e) {
                log.error("{} connectServer error:{}", client, e.getMessage());
                e.printStackTrace();
            }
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
        if (client instanceof EtherNetIP) {
            EtherNetIP etherNetIP = (EtherNetIP)client;
            JSONObject resultMap = new JSONObject();
            StringBuilder errorMessage = new StringBuilder();
            List<ParameterBean> parameterBeanList = readDataFromPlcBean.getParameterBeanList();
            List<ParameterBean> strParamList = parameterBeanList.stream().filter(parameterBean -> Objects.equals(parameterBean.getDataType(), DataTypeEnum.String.getValue())).collect(Collectors.toList());
            List<ParameterBean> otherParamList = parameterBeanList.stream().filter(parameterBean -> !Objects.equals(parameterBean.getDataType(), DataTypeEnum.String.getValue())).collect(Collectors.toList());
            // 非字符串批量读
            if (!otherParamList.isEmpty()) {
                String[] tagList = new String[otherParamList.size()];
                for (int i=0;i<otherParamList.size();i++){
                    tagList[i] = otherParamList.get(i).getEthernet_name();
                }
                CIPData[] readStringTags = null;
                try {
                    readStringTags = readTagsParallel(etherNetIP, Arrays.asList(tagList));
                    Object value = null;
                    for(int i=0;i<readStringTags.length;i++){
                        CIPData cipData = readStringTags[i];
                        try {
                            switch (cipData.getType()){
                                case BOOL:
                                    value = (cipData.getNumber(0).intValue()==0?0:1);
                                    break;
                                case INT:
                                    value = cipData.getNumber(0).intValue();
                                    break;
                                case REAL:
                                    value = cipData.getNumber(0).floatValue();
                                    break;
                                default:
                                    value = "";
                                    break;
                            }
                        } catch (Exception e) {
                            errorMessage.append("read otherParamList error ").append(e.getMessage()).append("\t");
                            e.printStackTrace();
                        }
                        ParameterBean parameterBean = otherParamList.get(i);
                        resultMap.put(parameterBean.getName(),value);
                    }
                }catch (Exception e){
                    for (int i=0;i<tagList.length;i++){
                        try {
                            CIPData cipData = etherNetIP.readTag(tagList[i]);
                        } catch (Exception ex) {
                            errorMessage.append("read otherParamList error: ").append(tagList[i]).append("\t");
                            log.error("read tag error : " + tagList[i]);
                            ex.printStackTrace();
                        }
                    }
                    log.error("read otherParamList error ");
                    errorMessage.append("read otherParamList error ").append(e.getMessage()).append("\t");
                }
            }
            if (!strParamList.isEmpty()){
                String[] tagList = new String[strParamList.size()];
                for (int i=0;i<strParamList.size();i++){
                    tagList[i] = strParamList.get(i).getEthernet_name();
                }
                CIPData[] readStringTags = null;
                try {
                    readStringTags = readTagsParallel(etherNetIP, Arrays.asList(tagList));
                    for (int i=0;i<readStringTags.length;i++){
                        CIPData cipData = readStringTags[i];
                        String value = null;
                        try {
                            value = cipData.getString().trim();
                        } catch (Exception e) {
                            errorMessage.append("read otherParamList error ").append(e.getMessage()).append("\t");
                            log.error("read tag error : " + tagList[i]);
                            e.printStackTrace();
                        }
                        ParameterBean parameterBean = strParamList.get(i);
                        resultMap.put(parameterBean.getName(),value);
                    }
                }catch (Exception e){
                    for (int i=0;i<tagList.length;i++){
                        try {
                            CIPData cipData = etherNetIP.readTag(tagList[i]);
                        } catch (Exception ex) {
                            errorMessage.append("read otherParamList error: ").append(tagList[i]).append("\t");
                            ex.printStackTrace();
                        }
                    }
                    log.error("read otherParamList error ");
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
     * 多线程读取ab tag
     * @param etherNetIP
     * @param tagList
     * @return
     */
    public CIPData[] readTagsParallel(EtherNetIP etherNetIP,  List<String> tagList) throws ExecutionException, InterruptedException {
        /*
        每个线程处理10个参数读取
         */
        int numThreads = tagList.size() / 10;
        List<Future<CIPData[]>> futures = new ArrayList<>();

        int tagsPerThread = tagList.size() / numThreads;
        int remainingTags = tagList.size() % numThreads;

        try {
            for (int i = 0; i < numThreads; i++) {
                int startIndex = i * tagsPerThread;
                int endIndex = (i + 1) * tagsPerThread;
                if (i == numThreads - 1) {
                    endIndex += remainingTags; // 处理剩余的标签
                }

                List<String> subTagList = tagList.subList(startIndex, endIndex);

                // 使用 submit 方法提交任务，并将 Future 添加到列表中
                futures.add(executorService.submit(() -> etherNetIP.readTags(400, subTagList.toArray(new String[0]))));
            }
            // 汇总结果
            List<CIPData> resultList = new ArrayList<>();
            for (Future<CIPData[]> future : futures) {
                try {
                    CIPData[] result = future.get();
                    if (result != null) {
                        resultList.addAll(Arrays.asList(result));
                    }
                } catch (InterruptedException | ExecutionException e) {
                    e.printStackTrace();
                    throw e;
                }
            }
            // 将 List 转换为数组
            return resultList.toArray(new CIPData[0]);
        } catch (Exception e) {
            e.printStackTrace();
            throw e;
        }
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
        if (client instanceof EtherNetIP){
            EtherNetIP etherNetIP = (EtherNetIP) client;
            result = writeToPlc(etherNetIP, parameterBean);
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
        if (client instanceof EtherNetIP){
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

    private OperateResult writeToPlc(EtherNetIP etherNetIP, ParameterBean parameterBean) {
        OperateResult result = new OperateResult();
        result.IsSuccess = true;
        String value = parameterBean.getValue().toString();
        try {
            CIPData cipData = null;
            switch (Objects.requireNonNull(DataTypeEnum.getValues(parameterBean.getDataType()))){
                case Int16:
                    cipData = new CIPData(CIPData.Type.INT, 1);
                    cipData.set(0,Short.parseShort(value));
                    break;
                case Int32:
                    cipData = new CIPData(CIPData.Type.DINT, 1);
                    cipData.set(0,Integer.parseInt(value));
                    break;
                case Float:
                case Double:
                    cipData = new CIPData(CIPData.Type.REAL,1);
                    cipData.set(0,Float.parseFloat(value));
                    break;
                case String:
                    String tagName = parameterBean.getEthernet_name();
                    cipData = etherNetIP.readTag(tagName);
                    cipData.setString(value);
                    break;
                case Boolean:
                    cipData = new CIPData(CIPData.Type.BOOL,1);
                    if (Objects.equals(value,"1")){
                        cipData.set(0,1);
                    }else {
                        cipData.set(0,0);
                    }
                default:
                    break;
            }
            etherNetIP.writeTag(parameterBean.getEthernet_name(), cipData);
        }catch (Exception e){
            log.error(e.getMessage());
            result.IsSuccess = false;
            result.Message = e.getMessage();
        }
        return result;
    }
}
