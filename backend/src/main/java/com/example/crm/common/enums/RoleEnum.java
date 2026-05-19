package com.example.crm.common.enums;

public enum RoleEnum {
    ADMIN("admin", "管理员"),
    MANAGER("manager", "主管"),
    SPECIALIST("specialist", "专员");

    private final String code;
    private final String desc;

    RoleEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }
}
