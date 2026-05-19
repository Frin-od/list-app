package com.example.crm.dto;

import java.util.List;

public class WeComCustomerDTO {

    private String external_userid;
    private String name;
    private String avatar;
    private Integer gender;
    private String unionid;
    private String position;
    private String corp_name;
    private String corp_full_name;
    private String type;
    private String external_profile;
    private String wechat_account;
    private List<FollowUser> follow_user;

    public String getExternal_userid() {
        return external_userid;
    }

    public void setExternal_userid(String external_userid) {
        this.external_userid = external_userid;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public Integer getGender() {
        return gender;
    }

    public void setGender(Integer gender) {
        this.gender = gender;
    }

    public String getUnionid() {
        return unionid;
    }

    public void setUnionid(String unionid) {
        this.unionid = unionid;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public String getCorp_name() {
        return corp_name;
    }

    public void setCorp_name(String corp_name) {
        this.corp_name = corp_name;
    }

    public String getCorp_full_name() {
        return corp_full_name;
    }

    public void setCorp_full_name(String corp_full_name) {
        this.corp_full_name = corp_full_name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getExternal_profile() {
        return external_profile;
    }

    public void setExternal_profile(String external_profile) {
        this.external_profile = external_profile;
    }

    public String getWechat_account() {
        return wechat_account;
    }

    public void setWechat_account(String wechat_account) {
        this.wechat_account = wechat_account;
    }

    public List<FollowUser> getFollow_user() {
        return follow_user;
    }

    public void setFollow_user(List<FollowUser> follow_user) {
        this.follow_user = follow_user;
    }

    public static class FollowUser {
        private String userid;
        private String remark;
        private String description;
        private String createtime;
        private String[] tags;
        private String remark_corp_name;
        private String remark_mobiles;

        public String getUserid() {
            return userid;
        }

        public void setUserid(String userid) {
            this.userid = userid;
        }

        public String getRemark() {
            return remark;
        }

        public void setRemark(String remark) {
            this.remark = remark;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public String getCreatetime() {
            return createtime;
        }

        public void setCreatetime(String createtime) {
            this.createtime = createtime;
        }

        public String[] getTags() {
            return tags;
        }

        public void setTags(String[] tags) {
            this.tags = tags;
        }

        public String getRemark_corp_name() {
            return remark_corp_name;
        }

        public void setRemark_corp_name(String remark_corp_name) {
            this.remark_corp_name = remark_corp_name;
        }

        public String getRemark_mobiles() {
            return remark_mobiles;
        }

        public void setRemark_mobiles(String remark_mobiles) {
            this.remark_mobiles = remark_mobiles;
        }
    }
}
