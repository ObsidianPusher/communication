package com.ruhlasmart.util;

/**
 * 类 描 述：plc协议 枚举
 * <p>
 * 项目名称：communication
 * 类 名 称：PlcServiceCodeEnum
 * 创建时间：2022/8/11 10:11
 *
 * @author ：jinchf
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * jinchf 2022/8/11 create
 */
public enum PlcServiceCodeEnum {
    /**
     * 西门子s7通讯协议
     */
    SNAP7(1,"SNAP7"),
    /**
     * 三菱通讯协议
     */
    MELSEC(5,"MELSEC"),
    /**
     * modbus通讯协议
     */
    MODBUS(4,"MODBUS"),
    /**
     * OPCUA通讯协议
     */
    OPCUA(2,"OPCUA"),
    /**
     * ads 倍福通讯
     */
    ADS(10,"ADS"),
    /**
     * AllenBradley 罗克韦尔
     */
    ETHERNETIP(3,"ETHERNETIP");

    /**
     * 协议id
     */
    private Integer protocolId;

    /**
     * 协议名称
     */
    private String protocolName;

    private PlcServiceCodeEnum(Integer protocolId, String protocolName) {
        this.protocolId = protocolId;
        this.protocolName = protocolName;
    }

    public Integer protocolId() {
        return this.protocolId;
    }

    public String protocolName() {
        return this.protocolName;
    }

    public static PlcServiceCodeEnum getEnum(Integer code) {
        if (null == code){
            return null;
        }
        for ( PlcServiceCodeEnum e :  PlcServiceCodeEnum.values()) {
            if (e.protocolId.equals(code)) {
                return e;
            }
        }
        return null;
    }

    public static String getProtocolName(Integer code) {
        if (null == code){
            return null;
        }
        for ( PlcServiceCodeEnum e :  PlcServiceCodeEnum.values()) {
            if (e.protocolId.equals(code)) {
                return e.protocolName;
            }
        }
        return null;
    }
}
