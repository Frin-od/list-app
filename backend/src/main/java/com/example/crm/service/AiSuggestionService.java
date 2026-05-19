package com.example.crm.service;

import java.util.concurrent.CompletableFuture;

import com.example.crm.dto.ConfirmSuggestionRequest;
import com.example.crm.entity.AiSuggestion;

public interface AiSuggestionService {

    CompletableFuture<Void> suggestTagsForCustomer(Long customerId);

    AiSuggestion getPendingSuggestion(Long customerId);

    void acceptSuggestion(Long suggestionId);

    void rejectSuggestion(Long suggestionId);

    void confirmSuggestion(ConfirmSuggestionRequest request);
}
