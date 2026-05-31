package com.example.crm.service.impl;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.crm.common.UserContext;
import com.example.crm.config.GraphRuleEngine;
import com.example.crm.config.GraphRuleEngine.NodeCategory;
import com.example.crm.config.GraphRuleEngine.RelationType;
import com.example.crm.dao.CustomerMapper;
import com.example.crm.dao.CustomerTagMapper;
import com.example.crm.dao.TagMapper;
import com.example.crm.dao.UserMapper;
import com.example.crm.entity.Customer;
import com.example.crm.entity.CustomerTag;
import com.example.crm.entity.Tag;
import com.example.crm.entity.User;
import com.example.crm.service.GraphRelationService;

@Service
public class GraphRelationServiceImpl implements GraphRelationService {

    private static final Logger log = LoggerFactory.getLogger(GraphRelationServiceImpl.class);

    private final CustomerMapper customerMapper;
    private final TagMapper tagMapper;
    private final CustomerTagMapper customerTagMapper;
    private final UserMapper userMapper;

    public GraphRelationServiceImpl(CustomerMapper customerMapper,
                                    TagMapper tagMapper,
                                    CustomerTagMapper customerTagMapper,
                                    UserMapper userMapper) {
        this.customerMapper = customerMapper;
        this.tagMapper = tagMapper;
        this.customerTagMapper = customerTagMapper;
        this.userMapper = userMapper;
    }

    // ================================================================
    //  数据权限：解析当前用户视角
    //  管理员 -> null（不过滤，看全部）
    //  普通用户 -> 自己的 user ID（按 createBy 过滤）
    // ================================================================

    /**
     * 返回当前用户的客户过滤条件
     * null == 管理员，不做过滤
     */
    private Long resolveOwnerFilter() {
        if (UserContext.isAdmin()) {
            log.debug("图谱查询：管理员模式，不过滤客户");
            return null;
        }
        Long userId = getCurrentUserId();
        log.debug("图谱查询：用户模式，仅展示 createBy={} 的客户", userId);
        return userId;
    }

    /**
     * 加载客户列表，自动应用权限过滤
     */
    private List<Customer> loadCustomersForCurrentUser() {
        LambdaQueryWrapper<Customer> query = new LambdaQueryWrapper<Customer>()
                .eq(Customer::getDeleted, 0);

        Long ownerFilter = resolveOwnerFilter();
        if (ownerFilter != null) {
            query.eq(Customer::getCreateBy, ownerFilter);
        }

        return customerMapper.selectList(query);
    }

    /**
     * 获取当前登录用户的 ID
     */
    private Long getCurrentUserId() {
        String username = UserContext.getCurrentUsername().orElse(null);
        if (username == null) {
            log.warn("无法获取当前用户名，数据隔离失效");
            return null;
        }
        User user = userMapper.selectByUsername(username);
        return user != null ? user.getId() : null;
    }

    // ================================================================
    //  findRelations() — 兼容旧调用方（已加权限过滤）
    // ================================================================

    @Override
    public List<Map<String, Object>> findRelations() {
        List<Customer> allCustomers = loadCustomersForCurrentUser();
        if (allCustomers == null || allCustomers.isEmpty()) {
            return Collections.emptyList();
        }

        Tag guangzhouTag = tagMapper.selectOne(
                new LambdaQueryWrapper<Tag>()
                        .eq(Tag::getName, "广州")
                        .eq(Tag::getDeleted, 0)
        );
        if (guangzhouTag == null) {
            log.warn("未找到「广州」标签，关系图谱返回空");
            return Collections.emptyList();
        }

        List<CustomerTag> guangzhouCustomerTags = customerTagMapper.selectList(
                new LambdaQueryWrapper<CustomerTag>()
                        .eq(CustomerTag::getTagId, guangzhouTag.getId())
        );
        Set<Long> guangzhouCustomerIds = guangzhouCustomerTags.stream()
                .map(CustomerTag::getCustomerId)
                .collect(Collectors.toSet());

        Map<String, List<Customer>> phoneTailGroups = new HashMap<>();
        for (Customer c : allCustomers) {
            if (c.getPhone() != null && c.getPhone().length() >= 2) {
                String tail = c.getPhone().substring(c.getPhone().length() - 2);
                phoneTailGroups.computeIfAbsent(tail, k -> new ArrayList<>()).add(c);
            }
        }

        List<Map<String, Object>> relations = new ArrayList<>();
        for (List<Customer> group : phoneTailGroups.values()) {
            if (group.size() < 2) continue;
            for (int i = 0; i < group.size(); i++) {
                for (int j = i + 1; j < group.size(); j++) {
                    Customer a = group.get(i);
                    Customer b = group.get(j);
                    if (guangzhouCustomerIds.contains(a.getId()) && guangzhouCustomerIds.contains(b.getId())) {
                        Map<String, Object> edge = new LinkedHashMap<>();
                        edge.put("source", a.getId().toString());
                        edge.put("sourceName", a.getName());
                        edge.put("target", b.getId().toString());
                        edge.put("targetName", b.getName());
                        edge.put("label", "疑似同事");
                        relations.add(edge);
                    }
                }
            }
        }

        log.info("关系图谱计算完成（权限过滤后），共发现 {} 条关系", relations.size());
        return relations;
    }

    // ================================================================
    //  analyzeGraph() — 完整图谱（节点 + 边 + 图例），已加权限过滤
    // ================================================================

    @Override
    public Map<String, Object> analyzeGraph() {
        // 1. 按权限加载客户
        List<Customer> allCustomers = loadCustomersForCurrentUser();
        if (allCustomers == null || allCustomers.isEmpty()) {
            log.info("图谱分析：当前用户无客户数据");
            return emptyGraphResult();
        }

        // 2. 仅加载当前客户的标签
        Set<Long> visibleCustomerIds = allCustomers.stream()
                .map(Customer::getId)
                .collect(Collectors.toSet());
        Map<Long, List<String>> customerTagMap = buildCustomerTagMap(visibleCustomerIds);

        // 3. 节点分类
        List<Map<String, Object>> nodes = new ArrayList<>();
        List<Map<String, Object>> edges = new ArrayList<>();

        for (Customer c : allCustomers) {
            List<String> tagNames = customerTagMap.getOrDefault(c.getId(), Collections.emptyList());
            NodeCategory category = GraphRuleEngine.classifyNode(
                    tagNames, c.getLastContactTime(), c.getIntimacyScore()
            );

            Map<String, Object> node = new LinkedHashMap<>();
            node.put("id", c.getId().toString());
            node.put("name", c.getName());
            node.put("category", category.name());
            node.put("categoryLabel", category.getLabel());
            node.put("color", GraphRuleEngine.getNodeColor(category));
            node.put("tags", tagNames);
            node.put("lastContactTime", c.getLastContactTime() != null
                    ? c.getLastContactTime().toString() : null);
            node.put("intimacyScore", c.getIntimacyScore());
            node.put("ownerId", c.getOwnerId());
            node.put("createBy", c.getCreateBy());
            nodes.add(node);
        }

        // 4. 夜猫子群体连线（仅限当前用户可见的客户之间）
        List<Map<String, Object>> nightOwlNodeList = nodes.stream()
                .filter(n -> NodeCategory.NIGHT_OWL.name().equals(n.get("category")))
                .toList();

        for (int i = 0; i < nightOwlNodeList.size(); i++) {
            for (int j = i + 1; j < nightOwlNodeList.size(); j++) {
                String idA = (String) nightOwlNodeList.get(i).get("id");
                String idB = (String) nightOwlNodeList.get(j).get("id");
                Map<String, Object> edge = new LinkedHashMap<>();
                edge.put("source", idA);
                edge.put("target", idB);
                edge.put("label", RelationType.NIGHT_OWL_GROUP.getLabel());
                edge.put("lineStyle", Map.of(
                        "color", GraphRuleEngine.getEdgeColor(RelationType.NIGHT_OWL_GROUP),
                        "width", GraphRuleEngine.getEdgeWidth(RelationType.NIGHT_OWL_GROUP),
                        "curveness", 0.3
                ));
                edges.add(edge);
            }
        }

        // 5. 疑似同事连线（仅限当前用户可见的客户之间）
        Tag guangzhouTag = tagMapper.selectOne(
                new LambdaQueryWrapper<Tag>()
                        .eq(Tag::getName, "广州")
                        .eq(Tag::getDeleted, 0)
        );
        if (guangzhouTag != null) {
            List<CustomerTag> guangzhouCustomerTags = customerTagMapper.selectList(
                    new LambdaQueryWrapper<CustomerTag>()
                            .eq(CustomerTag::getTagId, guangzhouTag.getId())
            );
            Set<Long> guangzhouCustomerIds = guangzhouCustomerTags.stream()
                    .map(CustomerTag::getCustomerId)
                    .filter(visibleCustomerIds::contains) // 仅保留可见客户
                    .collect(Collectors.toSet());

            Map<String, List<Customer>> phoneTailGroups = new HashMap<>();
            for (Customer c : allCustomers) {
                if (c.getPhone() != null && c.getPhone().length() >= 2) {
                    String tail = c.getPhone().substring(c.getPhone().length() - 2);
                    phoneTailGroups.computeIfAbsent(tail, k -> new ArrayList<>()).add(c);
                }
            }

            for (List<Customer> group : phoneTailGroups.values()) {
                if (group.size() < 2) continue;
                for (int i = 0; i < group.size(); i++) {
                    for (int j = i + 1; j < group.size(); j++) {
                        Customer a = group.get(i);
                        Customer b = group.get(j);
                        if (guangzhouCustomerIds.contains(a.getId()) && guangzhouCustomerIds.contains(b.getId())) {
                            Map<String, Object> edge = new LinkedHashMap<>();
                            edge.put("source", a.getId().toString());
                            edge.put("target", b.getId().toString());
                            edge.put("label", RelationType.SUSPECTED_COLLEAGUE.getLabel());
                            edge.put("lineStyle", Map.of(
                                    "color", GraphRuleEngine.getEdgeColor(RelationType.SUSPECTED_COLLEAGUE),
                                    "width", GraphRuleEngine.getEdgeWidth(RelationType.SUSPECTED_COLLEAGUE),
                                    "curveness", 0.2
                            ));
                            edges.add(edge);
                        }
                    }
                }
            }
        }

        // 6. 图例
        Map<String, Object> legend = new LinkedHashMap<>();
        legend.put("nodes", List.of(
                Map.of("label", "普通客户", "color", GraphRuleEngine.getNodeColor(NodeCategory.NORMAL)),
                Map.of("label", "夜猫子高潜", "color", GraphRuleEngine.getNodeColor(NodeCategory.NIGHT_OWL)),
                Map.of("label", "低效客户", "color", GraphRuleEngine.getNodeColor(NodeCategory.LOW_EFFICIENCY))
        ));
        legend.put("edges", List.of(
                Map.of("label", "同夜群体（金色连线）", "color", GraphRuleEngine.getEdgeColor(RelationType.NIGHT_OWL_GROUP)),
                Map.of("label", "疑似同事（绿色连线）", "color", GraphRuleEngine.getEdgeColor(RelationType.SUSPECTED_COLLEAGUE))
        ));

        // 7. 组装
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("nodes", nodes);
        result.put("edges", edges);
        result.put("legend", legend);
        result.put("summary", Map.of(
                "totalNodes", nodes.size(),
                "nightOwlCount", (int) nodes.stream().filter(n -> NodeCategory.NIGHT_OWL.name().equals(n.get("category"))).count(),
                "lowEfficiencyCount", (int) nodes.stream().filter(n -> NodeCategory.LOW_EFFICIENCY.name().equals(n.get("category"))).count(),
                "edgeCount", edges.size()
        ));

        log.info("图谱分析完成（权限过滤后）：{} 个节点，{} 条连线", nodes.size(), edges.size());
        return result;
    }

    // ================================================================
    //  私有辅助方法
    // ================================================================

    /**
     * 构建 customerId -> List<tagName> 映射（仅限可见客户）
     */
    private Map<Long, List<String>> buildCustomerTagMap(Set<Long> visibleCustomerIds) {
        List<Tag> allTags = tagMapper.selectList(
                new LambdaQueryWrapper<Tag>().eq(Tag::getDeleted, 0)
        );
        Map<Long, String> tagIdToName = allTags.stream()
                .collect(Collectors.toMap(Tag::getId, Tag::getName));

        List<CustomerTag> allCustomerTags = customerTagMapper.selectList(
                new LambdaQueryWrapper<CustomerTag>()
                        .in(CustomerTag::getCustomerId, visibleCustomerIds)
        );

        Map<Long, List<String>> result = new HashMap<>();
        for (CustomerTag ct : allCustomerTags) {
            if (visibleCustomerIds.contains(ct.getCustomerId())) {
                String tagName = tagIdToName.get(ct.getTagId());
                if (tagName != null) {
                    result.computeIfAbsent(ct.getCustomerId(), k -> new ArrayList<>()).add(tagName);
                }
            }
        }
        return result;
    }

    /**
     * 查找或创建标签
     */
    private Long findOrCreateTag(String tagName) {
        Tag existing = tagMapper.selectOne(
                new LambdaQueryWrapper<Tag>()
                        .eq(Tag::getName, tagName)
                        .eq(Tag::getDeleted, 0)
        );
        if (existing != null) {
            return existing.getId();
        }
        Tag newTag = new Tag();
        newTag.setName(tagName);
        newTag.setColor("#409EFF");
        newTag.setCreateTime(LocalDateTime.now());
        newTag.setUpdateTime(LocalDateTime.now());
        newTag.setDeleted(0);
        tagMapper.insert(newTag);
        log.info("自动创建标签: {}", tagName);
        return newTag.getId();
    }

    private Map<String, Object> emptyGraphResult() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("nodes", Collections.emptyList());
        result.put("edges", Collections.emptyList());
        result.put("legend", Collections.emptyMap());
        result.put("summary", Map.of("totalNodes", 0, "nightOwlCount", 0, "lowEfficiencyCount", 0, "edgeCount", 0));
        return result;
    }
}
