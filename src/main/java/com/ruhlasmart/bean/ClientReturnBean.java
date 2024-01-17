package com.ruhlasmart.bean;

import lombok.Data;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：communication
 * 类 名 称：ClientReturnBean
 * 创建时间：2022/11/18 14:31
 *
 * @author ：jinchf
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * jinchf 2022/11/18 create
 */
@Data
public class ClientReturnBean {

    /**
     * 各协议客户端
     */
    Object object;

    /**
     * 是否连接成功
     */
    Boolean isConnected;
}
