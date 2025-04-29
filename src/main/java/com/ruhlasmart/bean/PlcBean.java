package com.ruhlasmart.bean;

import lombok.Data;
import lombok.ToString;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：communcation
 * 类 名 称：Snap7Bean
 * 创建时间：2022/8/10 13:14
 *
 * @author ：施凯
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * 施凯 2022/8/10 create
 */
@Data
@ToString
public class PlcBean {
    /**
     * plc ip
     */
    private String ip;
    /**
     * snap7 rack
     */
    private Byte rack;
    /**
     * snap7 slot
     */
    private Byte slot;

    /**
     * modbus port
     */
    private Integer port;

    /**
     * modbus station
     */
    private Byte station;

    /**
     * OPCUA 证书密码
     */
    private String certPassword;

    /**
     * OPCUA账号
     */
    private String userName;

    /**
     * OPCUA密码
     */
    private String password;

    /**
     * 是否启用密码登录（0：未启用；1：启用）
     */
    private Integer opcuaEnableLogin;

    /**
     * 是否启用证书登录（0：未启用；1：启用）
     */
    private Integer opcuaEnableCertificate;

    /**
     * 证书名称
     */
    private String certName;

    /**
     * OPCUA endpoint url
     */
    private String endpointUrl;

    /**
     * 签名规则
     * 0:Basic128Rsa15;1:Basic256sha256;2:Basic256;3:Aes128_Sha256_Rsa0aep;4:Aes256_Sha256_RsaPss;5:None
     */
    private Integer encryption;
}
