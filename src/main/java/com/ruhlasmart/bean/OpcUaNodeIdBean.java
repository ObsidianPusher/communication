package com.ruhlasmart.bean;

import lombok.Data;
import lombok.experimental.Accessors;
import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;

import java.util.List;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：communication
 * 类 名 称：OpcUaNodeIdBean
 * 创建时间：2022/11/22 14:17
 *
 * @author ：jinchf
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * jinchf 2022/11/22 create
 */
@Data
@Accessors(chain = true)
public class OpcUaNodeIdBean {

    NodeId nodeId;

    List<ParameterBean> parameterBeanList;
}
