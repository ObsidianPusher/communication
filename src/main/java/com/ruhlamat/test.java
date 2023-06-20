package com.ruhlamat;

import HslCommunication.Core.Types.OperateResultExOne;
import HslCommunication.Profinet.AllenBradley.AllenBradleyNet;
import com.ruhlamat.bean.ParameterBean;

import java.util.ArrayList;
import java.util.List;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：minions
 * 类 名 称：main
 * 创建时间：2023/4/20 16:47
 *
 * @author ：xyl
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * xyl 2023/4/20 create
 */
public class test {
    static List<ParameterBean> list;

    static {
        String tag1 = "Shopworx_ST[4].MES_InterF.CheckIn.Trigger";
        String tag2 = "Shopworx_ST[4].MES_InterF.CheckIn.Q_MainID";
        String tag3 = "Shopworx_ST[4].MES_InterF.CheckIn.Q_CarrierID";
        String tag4 = "Shopworx_ST[4].MES_InterF.CheckIn.ProductTypeName";
        String tag5 = "Shopworx_ST[4].MES_InterF.CheckIn.RecipeName";
        list = new ArrayList<>();
        ParameterBean p1 = new ParameterBean();
        p1.setEthernet_name(tag1);
        p1.setDataType(12);
        p1.setName("Trigger");
        ParameterBean p2 = new ParameterBean();
        p2.setEthernet_name(tag2);
        p2.setDataType(11);
        p2.setName("Q_MainID");
        ParameterBean p3 = new ParameterBean();
        p3.setEthernet_name(tag3);
        p3.setDataType(5);
        p3.setName("Q_CarrierID");
        ParameterBean p4 = new ParameterBean();
        p4.setEthernet_name(tag4);
        p4.setDataType(11);
        p4.setName("ProductTypeName");
        ParameterBean p5 = new ParameterBean();
        p5.setEthernet_name(tag5);
        p5.setDataType(11);
        p5.setName("RecipeName");
        list.add(p5);
        list.add(p2);
        list.add(p3);
        list.add(p4);
        list.add(p1);
    }

    public static void main(String[] args) {
        AllenBradleyNet allenBradleyNet = new AllenBradleyNet("10.50.15.207");
        allenBradleyNet.ConnectServer();

        String[] tags = {
                "Shopworx_ST[4].MES_InterF.Handshake.PLCOnline",
                "Shopworx_ST[4].MES_InterF.Handshake.PLCLive",
                "Shopworx_ST[4].MES_InterF.Handshake.ServerOnline",
                "Shopworx_ST[4].MES_InterF.Handshake.ServerLiveBit",
                "Shopworx_ST[4].MES_InterF.CheckIn.Trigger",
                "Shopworx_ST[4].MES_InterF.CheckIn.Q_CarrierID",
                "Shopworx_ST[4].MES_InterF.CheckIn.ProductTypeName",
                "Shopworx_ST[4].MES_InterF.CheckOut.S_BatchID",
                "Shopworx_ST[4].MES_InterF.CheckOut.SubStationResult",
                "Shopworx_ST[4].MES_InterF.CheckOut.NGCode",
                "Shopworx_ST[4].MES_InterF.CheckOut.Result",
                "Shopworx_ST[4].MES_InterF.CheckOut.Completed",
                "Shopworx_ST[4].MES_InterF.SubAssemblyCheck.Trigger",
                "Shopworx_ST[4].MES_InterF.SubAssemblyCheck.Q_ID",
                "Shopworx_ST[4].MES_InterF.SubAssemblyCheck.Result",
                "Shopworx_ST[4].MES_InterF.SubAssemblyCheck.Completed",
                "Shopworx_ST[4].MES_InterF.ComponentCheck.Trigger",
                "Shopworx_ST[4].MES_InterF.ComponentCheck.Result",
                "Shopworx_ST[4].MES_InterF.ComponentCheck.Completed",
                "Shopworx_ST[4].MES_InterF.ComponentCheck.Q_ID"
        };

        OperateResultExOne<byte[]> resultExOne = allenBradleyNet.Read(tags);
        System.out.println(resultExOne.IsSuccess);
        System.out.println(resultExOne.Message);

//        ABServiceImpl abService = new ABServiceImpl();
//        PlcBean plcBean = new PlcBean();
//        plcBean.setIp("10.50.15.207");
//        plcBean.setPort(44818);
//        ClientReturnBean clientReturnBean = abService.connectionPlc(plcBean);
//        if (clientReturnBean.getIsConnected()) {
//            ReadDataFromPlcBean readDataFromPlcBean = new ReadDataFromPlcBean();
//            readDataFromPlcBean.setClient(clientReturnBean.getObject());
//            readDataFromPlcBean.setParameterBeanList(list);
//            StopWatch stopWatch = new StopWatch();
//            stopWatch.start();
//            ReadReturnBean readReturnBean = abService.readDataFromPlc(readDataFromPlcBean);
//            if (readReturnBean.getReadStatus()) {
//                Map<String, Object> readMap = readReturnBean.getReadMap();
//                for (String name : readMap.keySet()) {
//                    System.out.println("name:" + name + ",value:" + readMap.get(name));
//                }
//            } else {
//                System.out.println("读取失败，" + readReturnBean.getMessage());
//            }
//            stopWatch.stop();
//            System.out.println(stopWatch.prettyPrint());
//
////            OperateResult result = allenBradleyNet.Write(tag, "");
////            if (result.IsSuccess) {
////                System.out.println("写入成功");
////                System.out.println(allenBradleyNet.ReadString(tag).Content);
////            } else {
////                System.out.println("写入失败，" + result.ToMessageShowString());
////            }
//        } else {
//            System.out.println("连接失败!");
//        }
    }
}
