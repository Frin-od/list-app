package com.example.crm.service;

import java.util.List;

import com.example.crm.dto.WeComCustomerDTO;

public interface WeComService {

    String getAccessToken();

    List<String> getCustomerList(String cursor, Integer limit);

    WeComCustomerDTO getCustomerDetail(String externalUserid);

    void syncCustomerInfo();
}
