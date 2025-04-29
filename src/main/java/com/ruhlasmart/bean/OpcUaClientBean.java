package com.ruhlasmart.bean;

import lombok.Data;
import org.eclipse.milo.opcua.sdk.client.api.identity.AnonymousProvider;
import org.eclipse.milo.opcua.sdk.client.api.identity.IdentityProvider;
import org.eclipse.milo.opcua.stack.core.security.SecurityPolicy;
import org.eclipse.milo.opcua.stack.core.types.structured.EndpointDescription;

import java.util.function.Predicate;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：communication
 * 类 名 称：OpcUaClientBean
 * 创建时间：2024/8/30 09:18
 *
 * @author ：施凯
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * 施凯 2024/8/30 create
 */
@Data
public class OpcUaClientBean {
    /**
     * OPC UA服务器地址和接口
     */
    private String endpointUrl;
    /**
     * 过滤返回的server endpoint
     */
    private Predicate<EndpointDescription> endpointFilter = e->true;
    /**
     * 连接服务器的安全策略
     * None、Basic128Rsa15、Basic256、Basic256Sha256、Aes128_Sha256_RsaOaep、Aes256_Sha256_RsaPss
     */
    private String securityPolicy = SecurityPolicy.None.getUri();
    /**
     * 提供身份验证
     */
    private IdentityProvider identityProvider = new AnonymousProvider();
}
