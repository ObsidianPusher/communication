package com.ruhlasmart.bean;

import lombok.Data;
import lombok.ToString;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：communcation
 * 类 名 称：ParameterBean
 * 创建时间：2022/8/10 13:22
 *
 * @author ：施凯
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * 施凯 2022/8/10 create
 */
@Data
@ToString
public class ParameterBean {
    private String name;
    private String categoryNum;
    private String idGroupNumber;
    /**
     * 触发当前事件的  categoryNumber
     */
    private String eventCategoryNumber;
    /**
     * snap7
     */
    private Integer snap7StartAddress;
    /**
     * modbus
     */
    private Integer modbusStartAddress;
    private Integer modbusGroup;
    private Integer dbAddress;
    private Integer dataType;
    private Integer size;
    private Integer bitNumber;
    private Integer maxDecimal;
    private Integer isBigEndian;
    private Object value;
    private String machineNumber;

    /**
     * melsec所需参数
     */
    private String address;
    private Integer dataTypeId;
    private Integer machineId;

    /**
     * opcua 所需参数
     */
    private Integer namespace;
    private String identifier;
    private String struct;
    private Integer sort;
    private Integer isArraySort;
    private Integer arrayGroup;

    /**
     * ETHERNETIP 所需参数
     */
    private String ethernet_name;

    /**
     * 报警对应信息
     */
    private String alarmMessage;
}
