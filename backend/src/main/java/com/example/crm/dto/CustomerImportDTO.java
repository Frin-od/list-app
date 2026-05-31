package com.example.crm.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;

/**
 * 交易数据导入 DTO — 对应 Excel 表头列
 */
public class CustomerImportDTO {

    @ExcelProperty("客户姓名")
    private String name;

    @ExcelProperty("手机号")
    private String phone;

    @ExcelProperty("成交金额")
    private BigDecimal dealAmount;

    @ExcelProperty("复购次数")
    private Integer rebuyCount;

    @ExcelProperty("最近成交时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastDealTime;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public BigDecimal getDealAmount() {
        return dealAmount;
    }

    public void setDealAmount(BigDecimal dealAmount) {
        this.dealAmount = dealAmount;
    }

    public Integer getRebuyCount() {
        return rebuyCount;
    }

    public void setRebuyCount(Integer rebuyCount) {
        this.rebuyCount = rebuyCount;
    }

    public LocalDateTime getLastDealTime() {
        return lastDealTime;
    }

    public void setLastDealTime(LocalDateTime lastDealTime) {
        this.lastDealTime = lastDealTime;
    }
}
