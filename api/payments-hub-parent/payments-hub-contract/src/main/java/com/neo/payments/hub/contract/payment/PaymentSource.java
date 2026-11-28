package com.neo.payments.hub.contract.payment;

import lombok.Getter;

@Getter
public enum PaymentSource {
    ROS(1, "ROS"),
    MY_ACCOUNT(2, "MyAccount"),
    PPA(3, "PPA"),
    SCAN(4, "SCAN");

    private Integer code;

    private String desc;

    PaymentSource(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static PaymentSource forCode(int code) {
        for (PaymentSource paymentSource : values()) {
            if (paymentSource.getCode() == code) {
                return paymentSource;
            }
        }
        return null;
    }

    public static PaymentSource forDesc(String desc) {
        for (PaymentSource paymentSource : values()) {
            if (paymentSource.getDesc().equalsIgnoreCase(desc)) {
                return paymentSource;
            }
        }
        return null;
    }

}
