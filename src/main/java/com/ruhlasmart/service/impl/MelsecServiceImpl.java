package com.ruhlasmart.service.impl;

import HslCommunication.Core.Types.OperateResult;
import HslCommunication.Core.Types.OperateResultExOne;
import HslCommunication.Profinet.Melsec.MelsecMcNet;
import com.alibaba.fastjson.JSONObject;
import com.ruhlasmart.bean.*;
import com.ruhlasmart.service.PlcService;
import com.ruhlasmart.util.DataTypeEnum;
import com.ruhlasmart.util.PlcServiceCodeEnum;
import com.ruhlasmart.util.PlcUtil;
import com.ruhlasmart.util.Utility;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：communication
 * 类 名 称：MelsecServiceImpl
 * 创建时间：2022/8/11 10:26
 *
 * @author ：jinchf
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * jinchf 2022/8/11 create
 */
@Service
@Slf4j
public class MelsecServiceImpl  implements PlcService {

    private static final String STRING = "String";
    private static final String OTHER = "Other";
    private static final Integer MAX = 900;
    private static final Integer Other_MAX = 100;

    @Override
    public ClientReturnBean connectionPlc(PlcBean plcBean) {
        ClientReturnBean clientReturnBean = new ClientReturnBean();
        MelsecMcNet melsecMcNet = new MelsecMcNet();
        melsecMcNet.setIpAddress(plcBean.getIp());
        melsecMcNet.setPort(plcBean.getPort());
        clientReturnBean.setIsConnected(true);
        try {
            OperateResult result = melsecMcNet.ConnectServer();
            if (!result.IsSuccess){
                clientReturnBean.setIsConnected(false);
                log.error("ip:"+plcBean.getIp()+"；端口:"+plcBean.getPort()+":"+result.ToMessageShowString());
            }
        }catch (Exception e){
            e.printStackTrace();
            clientReturnBean.setIsConnected(false);
        }
        clientReturnBean.setObject(melsecMcNet);
        return clientReturnBean;
    }

    @Override
    public Object reconnectionPlc(Object melsecMcNet) {
        if (melsecMcNet instanceof MelsecMcNet){
            ((MelsecMcNet) melsecMcNet).ConnectServer();
            return melsecMcNet;
        }else {
            log.error("not MelsecMcNet client");
            return null;
        }
    }

    @Override
    public ReadReturnBean readDataFromPlc(ReadDataFromPlcBean readDataFromPlcBean) {
        Object client = readDataFromPlcBean.getClient();
        Map<String,ReadBean> melsecReadMap = readDataFromPlcBean.getMelsecReadMap();
        ReadReturnBean readReturnBean = new ReadReturnBean();
        readReturnBean.setReadStatus(false);
        if (client instanceof MelsecMcNet){
            MelsecMcNet melsecMcNet = (MelsecMcNet) client;
            JSONObject resultMap = new JSONObject();
            StringBuilder sb = new StringBuilder();
            for (String key : melsecReadMap.keySet()){
                ReadBean readBean = melsecReadMap.get(key);
                List<String> tagsList = readBean.getTagsList();
                List<Short> numberList = readBean.getNumberList();
                List<ParameterBean> dbAddressValue = readBean.getDbAddressValue();
                if (Objects.equals(key,OTHER)){
                    int max = 0;
                    short[] numbers = {};
                    String[] tags = {};
                    List<ParameterBean> list = new ArrayList<>();
                    for (int i=0;i<numberList.size();i++){
                        max += numberList.get(i);
                        numbers = Utility.addShort(numbers,numberList.get(i));
                        tags = Utility.addString(tags,tagsList.get(i));
                        list.add(dbAddressValue.get(i));
                        if (max > Other_MAX || i == numberList.size() - 1){
                            readOtherTag(melsecMcNet, Arrays.asList(tags),numbers,list,resultMap,sb);
                            max = 0;
                            list = new ArrayList<>();
                            tags = new String[]{};
                            numbers = new short[]{};
                        }
                    }
                }
            }
            for (String key : melsecReadMap.keySet()){
                ReadBean readBean = melsecReadMap.get(key);
                List<String> tagsList = readBean.getTagsList();
                List<Short> numberList = readBean.getNumberList();
                List<ParameterBean> dbAddressValue = readBean.getDbAddressValue();
                if (!Objects.equals(key,OTHER)) {
                    int max = 0;
                    short[] numbers = {};
                    String[] tags = {};
                    List<ParameterBean> list = new ArrayList<>();
                    for (int i=0;i<numberList.size();i++){
                        max += numberList.get(i);
                        numbers = Utility.addShort(numbers,numberList.get(i));
                        tags = Utility.addString(tags,tagsList.get(i));
                        list.add(dbAddressValue.get(i));
                        if (max > MAX || i == numberList.size() - 1){
                            readStringTag(melsecMcNet, tags,numbers,list,resultMap,sb);
                            max = 0;
                            list = new ArrayList<>();
                            tags = new String[]{};
                            numbers = new short[]{};
                        }
                    }
                }
            }

            if (Objects.equals(sb.toString(),"")){
                readReturnBean.setReadStatus(true);
                readReturnBean.setReadMap(resultMap);
                readReturnBean.setMessage("success");
            }else {
                readReturnBean.setMessage(sb.toString());
            }
        }else {
            readReturnBean.setMessage("not MelsecMcNet client");
            log.error("not MelsecMcNet client");
        }
        return readReturnBean;
    }

    /**
     * 读string tag
     * @param melsecMcNet
     * @param tags
     * @param numbers
     * @param list
     * @param resultMap
     * @param sb
     */
    private void readStringTag(MelsecMcNet melsecMcNet, String[] tags, short[] numbers, List<ParameterBean> list, Map<String, Object> resultMap, StringBuilder sb) {
        OperateResultExOne<byte[]> operateResultExOne = melsecMcNet.ReadRandom(tags, numbers);
        if (operateResultExOne.IsSuccess){
            byte[] buffer = operateResultExOne.Content;
            int start = 0;
            for (int i=0;i<numbers.length;i++){
                try {
                    int length = numbers[i]*2;
                    byte[] bytes = new byte[length];
                    System.arraycopy(buffer,start,bytes,0,length);
                    start += length;
                    ParameterBean parameterBean = list.get(i);
                    Object value = PlcUtil.melsecTypeConversion(parameterBean,bytes);
                    value = value.toString().replaceAll("\u0000", "").trim();
                    resultMap.put(parameterBean.getName(),value);
                }catch (Exception e){
                    e.printStackTrace();
                }
            }
        }else {
            sb.append("read error :").append(operateResultExOne.Message);
            log.error("read error :" + operateResultExOne.Message);
        }
    }

    /**
     * 读 其他 tag
     * @param tagsList
     * @param numbers
     * @param dbAddressValue
     * @param resultMap
     * @param sb
     */
    private void readOtherTag(MelsecMcNet melsecMcNet, List<String> tagsList, short[] numbers, List<ParameterBean> dbAddressValue, JSONObject resultMap, StringBuilder sb) {
        OperateResultExOne<byte[]> operateResultExOne = melsecMcNet.ReadRandom(tagsList.toArray(new String[0]), numbers);
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        if (operateResultExOne.IsSuccess){
            byte[] buffer = operateResultExOne.Content;
            int start = 0;
            for (int i=0;i<numbers.length;i++){
                try {
                    int length = numbers[i] * 2;
                    byte[] bytes = new byte[length];
                    System.arraycopy(buffer,start,bytes,0,length);
                    start += length;
                    ParameterBean parameterBean = dbAddressValue.get(i);
                    Object value = PlcUtil.melsecTypeConversion(parameterBean, bytes);
                    if (value instanceof Float && parameterBean.getMaxDecimal() != null) {
                        BigDecimal b = BigDecimal.valueOf((double) (Float) value);
                        value = b.setScale(parameterBean.getMaxDecimal(), RoundingMode.HALF_UP).floatValue();
                    }
                    resultMap.put(parameterBean.getName(),value);
                }catch (Exception e){
                    e.printStackTrace();
                }
            }
        }else {
            sb.append("read error:").append(operateResultExOne.Message).append("\t");
            log.error("read error:" + operateResultExOne.Message);
        }
    }

    @Override
    public OperateResult writeDataToPlc(Object client, ParameterBean parameterBean) {
        OperateResult result = null;
        if (client instanceof MelsecMcNet){
            MelsecMcNet melsecMcNet = (MelsecMcNet) client;
            result = writeToPlc(melsecMcNet,parameterBean);
            return result;
        }else {
            log.error("not melsecMcNet client");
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
        if (client instanceof MelsecMcNet){
            operateResultList = new ArrayList<>();
            for (ParameterBean parameterBean : parameterBeanList){
                OperateResult result = writeDataToPlc(client, parameterBean);
                operateResultList.add(result);
            }
        }
        return operateResultList;
    }

    /**
     * 写入plc
     * @param melsecMcNet
     * @param parameterBean
     * @return
     */
    private OperateResult writeToPlc(MelsecMcNet melsecMcNet, ParameterBean parameterBean){
        OperateResult result = new OperateResult();
        switch (DataTypeEnum.getValues(parameterBean.getDataTypeId())){
            case Int8:
            case Int16:
                result = melsecMcNet.Write(parameterBean.getAddress(), Utility.numberToByteArr(Integer.parseInt(parameterBean.getValue().toString()),parameterBean.getIsBigEndian()==1?true:false,2));
                break;
            case Int32:
                result = melsecMcNet.Write(parameterBean.getAddress(),Integer.parseInt(parameterBean.getValue().toString()));
                break;
            case Float:
                result = melsecMcNet.Write(parameterBean.getAddress(),Float.parseFloat(parameterBean.getValue().toString()));
                break;
            case String:
                byte[] bytes = new byte[parameterBean.getSize() * 2];
                byte[] strBytes = parameterBean.getValue().toString().getBytes(StandardCharsets.UTF_8);
                for (int i=0;i<strBytes.length;i++){
                    bytes[i] = strBytes[i];
                }
                result = melsecMcNet.Write(parameterBean.getAddress(),bytes);
                break;
            case Boolean:
                result = melsecMcNet.Write(parameterBean.getAddress(),Utility.numberToByteArr(Integer.parseInt(parameterBean.getValue().toString()),false,2));
            default:
                break;
        }
        return result;
    }

    @Override
    public String getCode() {
        return PlcServiceCodeEnum.MELSEC.protocolName();
    }
}
