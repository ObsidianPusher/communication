package com.ruhlamat.bean;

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
    private Integer startAddress;
    private Integer dbAddress;
    private Integer dataType;
    private Integer size;
    private Integer bitNumber;
    private Integer maxDecimal;
    private Integer isBigEndian;
    private Object value;
    private String machineNumber;
}
