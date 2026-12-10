package com.teamer.teapot.ai.core.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.teamer.teapot.ai.common.exception.BizException;
import lombok.Data;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * t_agent.feature 扩展功能配置模型（SPEC §16.6/§22.2/§24.3）：
 * 通用命名空间容器，消费 sandbox、storage 与 channel；未知顶层命名空间原样保留（不拒不改）。
 */
@Data
public class AgentFeature {

    public static final String NS_SANDBOX = "sandbox";
    /** 图片存储载体（SPEC §22.1）：base64 默认 / oss 记录引用 */
    public static final String NS_STORAGE = "storage";
    /** Channel 连接器（SPEC §24.3）：Agent 对外消息通道 */
    public static final String NS_CHANNEL = "channel";
    /** 运行期高级配置：thinking/采样参数/工具与迭代开关等（Agent 配置页 Basic Info + Tool & Advanced） */
    public static final String NS_RUNTIME = "runtime";
    /** MultiAgent（SPEC §25）：subagent 能力开关（缺省开启，对齐 SDK 默认） */
    public static final String NS_MULTIAGENT = "multiagent";
    /** 长期记忆（SPEC §25）：两层记忆管线开关与 flush 触发策略（缺省开启，对齐 SDK 默认） */
    public static final String NS_MEMORY = "memory";
    /** MCP Server 配置：Agent 可引用系统记录（record）或内联完整配置（transport + ...），不依赖系统配置 */
    public static final String NS_MCP = "mcp";
    /** 异步会话标题生成：开关 + 专用模型（缺省启用，跟随 Agent 主模型） */
    public static final String NS_SESSION_TITLE = "sessionTitle";
    /** 压缩摘要模型覆盖（trigger/keep 仍在 AgentDO 列，本命名空间仅 modelId） */
    public static final String NS_COMPACTION = "compaction";
    /** A2UI 界面生成（AgentScope a2ui 扩展）：Agent 画 UI 能力开关 + catalog 与停止语义配置 */
    public static final String NS_A2UI = "a2ui";
    /** 意图守卫（AgentScope jev 扩展）：JEV 判定用户请求意图，接受/拒绝规则可配置 */
    public static final String NS_GUARD = "guard";
    /** Agent 自带模型（SPEC §29）：用户自配 provider/模型名/baseUrl 与自己的 API Key（密文入库） */
    public static final String NS_CUSTOM_MODELS = "customModels";
    /** 工具分组（SPEC §31）：入组工具默认不进模型工具表，由模型经 meta tool 按名装备 */
    public static final String NS_TOOL_GROUPS = "toolGroups";

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Set<String> ISOLATION_SCOPES = Set.of("SESSION", "USER", "AGENT", "GLOBAL");
    private static final Set<String> PERSISTENCE_MODES = Set.of("NONE", "LOCAL_SNAPSHOT", "NAS");
    /** 沙箱链路可选值（SPEC §21.4）：auto=跟随全局配置 */
    private static final Set<String> SANDBOX_LINKS = Set.of("auto", "e2b", "agentrun");
    /** channel 会话粒度可选值（SPEC §24.3） */
    private static final Set<String> DM_SCOPES = Set.of("MAIN", "PER_PEER", "PER_CHANNEL_PEER");
    /** 记忆 flush 触发策略可选值（SPEC §25，对齐 MemoryConfig.FlushTrigger） */
    private static final Set<String> FLUSH_TRIGGERS = Set.of("always", "never", "throttled");
    /** 权限模式可选值（permission-system 落地：只读探索 / 阻止危险命令 / 全部放行） */
    private static final Set<String> PERMISSION_MODES = Set.of("EXPLORE", "BLOCK_DANGEROUS", "BYPASS");
    private static final List<String> NAS_MOUNT_PREFIXES = List.of("/home/", "/mnt/", "/data/");
    /** 闲置超时合法区间（SPEC §16.6） */
    private static final int IDLE_MIN_SECONDS = 300;
    private static final int IDLE_MAX_SECONDS = 21600;
    /** a2ui 单信封组件数上限（配置校验区间） */
    private static final int A2UI_MAX_COMPONENTS_LIMIT = 500;
    /** a2ui 用户界面偏好长度上限（进两份系统提示词，防配置失控） */
    private static final int A2UI_PREFERENCE_MAX_LENGTH = 1000;
    /** guard 规则条数上限与单条长度上限（拼接进一条 JEV 判断文本，防配置失控撑爆请求体） */
    private static final int GUARD_MAX_RULES = 30;
    /** 意图守卫拦截方式可选值：jev=JEV 决策模型 / llm=大模型判定 */
    private static final Set<String> GUARD_MODES = Set.of("jev", "llm");
    private static final int GUARD_MAX_RULE_LENGTH = 500;
    /**
     * 模型能力位可选值（与 t_model_entry.capabilities 同语义）。
     * 供应商白名单不在这里（SPEC §29.16）：接入哪几家由
     * {@code core/model/provider} 下的策略 Bean 决定，校验在 AgentService 用 ModelService.providers()。
     */
    private static final Set<String> MODEL_CAPABILITIES = Set.of("image", "video");
    /** 一个 Agent 只允许一个自带模型（存储仍是数组，便于按 modelId 查凭证与后续演进） */
    private static final int CUSTOM_MODEL_MAX = 1;
    /** 压缩尾部保留方式（SPEC §29.20）：dynamic 按窗口预算 / messages 按条数 / tokens 按固定预算 */
    private static final Set<String> COMPACTION_KEEP_MODES = Set.of("dynamic", "messages", "tokens");
    /**
     * 触发口径三态里只有 token 侧是互斥的：{@code dynamic}=按「窗口 − reserved」动态算，
     * {@code tokens}=固定阈值（仍与窗口预算取小，填得再大也超不过窗口）；{@code messages} 不改变
     * token 侧接线（框架里 token 触发无法关闭），它表示"把条数当主输入"，见 §29.22。
     */
    private static final Set<String> COMPACTION_TRIGGER_MODES = Set.of("dynamic", "messages", "tokens");
    /** 工具分组条数上限（SPEC §31）：每组的名字与说明都会进 meta tool 的 schema 与返回值，防配置撑爆上下文 */
    private static final int TOOL_GROUP_MAX = 20;
    /** 单组工具名条数上限 */
    private static final int TOOL_GROUP_MAX_TOOLS = 60;
    /** 组说明长度上限：模型装备该组时，说明原样拼进 meta tool 返回值当使用说明 */
    private static final int TOOL_GROUP_DESC_MAX = 500;
    /** 组名规则：进 meta tool 的 enum，也进说明文本，收紧字符集免得模型念不对 */
    private static final Pattern TOOL_GROUP_NAME_PATTERN = Pattern.compile("^[a-z][a-z0-9_-]{1,63}$");
    /** 工具名规则：MCP 工具按服务端自报的名字注册（本平台没开工具名前缀），故不能用 mcp__ 形态限定 */
    private static final Pattern TOOL_NAME_PATTERN = Pattern.compile("^[A-Za-z0-9_.-]{1,128}$");
    /** 框架保留组名：registerTool(Object) 注册的无分组工具都算在这一组，且始终激活 */
    private static final String TOOL_GROUP_RESERVED = "basic";
    /**
     * 不许入组的工具名（SPEC §31）：入组即"未激活就不进模型工具表"，而这两个必须始终可见 ——
     * {@code reset_equipped_tools} 是装备分组的唯一入口，藏起来等于分组再也打不开（死锁）；
     * skill 查看器同理，框架有意让它不分组，好让早于它存在的旧会话也能加载 skill。
     */
    private static final Set<String> TOOL_GROUP_UNGROUPABLE = Set.of(
            "reset_equipped_tools", "load_skill_through_path");

    /** 原始命名空间（保留未知项，序列化时原样写回） */
    private Map<String, Object> namespaces = new LinkedHashMap<>();

    /** 解析 feature JSON；null/空/非法 JSON 返回空 feature（非法 JSON 记警告不拒读） */
    public static AgentFeature parse(String json) {
        AgentFeature feature = new AgentFeature();
        if (json == null || json.isBlank()) {
            return feature;
        }
        try {
            Map<String, Object> map = MAPPER.readValue(json, new TypeReference<Map<String, Object>>() {
            });
            if (map != null) {
                feature.namespaces.putAll(map);
            }
        } catch (Exception e) {
            throw new BizException("Agent feature JSON 非法：" + e.getMessage());
        }
        return feature;
    }

    /** 序列化为入库 JSON（空命名空间返回 null，保持列为 NULL 语义） */
    public String toJson() {
        if (namespaces.isEmpty()) {
            return null;
        }
        try {
            return MAPPER.writeValueAsString(namespaces);
        } catch (Exception e) {
            throw new BizException("Agent feature 序列化失败：" + e.getMessage());
        }
    }

    /** sandbox 命名空间；未配置返回 null */
    @SuppressWarnings("unchecked")
    public Sandbox getSandbox() {
        Object raw = namespaces.get(NS_SANDBOX);
        if (!(raw instanceof Map)) {
            return null;
        }
        return MAPPER.convertValue(raw, Sandbox.class);
    }

    /** 写入/替换 sandbox 命名空间 */
    public void setSandbox(Sandbox sandbox) {
        if (sandbox == null) {
            namespaces.remove(NS_SANDBOX);
        } else {
            namespaces.put(NS_SANDBOX, MAPPER.convertValue(sandbox, new TypeReference<Map<String, Object>>() {
            }));
        }
    }

    /** storage 命名空间（SPEC §22.1）；未配置返回 null（按 base64 处理） */
    @SuppressWarnings("unchecked")
    public Storage getStorage() {
        Object raw = namespaces.get(NS_STORAGE);
        if (!(raw instanceof Map)) {
            return null;
        }
        return MAPPER.convertValue(raw, Storage.class);
    }

    /** 写入/替换 storage 命名空间 */
    public void setStorage(Storage storage) {
        if (storage == null) {
            namespaces.remove(NS_STORAGE);
        } else {
            namespaces.put(NS_STORAGE, MAPPER.convertValue(storage, new TypeReference<Map<String, Object>>() {
            }));
        }
    }

    /** channel 命名空间（SPEC §24.3）；未配置返回 null */
    @SuppressWarnings("unchecked")
    public Channel getChannel() {
        Object raw = namespaces.get(NS_CHANNEL);
        if (!(raw instanceof Map)) {
            return null;
        }
        return MAPPER.convertValue(raw, Channel.class);
    }

    /** 写入/替换 channel 命名空间 */
    public void setChannel(Channel channel) {
        if (channel == null) {
            namespaces.remove(NS_CHANNEL);
        } else {
            namespaces.put(NS_CHANNEL, MAPPER.convertValue(channel, new TypeReference<Map<String, Object>>() {
            }));
        }
    }

    /** runtime 命名空间；未配置返回 null */
    @SuppressWarnings("unchecked")
    public Runtime getRuntime() {
        Object raw = namespaces.get(NS_RUNTIME);
        if (!(raw instanceof Map)) {
            return null;
        }
        return MAPPER.convertValue(raw, Runtime.class);
    }

    /** 写入/替换 runtime 命名空间 */
    public void setRuntime(Runtime runtime) {
        if (runtime == null) {
            namespaces.remove(NS_RUNTIME);
        } else {
            namespaces.put(NS_RUNTIME, MAPPER.convertValue(runtime, new TypeReference<Map<String, Object>>() {
            }));
        }
    }

    /** multiagent 命名空间；未配置返回 null（按启用处理，对齐 SDK 默认） */
    @SuppressWarnings("unchecked")
    public MultiAgent getMultiAgent() {
        Object raw = namespaces.get(NS_MULTIAGENT);
        if (!(raw instanceof Map)) {
            return null;
        }
        return MAPPER.convertValue(raw, MultiAgent.class);
    }

    /** 写入/替换 multiagent 命名空间 */
    public void setMultiAgent(MultiAgent multiAgent) {
        if (multiAgent == null) {
            namespaces.remove(NS_MULTIAGENT);
        } else {
            namespaces.put(NS_MULTIAGENT, MAPPER.convertValue(multiAgent, new TypeReference<Map<String, Object>>() {
            }));
        }
    }

    /** memory 命名空间；未配置返回 null（按启用处理，对齐 SDK 默认） */
    @SuppressWarnings("unchecked")
    public Memory getMemory() {
        Object raw = namespaces.get(NS_MEMORY);
        if (!(raw instanceof Map)) {
            return null;
        }
        return MAPPER.convertValue(raw, Memory.class);
    }

    /** 写入/替换 memory 命名空间 */
    public void setMemory(Memory memory) {
        if (memory == null) {
            namespaces.remove(NS_MEMORY);
        } else {
            namespaces.put(NS_MEMORY, MAPPER.convertValue(memory, new TypeReference<Map<String, Object>>() {
            }));
        }
    }

    /** sessionTitle 命名空间；未配置返回 null（按启用处理） */
    @SuppressWarnings("unchecked")
    public SessionTitle getSessionTitle() {
        Object raw = namespaces.get(NS_SESSION_TITLE);
        if (!(raw instanceof Map)) {
            return null;
        }
        return MAPPER.convertValue(raw, SessionTitle.class);
    }

    /** 写入/替换 sessionTitle 命名空间 */
    public void setSessionTitle(SessionTitle sessionTitle) {
        if (sessionTitle == null) {
            namespaces.remove(NS_SESSION_TITLE);
        } else {
            namespaces.put(NS_SESSION_TITLE, MAPPER.convertValue(sessionTitle, new TypeReference<Map<String, Object>>() {
            }));
        }
    }

    /** compaction 命名空间；未配置返回 null */
    @SuppressWarnings("unchecked")
    public Compaction getCompaction() {
        Object raw = namespaces.get(NS_COMPACTION);
        if (!(raw instanceof Map)) {
            return null;
        }
        return MAPPER.convertValue(raw, Compaction.class);
    }

    /** 写入/替换 compaction 命名空间 */
    public void setCompaction(Compaction compaction) {
        if (compaction == null) {
            namespaces.remove(NS_COMPACTION);
        } else {
            namespaces.put(NS_COMPACTION, MAPPER.convertValue(compaction, new TypeReference<Map<String, Object>>() {
            }));
        }
    }

    /** mcp 命名空间；未配置返回 null */
    @SuppressWarnings("unchecked")
    public MCP getMcp() {
        Object raw = namespaces.get(NS_MCP);
        if (!(raw instanceof Map)) {
            return null;
        }
        return MAPPER.convertValue(raw, MCP.class);
    }

    /** 写入/替换 mcp 命名空间 */
    public void setMcp(MCP mcp) {
        if (mcp == null) {
            namespaces.remove(NS_MCP);
        } else {
            namespaces.put(NS_MCP, MAPPER.convertValue(mcp, new TypeReference<Map<String, Object>>() {
            }));
        }
    }

    /** a2ui 命名空间；未配置返回 null（按不启用处理，存量 Agent 零影响） */
    @SuppressWarnings("unchecked")
    public A2ui getA2ui() {
        Object raw = namespaces.get(NS_A2UI);
        if (!(raw instanceof Map)) {
            return null;
        }
        return MAPPER.convertValue(raw, A2ui.class);
    }

    /** 写入/替换 a2ui 命名空间 */
    public void setA2ui(A2ui a2ui) {
        if (a2ui == null) {
            namespaces.remove(NS_A2UI);
        } else {
            namespaces.put(NS_A2UI, MAPPER.convertValue(a2ui, new TypeReference<Map<String, Object>>() {
            }));
        }
    }

    /** guard 命名空间；未配置返回 null（按不启用处理） */
    @SuppressWarnings("unchecked")
    public Guard getGuard() {
        Object raw = namespaces.get(NS_GUARD);
        if (!(raw instanceof Map)) {
            return null;
        }
        return MAPPER.convertValue(raw, Guard.class);
    }

    /** 写入/替换 guard 命名空间 */
    public void setGuard(Guard guard) {
        if (guard == null) {
            namespaces.remove(NS_GUARD);
        } else {
            namespaces.put(NS_GUARD, MAPPER.convertValue(guard, new TypeReference<Map<String, Object>>() {
            }));
        }
    }

    /** customModels 命名空间（SPEC §29）；未配置返回空表 */
    public List<CustomModel> getCustomModels() {
        Object raw = namespaces.get(NS_CUSTOM_MODELS);
        if (!(raw instanceof List)) {
            return List.of();
        }
        List<CustomModel> list = MAPPER.convertValue(raw, new TypeReference<List<CustomModel>>() {
        });
        return list == null ? List.of() : list;
    }

    /** 写入/替换 customModels 命名空间（空列表 = 移除该命名空间） */
    public void setCustomModels(List<CustomModel> customModels) {
        if (customModels == null || customModels.isEmpty()) {
            namespaces.remove(NS_CUSTOM_MODELS);
        } else {
            namespaces.put(NS_CUSTOM_MODELS, MAPPER.convertValue(customModels,
                    new TypeReference<List<Map<String, Object>>>() {
                    }));
        }
    }

    /** toolGroups 命名空间（SPEC §31）；未配置返回空表（= 不分组，工具全部照常可见） */
    public List<ToolGroup> getToolGroups() {
        Object raw = namespaces.get(NS_TOOL_GROUPS);
        if (!(raw instanceof List)) {
            return List.of();
        }
        List<ToolGroup> list = MAPPER.convertValue(raw, new TypeReference<List<ToolGroup>>() {
        });
        return list == null ? List.of() : list;
    }

    /** 写入/替换 toolGroups 命名空间（空列表 = 移除该命名空间） */
    public void setToolGroups(List<ToolGroup> toolGroups) {
        if (toolGroups == null || toolGroups.isEmpty()) {
            namespaces.remove(NS_TOOL_GROUPS);
        } else {
            namespaces.put(NS_TOOL_GROUPS, MAPPER.convertValue(toolGroups,
                    new TypeReference<List<Map<String, Object>>>() {
                    }));
        }
    }

    /**
     * 不许入组的工具名（SPEC §31）：配置校验与工具目录共用一份口径 ——
     * 目录里就不该把它们列成候选，否则用户拖进去才被保存拦下。
     */
    public static Set<String> ungroupableToolNames() {
        return TOOL_GROUP_UNGROUPABLE;
    }

    /**
     * 保存时强校验（SPEC §16.6/§22 校验表）：不合法直接抛 BizException 拒绝。
     * 记录存在性由 AgentService 补充校验（模型层不依赖 Service）。
     *
     * @param agentRunConfigured 全局 AgentRun 是否已接入（存量无记录 Agent 的兼容门控）
     */
    public void validate(boolean agentRunConfigured) {
        validateStorage();
        validateChannel();
        validateMcp();
        validateRuntime();
        validateMemory();
        validateA2ui();
        validateGuard();
        validateCustomModels();
        validateCompaction();
        validateToolGroups();
        Sandbox sb = getSandbox();
        if (sb == null) {
            return;
        }
        if (sb.isEnabled()) {
            // §22.2 启用沙箱必须有承载：系统记录，或自带 E2B 凭证（§29.17）；
            // 存量无记录 Agent 仍回落全局接入门控
            if (isBlank(sb.getSandboxRecord()) && !sb.isCustom() && !agentRunConfigured) {
                throw new BizException("启用沙箱必须选择沙箱记录（系统配置 - 沙箱中维护），或改用自带 E2B 凭证");
            }
        }
        if (sb.isEnabled() && sb.isCustom()) {
            assertCustomSandbox(sb);
        }
        if (sb.getIsolationScope() != null && !ISOLATION_SCOPES.contains(sb.getIsolationScope())) {
            throw new BizException("isolationScope 非法，可选值：" + ISOLATION_SCOPES);
        }
        if (sb.getLink() != null && !SANDBOX_LINKS.contains(sb.getLink())) {
            throw new BizException("link 非法，可选值：" + SANDBOX_LINKS);
        }
        if (sb.getPersistence() != null && !PERSISTENCE_MODES.contains(sb.getPersistence())) {
            throw new BizException("persistence 非法，可选值：" + PERSISTENCE_MODES);
        }
        if (sb.getIdleTimeoutSeconds() != null
                && (sb.getIdleTimeoutSeconds() < IDLE_MIN_SECONDS || sb.getIdleTimeoutSeconds() > IDLE_MAX_SECONDS)) {
            throw new BizException("idleTimeoutSeconds 超出范围（" + IDLE_MIN_SECONDS + "–" + IDLE_MAX_SECONDS + "）");
        }
        if (sb.getWorkspaceRoot() != null && !sb.getWorkspaceRoot().startsWith("/")) {
            throw new BizException("workspaceRoot 必须为绝对路径");
        }
        if ("NAS".equals(sb.getPersistence())) {
            Sandbox.Nas nas = sb.getNas();
            if (nas == null || isBlank(nas.getServerAddr()) || isBlank(nas.getMountDir())) {
                throw new BizException("persistence=NAS 时必须配置 nas.serverAddr 与 nas.mountDir");
            }
            if (NAS_MOUNT_PREFIXES.stream().noneMatch(p -> nas.getMountDir().startsWith(p))) {
                throw new BizException("nas.mountDir 必须以 /home/、/mnt/ 或 /data/ 开头（官方约束）");
            }
            if (sb.getWorkspaceRoot() != null && !sb.getWorkspaceRoot().startsWith(nas.getMountDir())) {
                throw new BizException("persistence=NAS 时 workspaceRoot 必须以 nas.mountDir 为前缀");
            }
        }
    }

    /**
     * 自带 E2B 承载的约束（SPEC §29.17）：与系统记录二选一、三项齐备、只走 e2b、不碰 NAS。
     * 不做逐字段混用 —— 一个 Agent 的沙箱要么整个是平台记录的，要么整个是用户自己的。
     */
    private void assertCustomSandbox(Sandbox sb) {
        if (!isBlank(sb.getSandboxRecord())) {
            throw new BizException("沙箱承载二选一：已选系统记录就不能再填自带 E2B 凭证");
        }
        if (!isBlank(sb.getLink()) && !"e2b".equalsIgnoreCase(sb.getLink().trim())) {
            throw new BizException("自带 E2B 凭证时 link 只能是 e2b 或留空");
        }
        // 密钥在 AgentService 封印（留空=沿用上一版密文）之后仍为空 = 用户从未填写，
        // 不放行 —— 静默回落平台 E2B 密钥会把用户自带沙箱的开销计费到系统账号
        if (isBlank(sb.getE2bApiKey()) || isBlank(sb.getE2bApiBaseUrl()) || isBlank(sb.getE2bDomain())) {
            throw new BizException("自带沙箱需要 E2B API Key、控制面地址、沙箱域名三项齐备");
        }
        // 模板 ID 是账号内的资源，拿平台默认模板去打用户自己的网关必然 404，故不允许回落
        if (isBlank(sb.getTemplateName())) {
            throw new BizException("自带沙箱必须指定该账号下的 E2B 模板名");
        }
        if ("NAS".equals(sb.getPersistence())) {
            throw new BizException("自带沙箱不支持 NAS 持久化（挂载点由服务端配置决定），请改用本地快照或不持久化");
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    /** storage 命名空间校验（SPEC §22.1）：mode 枚举 + oss 模式必选记录 */
    private void validateStorage() {
        Storage st = getStorage();
        if (st == null) {
            return;
        }
        String mode = st.getMode();
        if (!isBlank(mode) && !"base64".equals(mode) && !"oss".equals(mode)) {
            throw new BizException("storage.mode 非法，可选值：base64 / oss");
        }
        if ("oss".equals(mode) && isBlank(st.getStorageRecord())) {
            throw new BizException("图片存储选择 OSS 时必须选择一条 OSS 连接记录");
        }
    }

    /** runtime 命名空间校验：采样参数与迭代数区间，越界拒绝保存 */
    private void validateRuntime() {
        Runtime rt = getRuntime();
        if (rt == null) {
            return;
        }
        if (rt.getTemperature() != null && (rt.getTemperature() < 0 || rt.getTemperature() > 2)) {
            throw new BizException("temperature 超出范围（0–2）");
        }
        if (rt.getTopP() != null && (rt.getTopP() <= 0 || rt.getTopP() > 1)) {
            throw new BizException("topP 超出范围（0–1]）");
        }
        if (rt.getMaxTokens() != null && (rt.getMaxTokens() < 1 || rt.getMaxTokens() > 65536)) {
            throw new BizException("maxTokens 超出范围（1–65536）");
        }
        if (rt.getMaxIterations() != null && (rt.getMaxIterations() < 1 || rt.getMaxIterations() > 100)) {
            throw new BizException("maxIterations 超出范围（1–100）");
        }
        if (rt.getPermissionMode() != null && !PERMISSION_MODES.contains(rt.getPermissionMode())) {
            throw new BizException("permissionMode 非法，可选值：" + PERMISSION_MODES);
        }
    }

    /** channel 命名空间校验（SPEC §24.3）：启用必选记录、dmScope 枚举；与沙箱可共存（§24.2 修订） */
    private void validateChannel() {
        Channel ch = getChannel();
        if (ch == null || !ch.isEnabled()) {
            return;
        }
        if (isBlank(ch.getChannelRecord())) {
            throw new BizException("启用连接器必须选择一条连接器记录（系统配置 - 连接器中维护）");
        }
        if (ch.getDmScope() != null && !DM_SCOPES.contains(ch.getDmScope())) {
            throw new BizException("dmScope 非法，可选值：" + DM_SCOPES);
        }
    }

    /** memory 命名空间校验（SPEC §25）：flushTrigger 枚举；throttled 时节流分钟数区间 */
    private void validateMemory() {
        Memory mem = getMemory();
        if (mem == null) {
            return;
        }
        if (mem.getFlushTrigger() != null && !FLUSH_TRIGGERS.contains(mem.getFlushTrigger())) {
            throw new BizException("flushTrigger 非法，可选值：" + FLUSH_TRIGGERS);
        }
        if ("throttled".equals(mem.getFlushTrigger())) {
            Integer minutes = mem.getFlushThrottleMinutes();
            if (minutes == null || minutes < 1 || minutes > 1440) {
                throw new BizException("flushThrottleMinutes 超出范围（1–1440）");
            }
        }
    }

    /**
     * a2ui 命名空间校验：启用时 classpath catalogResource 必须真实存在；HTTP(S) catalog 由 SDK
     * 在 A2uiMiddleware 构造期读取，保存时不发网络请求；maxComponents 区间 [1,500]。
     */
    private void validateA2ui() {
        A2ui cfg = getA2ui();
        if (cfg == null || !Boolean.TRUE.equals(cfg.getEnabled())) {
            return;
        }
        if (cfg.getMaxComponents() != null
                && (cfg.getMaxComponents() < 1 || cfg.getMaxComponents() > A2UI_MAX_COMPONENTS_LIMIT)) {
            throw new BizException("a2ui maxComponents 超出范围（1–" + A2UI_MAX_COMPONENTS_LIMIT + "）");
        }
        String resource = cfg.getCatalogResource();
        if (!isBlank(resource)
                && !isRemoteCatalog(resource.trim())
                && AgentFeature.class.getClassLoader().getResource(resource.trim()) == null) {
            throw new BizException("a2ui catalogResource 不存在（服务端 classpath）：" + resource.trim());
        }
        String preference = cfg.getAppendPreference();
        if (preference != null && preference.trim().length() > A2UI_PREFERENCE_MAX_LENGTH) {
            throw new BizException("a2ui appendPreference 最多 " + A2UI_PREFERENCE_MAX_LENGTH + " 字符");
        }
    }

    private static boolean isRemoteCatalog(String resource) {
        String lower = resource.toLowerCase(Locale.ROOT);
        return lower.startsWith("http://") || lower.startsWith("https://");
    }

    /**
     * guard 命名空间校验：allowThreshold 区间 [0,1]；规则条数 ≤30、单条非空白且 ≤500 字符
     * （规则会被拼接成一条 JEV 判断文本，防止配置失控）。
     */
    private void validateGuard() {
        Guard gd = getGuard();
        if (gd == null || !Boolean.TRUE.equals(gd.getEnabled())) {
            return;
        }
        if (gd.getAllowThreshold() != null && (gd.getAllowThreshold() < 0 || gd.getAllowThreshold() > 1)) {
            throw new BizException("guard allowThreshold 超出范围（0–1）");
        }
        if (!isBlank(gd.getMode()) && !GUARD_MODES.contains(gd.getMode().trim().toLowerCase())) {
            throw new BizException("guard mode 非法，可选值：" + GUARD_MODES);
        }
        List<String> rules = List.of(
                gd.getAcceptIntents() == null ? List.<String>of() : gd.getAcceptIntents(),
                gd.getRejectIntents() == null ? List.<String>of() : gd.getRejectIntents())
                .stream().flatMap(List::stream).toList();
        if (rules.size() > GUARD_MAX_RULES) {
            throw new BizException("guard 意图规则最多 " + GUARD_MAX_RULES + " 条");
        }
        for (String rule : rules) {
            if (isBlank(rule)) {
                throw new BizException("guard 意图规则不能为空白条目");
            }
            if (rule.trim().length() > GUARD_MAX_RULE_LENGTH) {
                throw new BizException("guard 意图规则单条最多 " + GUARD_MAX_RULE_LENGTH + " 字符");
            }
        }
    }

    /** mcp 命名空间校验：启用时 mcpServers 不能为空；每条 server 必须 record 或 transport 二选一 */
    private void validateMcp() {
        MCP mcp = getMcp();
        if (mcp == null || !mcp.isEnabled()) {
            return;
        }
        if (mcp.getMcpServers() == null || mcp.getMcpServers().isEmpty()) {
            throw new BizException("启用 MCP 必须配置至少一条 MCP Server（引用系统记录或内联配置）");
        }
        for (MCP.Server srv : mcp.getMcpServers()) {
            boolean hasRecord = !isBlank(srv.getRecord());
            boolean hasTransport = !isBlank(srv.getTransport());
            if (!hasRecord && !hasTransport) {
                throw new BizException("MCP Server 必须指定 record（引用系统记录）或 transport（内联配置）");
            }
            if (hasTransport) {
                if ("stdio".equals(srv.getTransport()) && isBlank(srv.getCommand())) {
                    throw new BizException("MCP Server transport=stdio 时必须指定 command");
                }
                if (("streamable_http".equals(srv.getTransport()) || "sse".equals(srv.getTransport()))
                        && isBlank(srv.getUrl())) {
                    throw new BizException("MCP Server transport=" + srv.getTransport() + " 时必须指定 url");
                }
            }
        }
    }

    /** customModels 命名空间校验（SPEC §29）：供应商/模型名/能力位枚举，modelId 不得重复 */
    private void validateCustomModels() {
        List<CustomModel> list = getCustomModels();
        if (list.size() > CUSTOM_MODEL_MAX) {
            throw new BizException("自定义模型最多 " + CUSTOM_MODEL_MAX + " 个");
        }
        if (list.stream().map(CustomModel::modelId).distinct().count() != list.size()) {
            throw new BizException("自定义模型存在重复的 provider:modelName");
        }
        for (CustomModel cm : list) {
            if (isBlank(cm.getProvider()) || cm.getProvider().contains(":")) {
                throw new BizException("自定义模型必须指定供应商（provider 形如 dashscope / openai）");
            }
            if (isBlank(cm.getModelName())) {
                throw new BizException("自定义模型必须指定模型名");
            }
            // 校验发生在密钥入库之后，此处仍为空 = 用户从未填写且无历史密文可继承；
            // 不放行，否则解析时会静默回落平台密钥，把用户自带模型的调用计费到系统账号
            if (isBlank(cm.getApiKey())) {
                throw new BizException("自定义模型 " + cm.modelId() + " 必须填写 API Key");
            }
            if (!isBlank(cm.getBaseUrl()) && !cm.getBaseUrl().startsWith("http")) {
                throw new BizException("自定义模型 baseUrl 必须是 http(s) 地址");
            }
            for (String c : cm.capabilitySet()) {
                if (!MODEL_CAPABILITIES.contains(c)) {
                    throw new BizException("自定义模型能力位非法，可选值：" + MODEL_CAPABILITIES);
                }
            }
        }
    }

    /**
     * toolGroups 命名空间校验（SPEC §31）：组名唯一且合规则、每组非空、一个工具只能属于一个组、
     * 不许装入必须常显的工具。
     * 组内工具名是否与真实注册表对得上不在这里判 —— 那要构建一次 Agent 才知道，
     * 装配时对不上的名字按框架口径跳过并告警（拼错的名字不会让整轮对话失败）。
     */
    private void validateToolGroups() {
        List<ToolGroup> groups = getToolGroups();
        if (groups.isEmpty()) {
            return;
        }
        if (groups.size() > TOOL_GROUP_MAX) {
            throw new BizException("工具分组最多 " + TOOL_GROUP_MAX + " 个");
        }
        Set<String> names = new LinkedHashSet<>();
        // 一个工具只能属于一个组：框架的工具→组反向索引是一对一，重复归属时后写的覆盖先写的，
        // 界面上"两个组都有它"与运行时"只有一个组管得住它"会对不上，所以在保存期就拦掉
        Map<String, String> owner = new LinkedHashMap<>();
        for (ToolGroup group : groups) {
            String name = group.getName() == null ? "" : group.getName().trim();
            if (!TOOL_GROUP_NAME_PATTERN.matcher(name).matches()) {
                throw new BizException("工具分组名「" + name + "」非法：小写字母开头，仅含小写字母/数字/下划线/短横线，2-64 位");
            }
            if (TOOL_GROUP_RESERVED.equals(name)) {
                throw new BizException("basic 是框架保留组名（无分组工具都算在它里面且始终激活），请换一个");
            }
            if (!names.add(name)) {
                throw new BizException("工具分组名重复：" + name);
            }
            if (group.getDescription() != null && group.getDescription().trim().length() > TOOL_GROUP_DESC_MAX) {
                throw new BizException("工具分组 " + name + " 的说明最多 " + TOOL_GROUP_DESC_MAX + " 字符");
            }
            List<String> tools = group.getTools();
            if (tools == null || tools.isEmpty()) {
                throw new BizException("工具分组 " + name + " 里至少要放一个工具（空组对模型没有意义）");
            }
            if (tools.size() > TOOL_GROUP_MAX_TOOLS) {
                throw new BizException("工具分组 " + name + " 最多放 " + TOOL_GROUP_MAX_TOOLS + " 个工具");
            }
            Set<String> members = new LinkedHashSet<>();
            for (String tool : tools) {
                String toolName = tool == null ? "" : tool.trim();
                if (!TOOL_NAME_PATTERN.matcher(toolName).matches()) {
                    throw new BizException("工具分组 " + name + " 里的工具名「" + toolName + "」非法：仅含字母/数字/下划线/点/短横线，1-128 位");
                }
                if (TOOL_GROUP_UNGROUPABLE.contains(toolName)) {
                    throw new BizException("工具 " + toolName + " 必须始终对模型可见，不能放进分组");
                }
                if (!members.add(toolName)) {
                    throw new BizException("工具分组 " + name + " 里工具重复：" + toolName);
                }
                String previous = owner.put(toolName, name);
                if (previous != null) {
                    throw new BizException("工具 " + toolName + " 已经在分组 " + previous + " 里，一个工具只能属于一个组");
                }
            }
        }
    }

    /**
     * compaction 命名空间校验（SPEC §29.20）：尾部保留方式枚举，tokens 模式必须给正预算。
     * 裁剪/落盘只校验"数值若填则必须为正"，阈值本身交给框架默认。
     */
    private void validateCompaction() {
        Compaction c = getCompaction();
        if (c == null) {
            return;
        }
        if (!isBlank(c.getTriggerMode()) && !COMPACTION_TRIGGER_MODES.contains(c.getTriggerMode())) {
            throw new BizException("compaction.triggerMode 非法，可选值：dynamic / messages / tokens");
        }
        if ("tokens".equals(c.getTriggerMode())) {
            if (c.getTriggerTokens() == null || c.getTriggerTokens() <= 0) {
                throw new BizException("triggerMode=tokens 时必须指定正的 triggerTokens");
            }
        }
        requirePositive("compaction.reserved", c.getReserved());
        if (!isBlank(c.getKeepMode()) && !COMPACTION_KEEP_MODES.contains(c.getKeepMode())) {
            // 文案固定顺序：Set.of 的迭代顺序每次 JVM 启动都可能不同，不能直接进用户可见报错
            throw new BizException("compaction.keepMode 非法，可选值：dynamic / messages / tokens");
        }
        if ("tokens".equals(c.getKeepMode()) && (c.getKeepTokens() == null || c.getKeepTokens() <= 0)) {
            throw new BizException("keepMode=tokens 时必须指定正的 keepTokens");
        }
        Compaction.Prune prune = c.getPrune();
        if (prune != null) {
            requirePositive("compaction.prune.protectTokens", prune.getProtectTokens());
            requirePositive("compaction.prune.minimumTokens", prune.getMinimumTokens());
            requirePositive("compaction.prune.maxOutputChars", prune.getMaxOutputChars());
        }
        Compaction.Eviction ev = c.getEviction();
        if (ev != null) {
            requirePositive("compaction.eviction.maxResultChars", ev.getMaxResultChars());
            requirePositive("compaction.eviction.previewChars", ev.getPreviewChars());
        }
    }

    private static void requirePositive(String field, Integer value) {
        if (value != null && value <= 0) {
            throw new BizException(field + " 必须为正数");
        }
    }

    /** storage 命名空间结构（SPEC §22.1：图片存储载体按 Agent 选择，非全局） */
    @Data
    public static class Storage {
        /** base64（默认，图片随消息体传输）/ oss（上传为对象，消息体仅存 URL） */
        private String mode;
        /** mode=oss 时引用的 t_storage_config 记录名 */
        private String storageRecord;
    }

    /** channel 命名空间结构（SPEC §24.3：Agent 对外消息通道） */
    @Data
    public static class Channel {
        private boolean enabled;
        /** 引用的 t_channel_config 记录名（启用必填） */
        private String channelRecord;
        /** 会话粒度：MAIN / PER_PEER / PER_CHANNEL_PEER，缺省 PER_CHANNEL_PEER */
        private String dmScope;
    }

    /** multiagent 命名空间结构（SPEC §25：subagent 委派能力） */
    @Data
    public static class MultiAgent {
        /** false 时装配 disableSubagents + disableDynamicSubagents；缺省（无命名空间）启用 */
        private boolean enabled;
    }

    /** memory 命名空间结构（SPEC §25：两层长期记忆管线） */
    @Data
    public static class Memory {
        /** false 时装配 disableMemoryHooks + disableMemoryTools；缺省（无命名空间）启用 */
        private Boolean enabled;
        /** flush 触发策略：always（每次对话后）/ never（仅随压缩）/ throttled（节流）；缺省 always */
        private String flushTrigger;
        /** flushTrigger=throttled 时的最小间隔分钟数（1–1440） */
        private Integer flushThrottleMinutes;
        /** 记忆操作（flush + consolidation）专用模型，留空跟随 Agent 主模型 */
        private String modelId;
    }

    /** sessionTitle 命名空间结构：异步会话标题生成（开关 + 专用模型） */
    @Data
    public static class SessionTitle {
        /** false 时不挂载 SessionTitleGenMiddleware；缺省（无命名空间）启用 */
        private Boolean enabled;
        /** 标题生成专用模型，留空跟随 Agent 主模型 */
        private String modelId;
    }

    /** compaction 命名空间结构：压缩摘要模型覆盖（trigger/keep 仍在 AgentDO 列） */
    @Data
    public static class Compaction {
        /** 压缩摘要专用模型，留空跟随 Agent 主模型 */
        private String modelId;
        /**
         * 触发口径（SPEC §29.21/§29.22）：dynamic（默认）= 到「模型窗口 − reserved」才压；
         * tokens = 固定 token 阈值提前压（仍与窗口预算取小）；messages = 把条数当主输入，
         * token 侧接线与 dynamic 相同（框架里 token 触发关不掉，窗口预算仍会先触发）。
         * 条数触发（t_agent.compaction_trigger）与之并列、先到先算，不是互斥项。
         */
        private String triggerMode;
        /** triggerMode=tokens 时的 token 阈值（必须 &gt; 0） */
        private Integer triggerTokens;
        /** triggerMode=dynamic 时给摘要本身预留的缓冲 token（框架默认 20000） */
        private Integer reserved;
        /**
         * 尾部保留方式（SPEC §29.20）：dynamic（默认）= 按上下文窗口预算留尾部，此时
         * t_agent.compaction_keep 不参与；messages = 按条数留尾部（keepMessages 生效）；
         * tokens = 按固定 token 预算留尾部（keepTokens 生效）。
         * 框架里 keepTokens 三态是 0=条数 / &gt;0=静态预算 / -1=动态，这里换成可读枚举。
         */
        private String keepMode;
        /** keepMode=tokens 时的尾部 token 预算（必须 &gt; 0） */
        private Integer keepTokens;
        /** 工具结果聚合裁剪（框架默认开启，enabled=false 才关） */
        private Prune prune;
        /** 单条超大工具输出落盘换占位（框架默认开启，阈值 80k 字符） */
        private Eviction eviction;

        /** 聚合裁剪参数：只保护最近 protectTokens，可裁总量过 minimumTokens 才动手 */
        @Data
        public static class Prune {
            private boolean enabled;
            private Integer protectTokens;
            private Integer minimumTokens;
            private Integer maxOutputChars;
        }

        /** 单条输出宽度控制：超 maxResultChars 的产物写工作区文件，上下文里换成占位 + readFile 提示 */
        @Data
        public static class Eviction {
            private boolean enabled;
            private Integer maxResultChars;
            private Integer previewChars;
        }
    }

    /**
     * Agent 自带模型（SPEC §29）：与 t_model_entry 同构，差别在凭证随 Agent 存——
     * {@code apiKey} 入库为 ConfigCryptoService 密文，接口回显一律清空并置 {@code hasApiKey}，
     * 密文不出服务端；保存时留空 = 沿用上一版该 modelId 的密文。
     */
    @Data
    public static class CustomModel {
        /** 供应商：dashscope / openai（openai 语义含任意 OpenAI 兼容网关） */
        private String provider;
        private String modelName;
        /** 下拉展示名，留空 = 显示 provider:modelName */
        private String displayName;
        /** 网关地址；留空回落服务端 OPENAI_BASE_URL */
        private String baseUrl;
        /** 用户自带的 API Key（写入明文 → 入库密文 → 回显空） */
        private String apiKey;
        /** 回显标记：服务端已存有该模型密钥 */
        private Boolean hasApiKey;
        /** 能力位，逗号分隔（image/video），与 t_model_entry.capabilities 同语义 */
        private String capabilities;
        /** 上下文窗口 token 数；0/空 = 未配置，回落系统入口与框架查表（SPEC §30.1） */
        private Integer contextWindowSize;

        /** 模型标识，与 t_model_entry 的 modelId 同构 */
        public String modelId() {
            return provider + ":" + modelName;
        }

        /** 能力位集合（小写去重）：决定 DashScope 端点与媒体模态守卫放行范围 */
        public Set<String> capabilitySet() {
            if (isBlank(capabilities)) {
                return Set.of();
            }
            Set<String> caps = new LinkedHashSet<>();
            for (String cap : capabilities.split(",")) {
                String c = cap.trim().toLowerCase(java.util.Locale.ROOT);
                if (!c.isEmpty()) {
                    caps.add(c);
                }
            }
            return Set.copyOf(caps);
        }
    }

    /**
     * a2ui 命名空间结构（AgentScope a2ui 扩展）：Agent 画 UI 能力。
     * 字段全部可空（null = 回落 A2uiConfig SDK 默认）；enabled 缺省不启用，存量 Agent 零影响。
     */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class A2ui {
        /** 是否启用（挂载 A2uiMiddleware，主 Agent 获得 a2ui_render / ask_user_question 表单档；组件目录与组件树由 SDK 内部渲染子 Agent 持有。未启用时 Web 链路仍有 ClarificationMiddleware 的纯文本 ask_user_question） */
        private Boolean enabled;
        /** 组件目录标识（信封 catalogId 字段），留空 = agentscope.io:a2ui/basic */
        private String catalogId;
        /** 组件目录资源：classpath 路径或 HTTP(S) URL；留空 = 扩展内置基础目录 */
        private String catalogResource;
        /**
         * 组件白名单（SDK A2uiConfig.catalogComponents）：只把这些组件编进渲染子 Agent 的目录指南，
         * 提交期也只接受这些组件，指南与校验接受范围同步收窄。留空 = 整个目录（存量行为）。
         * 名字必须是目录里声明的组件，写错在装配期报错并降级为不挂载；布局组件
         * （Row/Column/Card/List/Text）务必保留，否则剩下的组件拼不成界面。
         */
        private List<String> catalogComponents;
        /** 单信封组件数上限 [1,500]，留空 = 50 */
        private Integer maxComponents;
        /** surface 状态跨轮持久化（AgentStateStore），留空 = true；关闭则 surface 仅存活于单轮 */
        private Boolean surfacePersistEnabled;
        /**
         * 用户界面偏好（自由文本，可多行，一行一条）：同时追加进主模型系统提示词与
         * 渲染子 Agent 提示词（SDK A2uiConfig.appendPreference），留空 = 不追加。
         */
        private String appendPreference;
        /**
         * 渲染子模型显式关闭思考（DashScope enableThinking=false）：开启时渲染子 Agent
         * 使用本 Agent 模型的无思考实例（子模型输出结构化组件树，思考只会拖慢渲染）；
         * 留空/false = 不覆写，子模型跟随 Agent 主模型实例（思考随 Agent 级配置）。
         */
        private Boolean renderNoThinking;
        /**
         * 渲染后直接返回（SDK A2uiConfig.returnDirect）：开启时 a2ui_render 成功后跳过主模型收尾推理，
         * 直接将生成的 Envelope 作为闭合 ASSISTANT 消息输出；留空/false = 交给主模型收尾。
         */
        private Boolean returnDirect;
    }

    /**
     * guard 命名空间结构（AgentScope jev 扩展）：JEV 意图守卫。
     * 接受/拒绝意图各一组自由文本规则，装配时拼成一条判断文本对最新用户消息提问；
     * 未启用或两类规则都为空 → 不挂 JevIntentGuardMiddleware（存量 Agent 零影响）。
     */
    @Data
    public static class Guard {
        /** 是否启用意图守卫（jev 模式需服务端配置 TYPESAFE_API_KEY，缺失时跳过挂载并告警） */
        private Boolean enabled;
        /** 拦截方式：jev=JEV 决策模型（默认）/ llm=大模型判定 */
        private String mode;
        /** llm 模式的判定模型，留空 = 跟随 Agent 主模型 */
        private String modelId;
        /** 接受的意图（白名单语义，每条一句 instruction 文本） */
        private List<String> acceptIntents;
        /** 拒绝的意图（黑名单语义，每条一句 instruction 文本） */
        private List<String> rejectIntents;
        /** 放行阈值（仅 jev 模式）：P(允许) 低于该值即拒绝 [0,1]，留空 = 0.5（SDK 默认） */
        private Double allowThreshold;
        /** 拒答文案，留空 = 各模式内置默认 */
        private String denyMessage;
    }

    /**
     * mcp 命名空间结构：Agent 级 MCP Server 配置（引用系统记录 或 内联完整配置）。
     * 字段名即入库 JSON 的键名，与前端 {@code feature.mcp.mcpServers} 严格一致。
     *
     * <p>容忍未知键：这份 JSON 由前端写、由装配期读，键名一错位就不是"读成 null"而是
     * convertValue 抛 IllegalArgumentException —— 保存期校验与每轮 Agent 装配都会炸（SPEC §32，
     * 同 A2ui 的教训，§29.14）。忽略未知键后同样的错位退化成"没配 server"，
     * 由 {@link #validateMcp()} 给中文文案拦住。
     */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MCP {
        /** 是否启用 MCP 工具 */
        private boolean enabled;
        /** MCP Server 列表：每条可引用系统记录（record）或内联完整配置（transport + ...） */
        private List<Server> mcpServers;

        /** 单条 MCP Server 配置（record 与 inline 二选一） */
        @Data
        public static class Server {
            /** 引用 t_mcp_config 记录名（与 inline 配置二选一） */
            private String record;
            /** 传输协议：stdio / streamable_http / sse（inline 必填） */
            private String transport;
            /** stdio 启动命令（transport=stdio 时必填） */
            private String command;
            /** stdio 命令参数 */
            private List<String> args;
            /** 环境变量 */
            private Map<String, String> env;
            /** HTTP/SSE 远程 URL（transport=streamable_http/sse 时必填） */
            private String url;
            /** HTTP 请求头 */
            private Map<String, String> headers;
            /** 描述（仅展示用） */
            private String description;
        }
    }

    /**
     * toolGroups 命名空间的单条分组（SPEC §31）。
     * 存量行可能带着后来删掉的键，读时忽略而不是抛异常（同 A2ui 的教训，§29.14）。
     */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ToolGroup {
        /** 组名：模型在 meta tool 的 enum 里看到的就是它，也是装备/卸载的单位 */
        private String name;
        /** 组说明：模型装备该组时原样回给它当使用说明，写清"这组能做什么、什么时候该要" */
        private String description;
        /** 组内工具名（按名匹配注册表；未注册的名字框架静默忽略） */
        private List<String> tools;
    }

    /** runtime 命名空间结构：字段全部可空（null = 未配置，回落 SDK 默认 / 存量行为） */
    @Data
    public static class Runtime {
        /**
         * 思考模式三态（SPEC §29.15）：null=默认（不下发 enableThinking，混合思考模型跟随服务端默认，
         * 多为开启）/ true=显式开启 / false=显式关闭。仅 DashScope 生效，openai 供应商忽略。
         */
        private Boolean thinkingMode;
        /** 采样温度 [0,2] */
        private Double temperature;
        /** 核采样 (0,1] */
        private Double topP;
        /** 最大生成 tokens [1,65536] */
        private Integer maxTokens;
        /** 计划模式 */
        private Boolean enablePlanMode;
        /** shell 工具开关；null = 跟随沙箱启用（存量兼容） */
        private Boolean enableShell;
        /** OSS 文件上传/下载工具开关（upload_file / download_file，ToolProvidedMiddleware 挂载） */
        private Boolean enableOssFile;
        /** MCP 配置查询工具开关（list_mcp_servers / get_mcp_server，ToolProvidedMiddleware 挂载） */
        private Boolean enableMcpConfig;
        /** 生图/生视频工具开关（DashScopeMultiModalTool，ToolProvidedMiddleware 挂载，SPEC-media-gen §4.1） */
        private Boolean enableMediaGen;
        /** 各生成能力指定模型（SPEC-media-gen §4.8）：字段留空 = 跟随工具默认模型 */
        private MediaModels mediaModels;
        /** 权限模式（Agent 级默认，chat 面板可按请求覆盖）：EXPLORE / BLOCK_DANGEROUS / BYPASS；null = 不设权限上下文（存量行为） */
        private String permissionMode;
        /** 工具白名单（空 = 不限制） */
        private List<String> allowedTools;
        /** ReAct 最大迭代轮数 [1,100]；null = SDK 默认 */
        private Integer maxIterations;
        /** Pending tool 恢复：恢复运行时为孤儿 pending tool call 自动补合成错误结果，使 Agent 续跑而非报错；null = 关闭（SDK 默认） */
        private Boolean enablePendingToolRecovery;
    }

    /**
     * 生成模型指定（SPEC-media-gen §4.8）：按能力位给 DashScopeMultiModalTool 的六个生成工具锁定 model 入参。
     * 字段名与 runtime.mediaModels 的 JSON key 一一对应，同时也是 /api/model/media-models 目录的 field 标识；
     * 全部可空，空 = 不覆写、跟随工具默认模型（存量行为）。
     */
    @Data
    public static class MediaModels {
        /** 文生图（dashscope_text_to_image） */
        private String textToImage;
        /** 图生图/改图（dashscope_image_to_image） */
        private String imageToImage;
        /** 文生视频（dashscope_text_to_video） */
        private String textToVideo;
        /** 图生视频（dashscope_image_to_video） */
        private String imageToVideo;
        /** 首尾帧生视频（dashscope_first_and_last_frame_image_to_video） */
        private String frameToVideo;
        /** 文本转语音（dashscope_text_to_audio） */
        private String textToAudio;
    }

    /** sandbox 命名空间结构（字段缺省由 AgentRegistry 构建时回填，SPEC §16.6/§22.2） */
    @Data
    public static class Sandbox {
        private boolean enabled;
        /** 沙箱承载记录（§22.2）：引用 t_sandbox_config.name，链路由记录 linkType 决定 */
        private String sandboxRecord;
        /** 沙箱链路（存量兼容，§21.4）：auto（跟随全局）/ e2b / agentrun，仅无记录时生效 */
        private String link;
        /** SESSION/USER/AGENT/GLOBAL，缺省 SESSION */
        private String isolationScope;
        /** NONE/LOCAL_SNAPSHOT/NAS，缺省 LOCAL_SNAPSHOT */
        private String persistence;
        /** 覆盖全局默认模板 */
        private String templateName;
        /** 沙箱工作区根（绝对路径） */
        private String workspaceRoot;
        /** 闲置回收阈值（秒）300–21600 */
        private Integer idleTimeoutSeconds;
        private Nas nas;
        /**
         * 自带 E2B 凭证（SPEC §29.17）：任一字段非空即"自定义承载"，与 {@code sandboxRecord} 二选一、
         * 不混用 —— 半自带半系统的配置在排查时说不清是谁的沙箱。{@code e2bApiKey} 入库为
         * {@code ConfigCryptoService} 密文，出参清空并置 {@code hasE2bApiKey}（同 §29 自带模型）。
         */
        private String e2bApiKey;
        /** 自带 E2B 控制面地址（https://api.xxx/sandboxes） */
        private String e2bApiBaseUrl;
        /** 自带 E2B 沙箱域名（envd 访问域） */
        private String e2bDomain;
        /** 回显标记（派生值，不落库）：服务端已存有自带 E2B 密钥 */
        private Boolean hasE2bApiKey;

        /** 是否自带沙箱承载（任一 e2b 字段有值即算；校验要求三项齐备） */
        public boolean isCustom() {
            return !isBlank(e2bApiKey) || !isBlank(e2bApiBaseUrl) || !isBlank(e2bDomain);
        }

        @Data
        public static class Nas {
            private String serverAddr;
            private String mountDir;
            private String remotePath;
            private boolean enableTLS;
        }
    }
}
