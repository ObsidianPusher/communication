package com.ruhlamat.service.impl;

import HslCommunication.Core.Types.OperateResult;
import com.ruhlamat.bean.ParameterBean;
import com.ruhlamat.bean.PlcBean;
import com.ruhlamat.bean.ReadDataFromPlcBean;
import com.ruhlamat.service.PlcService;
import com.ruhlamat.util.PlcServiceCodeEnum;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：communication
 * 类 名 称：TestServiceImpl
 * 创建时间：2022/8/11 09:10
 *
 * @author ：施凯
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * 施凯 2022/8/11 create
 */
@Service
public class TestServiceImpl implements PlcService {
    @Override
    public Object connectionPlc(PlcBean plcBean) {
        System.out.println("test");
        return null;
    }

    @Override
    public Object reconnectionPlc(Object client) {
        System.out.println("test");
        return null;
    }

    @Override
    public Map<String, Object> readDataFromPlc(ReadDataFromPlcBean readDataFromPlcBean) {
        System.out.println("test");
        return null;
    }

    @Override
    public OperateResult writeDataToPlc(Object client, ParameterBean parameterBean) {
        System.out.println("test");
        return null;
    }

    @Override
    public String getCode() {
        return PlcServiceCodeEnum.MELSEC.protocolName();
    }
}
