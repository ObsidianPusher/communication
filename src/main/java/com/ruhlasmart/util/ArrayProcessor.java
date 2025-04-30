package com.ruhlasmart.util;

import com.alibaba.fastjson.JSONObject;
import com.ruhlasmart.bean.ParameterBean;

import java.util.List;
import java.util.function.Function;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：communication
 * 类 名 称：ArrayProcessor
 * 创建时间：06/09/24 10:18
 *
 * @author ：jinchf
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * jinchf 06/09/24 create
 */

public class ArrayProcessor {

    public static <T> void processArray(T[] array, List<ParameterBean> parameterBeanList, JSONObject resultMap, Function<T, Object> processor) {
        for (ParameterBean parameterBean : parameterBeanList) {
            int index = parameterBean.getSingleSort();
            if (index < array.length) {
                resultMap.put(parameterBean.getName(), processor.apply(array[index]));
            }
        }
    }
}
