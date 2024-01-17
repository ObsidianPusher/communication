package com.ruhlasmart.util;

/**
 * 类 描 述：TODO
 * <p>
 * 项目名称：communication
 * 类 名 称：AdsException
 * 创建时间：2022/11/4 13:25
 *
 * @author ：施凯
 * 修改历史：Who When What ---------- ------------- -----------------------------------
 * 施凯 2022/11/4 create
 */
public class AdsException extends Exception {
    /**
     * Integer error code value
     */
    private Integer errorCode;

    /**
     * Generated serial version UID
     */
    private static final long serialVersionUID = -7061270224430606676L;

    /**
     * Create new {@link AdsException} object with error code = 0
     */
    public AdsException() {
        this.errorCode = 0;
    }

    /**
     * Create new {@link AdsException} object with error code = 0
     *
     * @param message Message with a description of the errror
     */
    public AdsException(String message) {
        super(message);
        this.errorCode = 0;
    }

    /**
     * Create new {@link AdsException} object with a given error code
     *
     * @param errorCode Error code
     * @param message Message with a description of the error
     */
    public AdsException(Integer errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    /**
     * Returns code of the error
     *
     * @return Error code
     */
    public Integer getErrorCode() {
        return this.errorCode;
    }

    /**
     * Set new error code value
     *
     * @param errorCode New value for error code
     */
    public void setErrorCode(Integer errorCode) {
        this.errorCode = errorCode;
    }
}
