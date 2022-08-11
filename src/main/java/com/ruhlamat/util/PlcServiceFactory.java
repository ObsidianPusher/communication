package com.ruhlamat.util;

import com.ruhlamat.service.PlcService;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：communication
 * 类 名 称：PlcServiceFactory
 * 创建时间：2022/8/11 09:13
 *
 * @author ：施凯
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * 施凯 2022/8/11 create
 */
@Component
public class PlcServiceFactory implements ApplicationContextAware {
    private static Map<PlcServiceCode,PlcService> plcServiceMap;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        Map<String, PlcService> map = applicationContext.getBeansOfType(PlcService.class);
        plcServiceMap = new HashMap<>();
        map.forEach((key,value) -> plcServiceMap.put(value.getCode(),value));
    }

    public static <T extends PlcService> T getPlcServiceBean(PlcServiceCode plcServiceCode){
        return (T) plcServiceMap.get(plcServiceCode);
    }
}
