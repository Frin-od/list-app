package com.example.crm.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.example.crm.entity.Customer;

/**
 * 客户数据导出 DTO — 用 @ExcelProperty 标注表头，避免导出文件出现 Java 字段名
 */
public class CustomerExportDTO {

    @ExcelProperty("客户ID")
    private Long id;

    @ExcelProperty("姓名")
    private String name;

    @ExcelProperty("手机号")
    private String phone;

    @ExcelProperty("邮箱")
    private String email;

    @ExcelProperty("微信号")
    private String wechatId;

    @ExcelProperty("微信昵称")
    private String wechatNickname;

    @ExcelProperty("来源")
    private String source;

    @ExcelProperty("亲密度评分")
    private Integer intimacyScore;

    @ExcelProperty("累计成交金额")
    private BigDecimal dealAmount;

    @ExcelProperty("复购次数")
    private Integer rebuyCount;

    @ExcelProperty("最近成交时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastDealTime;

    @ExcelProperty("最近联系时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastContactTime;

    @ExcelProperty("创建时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @ExcelProperty("备注")
    private String remark;

    public static CustomerExportDTO from(Customer c) {
        CustomerExportDTO dto = new CustomerExportDTO();
        dto.id = c.getId();
        dto.name = c.getName();
        dto.phone = c.getPhone();
        dto.email = c.getEmail();
        dto.wechatId = c.getWechatId();
        dto.wechatNickname = c.getWechatNickname();
        dto.source = c.getSource();
        dto.intimacyScore = c.getIntimacyScore();
        dto.dealAmount = c.getDealAmount();
        dto.rebuyCount = c.getRebuyCount();
        dto.lastDealTime = c.getLastDealTime();
        dto.lastContactTime = c.getLastContactTime();
        dto.createTime = c.getCreateTime();
        dto.remark = c.getRemark();
        return dto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getWechatId() { return wechatId; }
    public void setWechatId(String wechatId) { this.wechatId = wechatId; }
    public String getWechatNickname() { return wechatNickname; }
    public void setWechatNickname(String wechatNickname) { this.wechatNickname = wechatNickname; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public Integer getIntimacyScore() { return intimacyScore; }
    public void setIntimacyScore(Integer intimacyScore) { this.intimacyScore = intimacyScore; }
    public BigDecimal getDealAmount() { return dealAmount; }
    public void setDealAmount(BigDecimal dealAmount) { this.dealAmount = dealAmount; }
    public Integer getRebuyCount() { return rebuyCount; }
    public void setRebuyCount(Integer rebuyCount) { this.rebuyCount = rebuyCount; }
    public LocalDateTime getLastDealTime() { return lastDealTime; }
    public void setLastDealTime(LocalDateTime lastDealTime) { this.lastDealTime = lastDealTime; }
    public LocalDateTime getLastContactTime() { return lastContactTime; }
    public void setLastContactTime(LocalDateTime lastContactTime) { this.lastContactTime = lastContactTime; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
