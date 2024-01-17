package com.ruhlasmart.bean;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;
import java.util.Map;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：communication
 * 类 名 称：ReadDataFromPlcBean
 * 创建时间：2022/8/23 14:33
 *
 * @author ：jinchf
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * jinchf 2022/8/23 create
 */
@Data
@Accessors(chain = true)
public class ReadDataFromPlcBean {

    /**
     * 对应协议 modbus、snap7、melsec
     */
    Object client;

    /**
     * plc读取参数列表 modbus，snap7
     */
    List<ParameterBean> parameterBeanList;

    /**
     * melsec用 plc读取
     */
    Map<String,ReadBean> melsecReadMap;
}
