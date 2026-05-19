package com.example.crm.dto;

import java.util.List;

public class ConfirmSuggestionRequest {

    private Long suggestionId;
    private Long customerId;
    private List<String> existingTagNames;
    private List<String> newTagNames;

    public Long getSuggestionId() {
        return suggestionId;
    }

    public void setSuggestionId(Long suggestionId) {
        this.suggestionId = suggestionId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public List<String> getExistingTagNames() {
        return existingTagNames;
    }

    public void setExistingTagNames(List<String> existingTagNames) {
        this.existingTagNames = existingTagNames;
    }

    public List<String> getNewTagNames() {
        return newTagNames;
    }

    public void setNewTagNames(List<String> newTagNames) {
        this.newTagNames = newTagNames;
    }
}
