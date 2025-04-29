package com.ruhlasmart.util;

public enum DataTypeEnum {
    Int(1),
    UInt(2),
    Int8(3),
    UInt8(4),
    Int16(5),
    UInt16(6),
    Int32(7),
    UInt32(8),
    Float(9),
    Double(10),
    String(11),
    Boolean(12),
    ByteArray(13),
    BooleanArray(16),
    IntegerArray(14),
    FloatArray(15),
    ShortArray(17),
    DoubleArray(18),
    ;

    private Integer value;

    private DataTypeEnum(Integer value) {
        this.value = value;
    }

    public Integer getValue() {
        return this.value;
    }

    public void setValue(Integer value) {
        this.value = value;
    }

    public static DataTypeEnum getValues(int value) {
        DataTypeEnum[] var1 = values();
        int var2 = var1.length;

        for(int var3 = 0; var3 < var2; ++var3) {
            DataTypeEnum x = var1[var3];
            if (x.getValue() == value) {
                return x;
            }
        }

        return null;
    }
}
