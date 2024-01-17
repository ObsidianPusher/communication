package com.ruhlasmart.bean;

import lombok.Data;

import java.util.List;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：communication
 * 类 名 称：ReadBean
 * 创建时间：2022/8/19 15:56
 *
 * @author ：jinchf
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * jinchf 2022/8/19 create
 */
@Data
public class ReadBean {

    private List<String> tagsList;
    private List<Short> numberList;
    private List<ParameterBean> dbAddressValue;
}
