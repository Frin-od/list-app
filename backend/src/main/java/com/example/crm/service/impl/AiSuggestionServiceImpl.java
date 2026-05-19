package com.example.crm.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.crm.config.AiConfig;
import com.example.crm.common.UserContext;
import com.example.crm.dao.AiSuggestionMapper;
import com.example.crm.dao.TagMapper;
import com.example.crm.dao.UserMapper;
import com.example.crm.dto.ConfirmSuggestionRequest;
import com.example.crm.entity.AiSuggestion;
import com.example.crm.entity.ChatRecord;
import com.example.crm.entity.Tag;
import com.example.crm.entity.User;
import com.example.crm.service.AiSuggestionService;
import com.example.crm.service.ChatRecordService;
import com.example.crm.service.CustomerService;
import com.example.crm.service.TagService;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class AiSuggestionServiceImpl extends ServiceImpl<AiSuggestionMapper, AiSuggestion> implements AiSuggestionService {

    private static final Logger logger = LoggerFactory.getLogger(AiSuggestionServiceImpl.class);

    /** 标签名称最大长度（与 DB VARCHAR(50) 一致） */
    private static final int TAG_NAME_MAX_LENGTH = 50;

    /** 语义相似度阈值 (Jaccard) — 超过此值视为与现有标签重复 */
    private static final double SIMILARITY_THRESHOLD = 0.55;

    /** HTML 标签检测正则 */
    private static final Pattern HTML_TAG_PATTERN = Pattern.compile("<[^>]+>");

    /** 控制字符检测（允许 \n \r \t 等标准空白） */
    private static final Pattern CONTROL_CHAR_PATTERN = Pattern.compile("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]");

    private final ChatRecordService chatRecordService;
    private final TagService tagService;
    private final CustomerService customerService;
    private final RestTemplate restTemplate;
    private final AiConfig aiConfig;
    private final TagMapper tagMapper;
    private final UserMapper userMapper;

    public AiSuggestionServiceImpl(ChatRecordService chatRecordService,
                                   TagService tagService,
                                   CustomerService customerService,
                                   RestTemplate restTemplate,
                                   AiConfig aiConfig,
                                   TagMapper tagMapper,
                                   UserMapper userMapper) {
        this.chatRecordService = chatRecordService;
        this.tagService = tagService;
        this.customerService = customerService;
        this.restTemplate = restTemplate;
        this.aiConfig = aiConfig;
        this.tagMapper = tagMapper;
        this.userMapper = userMapper;
    }

    @Override
    @Async("taskExecutor")
    public CompletableFuture<Void> suggestTagsForCustomer(Long customerId) {
        logger.info("AI 打标开始，客户ID: {}", customerId);
        logger.info("AI 配置: {}", aiConfig.toString());

        try {
            List<ChatRecord> records = chatRecordService.getRecordsByCustomerId(customerId);
            if (records == null || records.isEmpty()) {
                logger.warn("客户ID {} 暂无聊天记录", customerId);
                return CompletableFuture.completedFuture(null);
            }

            String chatContent = records.stream()
                    .map(ChatRecord::getContent)
                    .collect(Collectors.joining("\n\n"));

            List<Tag> allTags = tagMapper.selectVisible(resolveUserIdForQuery());
            if (allTags == null || allTags.isEmpty()) {
                logger.warn("系统标签库为空");
                return CompletableFuture.completedFuture(null);
            }

            String tagList = allTags.stream()
                    .map(Tag::getName)
                    .collect(Collectors.joining(", "));
            logger.info("AI 可选标签列表: [{}]", tagList);

            String prompt = buildPrompt(chatContent, tagList);
            logger.debug("AI Prompt:\n{}", prompt);

            String aiResponse = callAiApi(prompt);
            logger.debug("AI 原始响应:\n{}", aiResponse);

            JsonNode parsed = parseAiResponse(aiResponse);

            AiSuggestion suggestion = new AiSuggestion();
            suggestion.setCustomerId(customerId);
            suggestion.setSuggestedTags(parsed.toString());
            suggestion.setReason(extractReason(aiResponse));
            suggestion.setStatus("PENDING");
            suggestion.setCreateTime(LocalDateTime.now());

            this.save(suggestion);
            logger.info("AI 打标完成，客户ID: {}，建议标签: {}", customerId, suggestion.getSuggestedTags());
        } catch (Exception e) {
            logger.error("AI 打标失败，客户ID: {}", customerId, e);
        }

        return CompletableFuture.completedFuture(null);
    }

    @Override
    public AiSuggestion getPendingSuggestion(Long customerId) {
        LambdaQueryWrapper<AiSuggestion> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AiSuggestion::getCustomerId, customerId)
                .eq(AiSuggestion::getStatus, "PENDING")
                .orderByDesc(AiSuggestion::getCreateTime)
                .last("LIMIT 1");
        return this.getOne(queryWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void acceptSuggestion(Long suggestionId) {
        AiSuggestion suggestion = this.getById(suggestionId);
        if (suggestion == null) {
            throw new RuntimeException("AI建议不存在");
        }
        if (!"PENDING".equals(suggestion.getStatus())) {
            throw new RuntimeException("该建议已处理");
        }

        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode tagsNode = mapper.readTree(suggestion.getSuggestedTags());

            List<String> tagNames = new ArrayList<>();
            if (tagsNode.has("existing")) {
                JsonNode existing = tagsNode.get("existing");
                if (existing.isArray()) {
                    for (JsonNode node : existing) {
                        tagNames.add(node.asText());
                    }
                }
                if (tagsNode.has("new")) {
                    JsonNode newTags = tagsNode.get("new");
                    if (newTags.isArray()) {
                        for (JsonNode node : newTags) {
                            tagNames.add(node.asText());
                        }
                    }
                }
            } else {
                JsonNode tagArray = tagsNode.has("suggested_tags") ? tagsNode.get("suggested_tags") : tagsNode;
                if (tagArray.isArray()) {
                    for (JsonNode node : tagArray) {
                        String tag = node.asText();
                        if (tag != null && !tag.isEmpty()) {
                            tagNames.add(tag);
                        }
                    }
                }
            }

            logger.info("AI建议的标签: {}", tagNames);

            // 校验并创建新标签
            for (String tagName : tagNames) {
                String validated = validateTagName(tagName);
                Tag existingTag = findVisibleTagByName(validated);
                if (existingTag == null) {
                    Tag newTag = new Tag();
                    newTag.setName(validated);
                    newTag.setColor("#409EFF");
                    tagService.save(newTag);
                    logger.info("自动创建新标签: {}", validated);
                }
            }

            // 查找所有标签 ID
            List<Tag> resolvedTags = resolveTagIds(tagNames);

            if (!resolvedTags.isEmpty()) {
                List<Long> tagIds = resolvedTags.stream().map(Tag::getId).collect(Collectors.toList());
                customerService.tagCustomerIncremental(suggestion.getCustomerId(), tagIds, 1L);
            } else {
                logger.warn("未找到匹配的标签，标签名: {}", tagNames);
            }

            suggestion.setStatus("ACCEPTED");
            suggestion.setProcessTime(LocalDateTime.now());
            this.updateById(suggestion);
            logger.info("AI建议已采纳，客户ID: {}，标签: {}", suggestion.getCustomerId(), tagNames);
        } catch (Exception e) {
            logger.error("采纳AI建议失败", e);
            throw new RuntimeException("采纳AI建议失败: " + e.getMessage(), e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectSuggestion(Long suggestionId) {
        AiSuggestion suggestion = this.getById(suggestionId);
        if (suggestion == null) {
            throw new RuntimeException("AI建议不存在");
        }
        suggestion.setStatus("REJECTED");
        suggestion.setProcessTime(LocalDateTime.now());
        this.updateById(suggestion);
        logger.info("AI建议已拒绝，建议ID: {}", suggestionId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmSuggestion(ConfirmSuggestionRequest request) {
        logger.info("确认AI建议: {}", request);

        AiSuggestion suggestion = this.getById(request.getSuggestionId());
        if (suggestion == null) {
            throw new RuntimeException("AI建议不存在");
        }
        if (!"PENDING".equals(suggestion.getStatus())) {
            throw new RuntimeException("该建议已处理");
        }

        // ========== Defect #4: 输入校验 ==========
        validateNewTagNames(request.getNewTagNames());

        // ========== Defect #1: 语义去重检测 ==========
        List<String> semanticConflicts = detectSemanticConflicts(
                request.getExistingTagNames(), request.getNewTagNames());
        if (!semanticConflicts.isEmpty()) {
            throw new RuntimeException("以下新标签与现有标签语义重复，请重新选择：" +
                    String.join(", ", semanticConflicts));
        }

        Set<String> allTagNames = new HashSet<>();
        List<Long> allTagIds = new ArrayList<>();
        List<String> missingTags = new ArrayList<>();

        // 1. 处理现有标签
        if (request.getExistingTagNames() != null) {
            for (String rawName : request.getExistingTagNames()) {
                String name = rawName.trim();
                Tag tag = findVisibleTagByName(name);
                if (tag != null && allTagNames.add(name)) {
                    allTagIds.add(tag.getId());
                } else if (tag == null) {
                    // Defect #7: 收集缺失标签名，而非静默跳过
                    missingTags.add(name);
                    logger.warn("现有标签已不存在或已被删除: {}", name);
                }
            }
        }

        // Defect #7: 缺失标签明确报错
        if (!missingTags.isEmpty()) {
            throw new RuntimeException("以下标签已不存在，请刷新后重试：" + String.join(", ", missingTags));
        }

        // 2. 处理新标签
        if (request.getNewTagNames() != null) {
            for (String rawName : request.getNewTagNames()) {
                String name = rawName.trim();
                if (!allTagNames.add(name)) {
                    continue; // 去重
                }

                Tag existingTag = findVisibleTagByName(name);
                if (existingTag != null) {
                    allTagNames.add(name);
                    allTagIds.add(existingTag.getId());
                    logger.info("新标签在可见范围内已存在，复用: {}", name);
                } else {
                    Tag newTag = new Tag();
                    newTag.setName(name);
                    newTag.setColor("#E6A23C");
                    tagService.save(newTag);
                    allTagIds.add(newTag.getId());
                    logger.info("动态造词完成，创建新标签: {}", name);
                }
            }
        }

        if (allTagIds.isEmpty()) {
            throw new RuntimeException("未选择任何有效标签");
        }

        // 3. Defect #6: 使用增量打标避免并发丢失
        customerService.tagCustomerIncremental(request.getCustomerId(), allTagIds, 1L);

        // 4. 更新建议状态
        suggestion.setStatus("ACCEPTED");
        suggestion.setProcessTime(LocalDateTime.now());
        this.updateById(suggestion);

        logger.info("AI建议确认完成，客户ID: {}，标签: {}, 新创建: {}",
                request.getCustomerId(), allTagNames, request.getNewTagNames());
    }

    // ================================================================
    //  Defect #4: 标签名称校验
    // ================================================================

    /**
     * 校验单个标签名称，返回规范化后的名称
     * @throws RuntimeException 校验不通过时抛出
     */
    private String validateTagName(String rawName) {
        if (rawName == null) {
            throw new RuntimeException("标签名称不能为 null");
        }

        String trimmed = rawName.trim();
        if (trimmed.isEmpty()) {
            throw new RuntimeException("标签名称不能为空字符串");
        }

        // 长度校验
        if (trimmed.length() > TAG_NAME_MAX_LENGTH) {
            throw new RuntimeException("标签名称不能超过 " + TAG_NAME_MAX_LENGTH + " 个字符，当前: " + trimmed);
        }

        // 检测 HTML 标签
        if (HTML_TAG_PATTERN.matcher(trimmed).find()) {
            throw new RuntimeException("标签名称不能包含 HTML 标签: " + trimmed);
        }

        // 检测控制字符
        if (CONTROL_CHAR_PATTERN.matcher(trimmed).find()) {
            throw new RuntimeException("标签名称包含非法控制字符: " + trimmed);
        }

        return trimmed;
    }

    /**
     * 批量校验新标签名称
     */
    private void validateNewTagNames(List<String> tagNames) {
        if (tagNames == null || tagNames.isEmpty()) {
            return;
        }
        for (String name : tagNames) {
            validateTagName(name);
        }
    }

    // ================================================================
    //  Defect #1: 语义去重检测
    // ================================================================

    /**
     * 检测新标签是否与现有标签语义重复
     * @return 存在冲突的新标签名列表
     */
    private List<String> detectSemanticConflicts(List<String> existingNames, List<String> newNames) {
        List<String> conflicts = new ArrayList<>();
        if (existingNames == null || existingNames.isEmpty() || newNames == null || newNames.isEmpty()) {
            return conflicts;
        }

        // 预处理现有标签
        List<String> normalizedExisting = existingNames.stream()
                .map(this::normalizeTagName)
                .filter(n -> !n.isEmpty())
                .collect(Collectors.toList());

        for (String newName : newNames) {
            String normalizedNew = normalizeTagName(newName);
            if (normalizedNew.isEmpty()) {
                continue;
            }

            for (String normExisting : normalizedExisting) {
                // 精确匹配（大小写不敏感）
                if (normExisting.equals(normalizedNew)) {
                    conflicts.add(newName);
                    logger.warn("语义去重命中: 新标签'{}' 与现有标签完全匹配", newName);
                    break;
                }

                // 包含关系：一个包含另一个
                if (normExisting.contains(normalizedNew) || normalizedNew.contains(normExisting)) {
                    conflicts.add(newName);
                    logger.warn("语义去重命中: 新标签'{}' 与'{}' 存在包含关系", newName, normExisting);
                    break;
                }

                // Jaccard 字符级相似度（对中文标签有效）
                double similarity = jaccardSimilarity(normalizedNew, normExisting);
                if (similarity >= SIMILARITY_THRESHOLD) {
                    conflicts.add(newName);
                    logger.warn("语义去重命中: 新标签'{}' 与'{}' 相似度={}", newName, normExisting,
                            String.format("%.2f", similarity));
                    break;
                }
            }
        }

        return conflicts;
    }

    /**
     * 规范化标签名：去空格、转小写、去标点
     */
    private String normalizeTagName(String name) {
        if (name == null) return "";
        return name.trim()
                .toLowerCase()
                .replaceAll("[\\s　]+", "")       // 去除所有空白（含全角空格）
                .replaceAll("[\\p{P}\\p{S}]+", "") // 去除标点和符号
                .replaceAll("[·•●○◎●]", "");       // 特殊符号
    }

    /**
     * Jaccard 相似度：基于字符集合的交集 / 并集
     * 适用于中文短文本的相似度比较
     */
    private double jaccardSimilarity(String a, String b) {
        if (a == null || b == null) return 0.0;
        if (a.isEmpty() && b.isEmpty()) return 1.0;
        if (a.isEmpty() || b.isEmpty()) return 0.0;

        Set<Character> setA = new HashSet<>();
        for (char c : a.toCharArray()) setA.add(c);

        Set<Character> setB = new HashSet<>();
        for (char c : b.toCharArray()) setB.add(c);

        // 交集
        Set<Character> intersection = new HashSet<>(setA);
        intersection.retainAll(setB);

        // 并集
        Set<Character> union = new HashSet<>(setA);
        union.addAll(setB);

        return (double) intersection.size() / union.size();
    }

    /**
     * 解析标签名列表为 Tag 实体（自动去重）
     */
    // ================================================================
    //  数据隔离辅助
    // ================================================================

    private Long resolveUserIdForQuery() {
        if (UserContext.isAdmin()) return null;
        String username = UserContext.getCurrentUsername().orElse(null);
        if (username == null) return null;
        User user = userMapper.selectByUsername(username);
        return user != null ? user.getId() : null;
    }

    /** 在用户可见范围内按名称精确查找标签 */
    private Tag findVisibleTagByName(String name) {
        if (name == null || name.trim().isEmpty()) return null;
        List<Tag> visible = tagMapper.selectVisible(resolveUserIdForQuery());
        return visible.stream()
                .filter(t -> name.trim().equals(t.getName()) && t.getDeleted() == 0)
                .findFirst()
                .orElse(null);
    }

    private List<Tag> resolveTagIds(List<String> tagNames) {
        if (tagNames == null || tagNames.isEmpty()) {
            return new ArrayList<>();
        }
        // 仅在用户可见范围内查找
        List<Tag> visible = tagMapper.selectVisible(resolveUserIdForQuery());
        return visible.stream()
                .filter(t -> tagNames.contains(t.getName()) && t.getDeleted() == 0)
                .collect(Collectors.toList());
    }

    // ================================================================
    //  Prompt 工程
    // ================================================================

    /**
     * 双通道 Prompt 工程：要求 AI 同时返回"匹配现有标签"和"建议新标签"
     */
    private String buildPrompt(String chatContent, String tagList) {
        return String.format(
                "你是一个资深的私域运营专家。请分析以下客户聊天记录，执行双重分析：\n\n" +
                "【任务一：匹配现有标签】\n" +
                "从以下现有标签库中选出最符合该客户的 1-3 个标签：\n" +
                "现有标签库：[%s]\n\n" +
                "【任务二：发现并创造新标签】\n" +
                "如果现有标签库无法精准描述该客户的特征，请创造 1-2 个全新的、精准的标签。\n" +
                "新标签必须是对客户特征的精准概括（如：露营爱好者、二次元发烧友、装修需求迫切），而不是对现有标签的同义替换。\n" +
                "如果现有标签已足够描述，new 字段返回空数组 []。\n\n" +
                "聊天记录：\n%s\n\n" +
                "请严格按以下 JSON 格式返回，不要有多余的话：\n" +
                "{\"existing\": [\"标签1\", \"标签2\"], \"new\": [\"新标签A\"], \"reason\": \"因为客户说了...所以推荐这些标签\"}",
                tagList, chatContent
        );
    }

    // ================================================================
    //  AI API 调用
    // ================================================================

    private String callAiApi(String prompt) {
        if (Boolean.TRUE.equals(aiConfig.getMockEnabled())) {
            logger.info("【Mock模式】跳过 AI API 调用，返回预设数据");
            return generateMockAiResponse(prompt);
        }

        String apiKey = aiConfig.getApiKey();
        if (apiKey == null || apiKey.isEmpty() || apiKey.startsWith("sk-your")) {
            throw new RuntimeException("AI API Key 未配置，请在 application-ai.yml 中配置 ai.api-key");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + apiKey);

        String requestBody = String.format(
                "{\"model\": \"%s\", \"messages\": [{\"role\": \"user\", \"content\": \"%s\"}], \"temperature\": 0.7}",
                aiConfig.getModel(), escapeJson(prompt)
        );

        HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(
                    aiConfig.getBaseUrl() + "/chat/completions",
                    entity,
                    String.class
            );
            return extractContentFromResponse(response.getBody());
        } catch (Exception e) {
            throw new RuntimeException("调用AI API失败: " + e.getMessage(), e);
        }
    }

    private String extractContentFromResponse(String responseBody) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(responseBody);
            JsonNode choices = root.get("choices");
            if (choices != null && choices.isArray() && choices.size() > 0) {
                return choices.get(0).get("message").get("content").asText();
            }
            throw new RuntimeException("AI API响应格式异常");
        } catch (Exception e) {
            throw new RuntimeException("解析AI API响应失败: " + e.getMessage(), e);
        }
    }

    private JsonNode parseAiResponse(String aiResponse) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            String jsonStr = aiResponse.trim();
            if (jsonStr.startsWith("```")) {
                int start = jsonStr.indexOf("{");
                int end = jsonStr.lastIndexOf("}") + 1;
                if (start >= 0 && end > start) {
                    jsonStr = jsonStr.substring(start, end);
                }
            }
            return mapper.readTree(jsonStr);
        } catch (Exception e) {
            throw new RuntimeException("解析AI返回的JSON失败: " + e.getMessage(), e);
        }
    }

    private String extractReason(String aiResponse) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            String jsonStr = aiResponse.trim();
            if (jsonStr.startsWith("```")) {
                int start = jsonStr.indexOf("{");
                int end = jsonStr.lastIndexOf("}") + 1;
                if (start >= 0 && end > start) {
                    jsonStr = jsonStr.substring(start, end);
                }
            }
            JsonNode root = mapper.readTree(jsonStr);
            if (root.has("reason")) {
                return root.get("reason").asText();
            }
            return "AI分析完成";
        } catch (Exception e) {
            return "AI分析完成";
        }
    }

    private String escapeJson(String input) {
        return input.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    // ========== Mock 模式方法 ==========

    private String generateMockAiResponse(String prompt) {
        String lowerPrompt = prompt.toLowerCase();

        if (lowerPrompt.contains("客户a") || lowerPrompt.contains("张三")) {
            return "{\"existing\": [\"活跃\"], \"new\": [\"二次元发烧友\"], \"reason\": \"【Mock数据】客户对二次元文化表现出浓厚兴趣，建议创建新标签'二次元发烧友'以精准描述其特征\"}";
        }

        if (lowerPrompt.contains("投资") || lowerPrompt.contains("理财") || lowerPrompt.contains("基金")) {
            return "{\"existing\": [\"高净值客户\"], \"new\": [\"投资意向强烈\"], \"reason\": \"【Mock数据】客户多次提及投资理财需求，推测为高净值投资意向用户，建议创建'投资意向强烈'标签\"}";
        } else if (lowerPrompt.contains("优惠") || lowerPrompt.contains("折扣") || lowerPrompt.contains("便宜")) {
            return "{\"existing\": [\"价格敏感\"], \"new\": [\"促销目标\"], \"reason\": \"【Mock数据】客户关注优惠活动，对价格较为敏感\"}";
        } else if (lowerPrompt.contains("贷款") || lowerPrompt.contains("借款") || lowerPrompt.contains("信用")) {
            return "{\"existing\": [\"贷款需求\"], \"new\": [\"信用良好\"], \"reason\": \"【Mock数据】客户咨询贷款相关业务\"}";
        } else if (lowerPrompt.contains("投诉") || lowerPrompt.contains("问题") || lowerPrompt.contains("不满")) {
            return "{\"existing\": [\"需关注\"], \"new\": [\"情绪敏感\"], \"reason\": \"【Mock数据】客户情绪较为负面，需要重点关注\"}";
        } else if (lowerPrompt.contains("咨询") || lowerPrompt.contains("了解") || lowerPrompt.contains("请问")) {
            return "{\"existing\": [\"潜在客户\"], \"new\": [\"意向待定\"], \"reason\": \"【Mock数据】客户在了解产品阶段，意向尚未明确\"}";
        } else {
            return "{\"existing\": [\"普通客户\"], \"new\": [], \"reason\": \"【Mock数据】根据聊天内容分析，无明显特征标签，无需创建新标签\"}";
        }
    }
}
