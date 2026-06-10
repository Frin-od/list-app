package com.example.crm.dto;

/**
 * 模拟微信支付回调通知 DTO
 * <p>
 * 模拟微信支付服务器在支付成功时向商户回调的报文结构。
 * 仅用于开发环境（local / dev）调试"客户消费记账"链路，
 * 生产环境通过 {@code mock-pay.enabled=false} 关闭该入口。
 * </p>
 */
public class MockPayNotifyDTO {

    /** 客户微信 OpenID（对应 customer.wechat_id） */
    private String openid;

    /** 支付金额（单位：分，模拟微信原生格式） */
    private Integer totalFee;

    /** 商户订单号（模拟生成，用于行为轨迹记录） */
    private String outTradeNo;

    public String getOpenid() {
        return openid;
    }

    public void setOpenid(String openid) {
        this.openid = openid;
    }

    public Integer getTotalFee() {
        return totalFee;
    }

    public void setTotalFee(Integer totalFee) {
        this.totalFee = totalFee;
    }

    public String getOutTradeNo() {
        return outTradeNo;
    }

    public void setOutTradeNo(String outTradeNo) {
        this.outTradeNo = outTradeNo;
    }
}
