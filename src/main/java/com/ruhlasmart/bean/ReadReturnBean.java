package com.ruhlasmart.bean;

import com.alibaba.fastjson.JSONObject;
import lombok.Data;

import java.util.Map;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：communication
 * 类 名 称：ReadReturnBean
 * 创建时间：2022/9/28 10:02
 *
 * @author ：施凯
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * 施凯 2022/9/28 create
 */
@Data
public class ReadReturnBean {
    private Boolean readStatus;
    private JSONObject readMap;
    private String message;
    private Map<String,Object> errorMap;
}
