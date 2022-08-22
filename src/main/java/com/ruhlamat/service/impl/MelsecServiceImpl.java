package com.ruhlamat.service.impl;

import HslCommunication.Core.Types.OperateResult;
import HslCommunication.Profinet.Melsec.MelsecMcNet;
import com.ruhlamat.bean.ParameterBean;
import com.ruhlamat.bean.PlcBean;
import com.ruhlamat.bean.ReadBean;
import com.ruhlamat.service.PlcService;
import com.ruhlamat.util.PlcServiceCodeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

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



    @Override
    public Object connectionPlc(PlcBean plcBean) {
        MelsecMcNet melsecMcNet = new MelsecMcNet();
        melsecMcNet.setIpAddress(plcBean.getIp());
        melsecMcNet.setPort(plcBean.getPort());
        melsecMcNet.ConnectServer();
        return melsecMcNet;
    }

    @Override
    public Object reconnectionPlc(Object melsecMcNet) {
        if (melsecMcNet instanceof MelsecMcNet){
            ((MelsecMcNet) melsecMcNet).ConnectServer();
            return melsecMcNet;
        }else {
            log.error("not melsecMcNet client");
            return null;
        }
    }

    @Override
    public Map<String, Object> readDataFromPlc(Object client, List<ParameterBean> parameterBeanList) {
        Map<String,Object> resultMap = new HashMap<>();
//        for (String key : stringReadBeanMap.keySet()){
//            ReadBean readBean = stringReadBeanMap.get(key);
//            List<String> tagsList = readBean.getTagsList();
//            List<Short> numberList = readBean.getNumberList();
//            List<ParameterBean> dbAddressValue = readBean.getDbAddressValue();
//            if (Objects.equals(key,OTHER)){
//                short[] numbers = new short[numberList.size()];
//                for (int i=0;i<numberList.size();i++){
//                    numbers[i] = numberList.get(i);
//                }
//                readOtherTag(tagsList,numbers,numberList,dbAddressValue,resultMap,readFlag);
//            }else {
//                int max = 0;
//                short[] numbers = {};
//                String[] tags = {};
//                List<ParameterBean> list = new ArrayList<>();
//                for (int i=0;i<numberList.size();i++){
//                    max += numberList.get(i);
//                    if (max > MAX){
//                        numbers = CommonUtil.addShort(numbers,numberList.get(i));
//                        tags = CommonUtil.addString(tags,tagsList.get(i));
//                        list.add(dbAddressValue.get(i));
//                        readStringTag(tags,numbers,list,resultMap,readFlag);
//                        max = 0;
//                        list = new ArrayList<>();
//                    }
//                }
//            }
//        }
        return resultMap;
    }

    private Map<String, Object> readData(Map<String, ReadBean> stringReadBeanMap, boolean readFlag) {
        Map<String,Object> resultMap = new HashMap<>();
//        for (String key : stringReadBeanMap.keySet()){
//            ReadBean readBean = stringReadBeanMap.get(key);
//            List<String> tagsList = readBean.getTagsList();
//            List<Short> numberList = readBean.getNumberList();
//            List<ParameterBean> dbAddressValue = readBean.getDbAddressValue();
//            if (Objects.equals(key,OTHER)){
//                short[] numbers = new short[numberList.size()];
//                for (int i=0;i<numberList.size();i++){
//                    numbers[i] = numberList.get(i);
//                }
//                readOtherTag(tagsList,numbers,numberList,dbAddressValue,resultMap,readFlag);
//            }else {
//                int max = 0;
//                short[] numbers = {};
//                String[] tags = {};
//                List<ParameterBean> list = new ArrayList<>();
//                for (int i=0;i<numberList.size();i++){
//                    max += numberList.get(i);
//                    if (max > MAX){
//                        numbers = CommonUtil.addShort(numbers,numberList.get(i));
//                        tags = CommonUtil.addString(tags,tagsList.get(i));
//                        list.add(dbAddressValue.get(i));
//                        readStringTag(tags,numbers,list,resultMap,readFlag);
//                        max = 0;
//                        list = new ArrayList<>();
//                    }
//                }
//            }
//        }
        return resultMap;
    }

    @Override
    public OperateResult writeDataToPlc(Object client, ParameterBean parameterBean) {
        return null;
    }

    @Override
    public String getCode() {
        return PlcServiceCodeEnum.MELSEC.protocolName();
    }
}
