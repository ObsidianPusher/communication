package com.ruhlamat.test;

import com.ruhlamat.service.PlcService;
import com.ruhlamat.util.PlcServiceCode;
import com.ruhlamat.util.PlcServiceFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：communication
 * 类 名 称：TestController
 * 创建时间：2022/8/11 09:11
 *
 * @author ：施凯
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * 施凯 2022/8/11 create
 */
@RestController
public class TestController {

    @GetMapping("test")
    public void test(){
        PlcService plcService = PlcServiceFactory.getPlcServiceBean(PlcServiceCode.MELSEC);
        plcService.reconnectionPlc("test");
    }

}
