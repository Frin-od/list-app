package com.example.crm.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.crm.common.BaseEntity;

@TableName("customer")
public class Customer extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String phone;

    private String email;

    private String source;

    private Integer status;

    private Long ownerId;

    private String remark;

    private String customerProfile;

    private String wechatId;

    private String wechatNickname;

    private Integer gender;

    private String unionId;

    private String avatarUrl;

    private LocalDateTime lastContactTime;

    private Integer intimacyScore;

    /** 累计成交金额 */
    private BigDecimal dealAmount;

    /** 复购次数 */
    private Integer rebuyCount;

    /** 最近成交时间 */
    private LocalDateTime lastDealTime;

    /** 成交概率(0-100) */
    private Integer closingProbability;

    /** AI洞察摘要 */
    private String aiInsightSummary;

    /** AI推荐产品 */
    private String recommendedProduct;

    /** 个性化提醒 */
    private String personalizedReminder;

    /** 最后AI分析时间 */
    private LocalDateTime lastAiAnalysisTime;

    /** 分析层级(1=深度/2=标准/3=轻量) */
    private Integer analysisTier;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    private Integer deleted;

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public void setId(Long id) {
        this.id = id;
    }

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

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public String getCustomerProfile() {
        return customerProfile;
    }

    public void setCustomerProfile(String customerProfile) {
        this.customerProfile = customerProfile;
    }

    public String getWechatId() {
        return wechatId;
    }

    public void setWechatId(String wechatId) {
        this.wechatId = wechatId;
    }

    public String getWechatNickname() {
        return wechatNickname;
    }

    public void setWechatNickname(String wechatNickname) {
        this.wechatNickname = wechatNickname;
    }

    public Integer getGender() {
        return gender;
    }

    public void setGender(Integer gender) {
        this.gender = gender;
    }

    public String getUnionId() {
        return unionId;
    }

    public void setUnionId(String unionId) {
        this.unionId = unionId;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public LocalDateTime getLastContactTime() {
        return lastContactTime;
    }

    public void setLastContactTime(LocalDateTime lastContactTime) {
        this.lastContactTime = lastContactTime;
    }

    public Integer getIntimacyScore() {
        return intimacyScore;
    }

    public void setIntimacyScore(Integer intimacyScore) {
        this.intimacyScore = intimacyScore;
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

    public Integer getClosingProbability() {
        return closingProbability;
    }

    public void setClosingProbability(Integer closingProbability) {
        this.closingProbability = closingProbability;
    }

    public String getAiInsightSummary() {
        return aiInsightSummary;
    }

    public void setAiInsightSummary(String aiInsightSummary) {
        this.aiInsightSummary = aiInsightSummary;
    }

    public String getRecommendedProduct() {
        return recommendedProduct;
    }

    public void setRecommendedProduct(String recommendedProduct) {
        this.recommendedProduct = recommendedProduct;
    }

    public String getPersonalizedReminder() {
        return personalizedReminder;
    }

    public void setPersonalizedReminder(String personalizedReminder) {
        this.personalizedReminder = personalizedReminder;
    }

    public LocalDateTime getLastAiAnalysisTime() {
        return lastAiAnalysisTime;
    }

    public void setLastAiAnalysisTime(LocalDateTime lastAiAnalysisTime) {
        this.lastAiAnalysisTime = lastAiAnalysisTime;
    }

    public Integer getAnalysisTier() {
        return analysisTier;
    }

    public void setAnalysisTier(Integer analysisTier) {
        this.analysisTier = analysisTier;
    }

    @Override
    public LocalDateTime getCreateTime() {
        return createTime;
    }

    @Override
    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    @Override
    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    @Override
    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    @Override
    public Long getCreateBy() {
        return createBy;
    }

    @Override
    public void setCreateBy(Long createBy) {
        this.createBy = createBy;
    }

    @Override
    public Long getUpdateBy() {
        return updateBy;
    }

    @Override
    public void setUpdateBy(Long updateBy) {
        this.updateBy = updateBy;
    }

    @Override
    public Integer getDeleted() {
        return deleted;
    }

    @Override
    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }
}
