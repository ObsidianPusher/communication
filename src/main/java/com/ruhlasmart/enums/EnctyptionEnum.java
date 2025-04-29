package com.ruhlasmart.enums;

import lombok.Getter;
import org.eclipse.milo.opcua.stack.core.security.SecurityPolicy;

import java.util.Objects;

/**
 * opcUa 验证规则
 * @author sk
 */
@Getter
public enum EnctyptionEnum {
    //0:Basic128Rsa15;1:Basic256sha256;2:Basic256;3:Aes128_Sha256_Rsa0aep;4:Aes256_Sha256_RsaPss;5:None
    /**
     * Basic128Rsa15
     */
    Basic128Rsa15(0, SecurityPolicy.Basic128Rsa15.getUri()),
    Basic256sha256(1, SecurityPolicy.Basic256Sha256.getUri()),
    Basic256(2, SecurityPolicy.Basic256.getUri()),
    Aes128Sha256Rsa0aep(3, SecurityPolicy.Aes128_Sha256_RsaOaep.getUri()),
    Aes256Sha256RsaPss(4, SecurityPolicy.Aes256_Sha256_RsaPss.getUri()),
    None(5, SecurityPolicy.None.getUri());


    private final Integer type;
    private final String uri;

    EnctyptionEnum(Integer type, String uri) {
        this.type = type;
        this.uri = uri;
    }

    public static String getEnctyption(Integer type) {
        EnctyptionEnum[] enums = values();
        for (EnctyptionEnum enctyptionEnum : enums) {
            if (Objects.equals(enctyptionEnum.getType(), type)) {
                return enctyptionEnum.getUri();
            }
        }
        return None.getUri();
    }
}
