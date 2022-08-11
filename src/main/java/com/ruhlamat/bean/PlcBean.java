package com.ruhlamat.bean;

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
}
