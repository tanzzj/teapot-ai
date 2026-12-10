/** 后端统一响应（Result<T>） */
export interface Result<T> {
  code: number;
  message: string;
  data: T;
}

export interface PageData<T> {
  total: number;
  list: T[];
}

export interface TeapotUser {
  id?: number;
  userId: string;
  username: string;
  realName?: string;
  mobile?: string;
  email?: string;
  roles: string;
  status: number;
  /** 头像 OSS 直链（SPEC §23） */
  avatar?: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface LoginResponse {
  accessToken: string;
  refreshToken: string;
  user: TeapotUser;
  usingDefaultPassword: boolean;
}

export interface Agent {
  id?: number;
  agentKey: string;
  name: string;
  description?: string;
  /** 头像 OSS 直链（SPEC §23） */
  avatar?: string;
  sysPrompt: string;
  modelId: string;
  compactionTrigger?: number;
  compactionKeep?: number;
  /** 扩展功能配置 JSON（一期仅 sandbox 命名空间，SPEC §16.6） */
  feature?: string;
  /** 归属业务空间 id（SPEC §28.4） */
  workspaceId?: number;
  status: number;
  createdBy?: string;
  createdAt?: string;
  updatedAt?: string;
}

/** 业务空间顶栏下拉条目（后端 WorkspaceVO，SPEC §28.4）；id=null 表示个人空间尚未创建 */
export interface Workspace {
  id?: number | null;
  workspaceName: string;
  workspaceCode: string;
  workspaceType: 'personal' | 'team';
  /** owner / member / null */
  myRole?: string;
  description?: string;
}

/** 空间成员（后端 WorkspaceMemberVO，SPEC §28.4） */
export interface WorkspaceMember {
  userId: string;
  username?: string;
  realName?: string;
  memberRole: string;
}

/** feature.sandbox 结构（SPEC §16.6） */
export interface AgentSandboxNas {
  serverAddr: string;
  mountDir: string;
  remotePath?: string;
  enableTLS?: boolean;
}

export interface AgentSandboxConfig {
  enabled: boolean;
  /** 沙箱承载记录（SPEC §22.2）：引用沙箱连接记录名，链路由记录 linkType 决定 */
  sandboxRecord?: string;
  /** 沙箱链路（存量兼容，SPEC §21.4）：auto 跟随全局 / e2b / agentrun */
  link?: 'auto' | 'e2b' | 'agentrun';
  isolationScope?: 'SESSION' | 'USER' | 'AGENT' | 'GLOBAL';
  persistence?: 'NONE' | 'LOCAL_SNAPSHOT' | 'NAS';
  templateName?: string;
  workspaceRoot?: string;
  idleTimeoutSeconds?: number;
  nas?: AgentSandboxNas;
  /** 自带 E2B 凭证（SPEC §29.17）：任一非空即"自定义承载"，与 sandboxRecord 二选一、不混用 */
  e2bApiKey?: string;
  e2bApiBaseUrl?: string;
  e2bDomain?: string;
  /** 回显标记（服务端派生，不提交）：已存有自带 E2B 密钥 */
  hasE2bApiKey?: boolean;
}

/** feature.runtime 结构：Agent 高级配置（Basic Info + Tool & Advanced），字段缺省 = 回落默认 */
export interface AgentRuntimeConfig {
  /** 思考模式（仅 DashScope 生效） */
  thinkingMode?: boolean;
  /** 采样温度 0–2 */
  temperature?: number;
  /** 核采样 0–1 */
  topP?: number;
  /** 最大生成 tokens */
  maxTokens?: number;
  /** 计划模式 */
  enablePlanMode?: boolean;
  /** shell 工具开关；未配置时跟随沙箱启用 */
  enableShell?: boolean;
  /** OSS 文件上传/下载工具开关（upload_file / download_file） */
  enableOssFile?: boolean;
  /** MCP 配置查询工具开关（list_mcp_servers / get_mcp_server） */
  enableMcpConfig?: boolean;
  /** 生图/生视频工具开关（DashScope，SPEC-media-gen §4.3） */
  enableMediaGen?: boolean;
  /** 各生成能力指定的模型（SPEC-media-gen §4.8）：字段留空 = 跟随工具默认 */
  mediaModels?: AgentMediaModels;
  /** 权限模式（AgentScope permission system）：EXPLORE 只读探索 / BLOCK_DANGEROUS 阻止危险命令 / BYPASS 全部放行；未配置 = 不设权限上下文 */
  permissionMode?: 'EXPLORE' | 'BLOCK_DANGEROUS' | 'BYPASS';
  /** 工具白名单（空 = 不限制） */
  allowedTools?: string[];
  /** ReAct 最大迭代轮数 1–100；留空 = 默认 */
  maxIterations?: number;
  /** Pending tool 恢复：恢复运行时为孤儿 pending tool call 自动补合成错误结果续跑；未配置 = 关闭 */
  enablePendingToolRecovery?: boolean;
}

/**
 * feature.runtime.mediaModels 结构（SPEC-media-gen §4.8）：
 * 打开生图/生视频开关后可按能力位指定生成模型，空 = 该能力跟随工具默认模型（如文生图 wanx-v1）。
 */
export interface AgentMediaModels {
  /** 文生图（dashscope_text_to_image） */
  textToImage?: string;
  /** 图生图/改图（dashscope_image_to_image） */
  imageToImage?: string;
  /** 文生视频（dashscope_text_to_video） */
  textToVideo?: string;
  /** 图生视频（dashscope_image_to_video） */
  imageToVideo?: string;
  /** 首尾帧生视频（dashscope_first_and_last_frame_image_to_video） */
  frameToVideo?: string;
  /** 语音合成（dashscope_text_to_audio） */
  textToAudio?: string;
}

/**
 * feature.a2ui 结构：Agent 画 UI 能力（AgentScope a2ui 扩展，纯 middleware 装配）。
 * 字段缺省 = 回落 SDK 默认（内置 basic catalog、组件数 50、surface 跨轮持久化）。
 */
export interface AgentA2uiConfig {
  /** 是否启用（主 Agent 获得 a2ui_render / ask_user_question 表单档；组件目录与树由 SDK 渲染子 Agent 持有。未启用时仍有框架 ClarificationMiddleware 的纯文本 ask_user_question） */
  enabled?: boolean;
  /** 组件目录标识（信封 catalogId），留空 = agentscope.io:a2ui/basic */
  catalogId?: string;
  /** 组件目录 classpath 资源路径，留空 = a2ui/basic-catalog.json；自定义资源需放在服务端 */
  catalogResource?: string;
  /** 组件白名单：只把这些组件编进渲染子 Agent 目录指南，提交期也只接受这些；留空 = 整个目录 */
  catalogComponents?: string[];
  /** 单信封组件数上限 1–500，留空 = 50 */
  maxComponents?: number;
  /** surface 状态跨轮持久化；关闭则界面状态仅存活于单轮 */
  surfacePersistEnabled?: boolean;
  /** 用户界面偏好（自由文本，一行一条）：同时追加进主模型系统提示词与渲染子 Agent 提示词；留空 = 不追加 */
  appendPreference?: string;
  /** 渲染子模型显式关闭思考（DashScope enableThinking=false）；关闭 = 子模型跟随主模型实例 */
  renderNoThinking?: boolean;
  /** 渲染后直接返回（returnDirect）：开启时 a2ui_render 成功后跳过主模型收尾推理，直接将 Envelope 作为助手回复输出 */
  returnDirect?: boolean;
}

/**
 * feature.guard 结构：意图守卫（拦截方式 jev=JEV 决策模型 / llm=大模型判定）。
 * 启用且至少配一条意图规则才挂载中间件；jev 模式需服务端 TYPESAFE_API_KEY，缺密钥跳过挂载。
 */
export interface AgentGuardConfig {
  /** 是否启用意图守卫（主模型看到请求前先判定用户意图） */
  enabled?: boolean;
  /** 拦截方式：jev=JEV 决策模型（默认，需服务端 TYPESAFE_API_KEY）/ llm=大模型判定 */
  mode?: 'jev' | 'llm';
  /** llm 模式的判定模型，留空 = 跟随 Agent 主模型 */
  modelId?: string;
  /** 接受的意图（白名单语义，每条一句判断指令） */
  acceptIntents?: string[];
  /** 拒绝的意图（黑名单语义，每条一句判断指令） */
  rejectIntents?: string[];
  /** 放行阈值 0–1（仅 jev 模式）：P(允许) 低于该值即拒绝，留空 = 0.5 */
  allowThreshold?: number;
  /** 拒答文案，留空 = 各模式内置默认 */
  denyMessage?: string;
}

/**
 * feature.toolGroups 的一项（SPEC §31）：入组工具默认不进模型工具表，
 * 由模型调 reset_equipped_tools 按组名装备；未入组的工具始终可见。
 * 组名与 active/scope 都由服务端固定（META 作用域、初始不激活），界面只填名字/说明/成员。
 */
export interface AgentToolGroup {
  /** 组名：小写字母开头，可含小写字母/数字/下划线/短横线，2–64 位；basic 是框架保留名 */
  name: string;
  /** 给模型看的装备依据：这一组是干什么的、什么时候该装备 */
  description?: string;
  /** 组内工具名（1–60 个）；MCP 工具名由服务端自报，目录里没有也能填 */
  tools: string[];
}

/** /api/model/media-models 目录项（SPEC-media-gen §4.8：实测可用模型清单 + 默认值） */
export interface MediaModelCatalogEntry {
  /** runtime.mediaModels 的字段名 */
  field: keyof AgentMediaModels;
  /** 能力中文名（如「文生图」） */
  label: string;
  /** 对应工具名 */
  tool: string;
  /** 不指定时工具实际使用的默认模型 */
  defaultModel: string;
  /** 实测可用候选（仍可自由输入清单外的在售型号） */
  models: string[];
}

/** feature.storage 结构（SPEC §22.1：图片存储载体按 Agent 选择） */
export interface AgentStorageConfig {
  /** base64（默认）/ oss（引用 OSS 连接记录） */
  mode: 'base64' | 'oss';
  /** mode=oss 时引用的 OSS 连接记录名 */
  storageRecord?: string;
}

/** feature.multiagent 结构（SPEC §25：MultiAgent/Subagent 开关，缺省该命名空间 = 启用） */
export interface AgentMultiAgentConfig {
  /** false = 禁用 subagent 与动态 subagent 生成 */
  enabled?: boolean;
}

/** feature.memory 结构（SPEC §25：记忆模式配置，缺省该命名空间 = 启用） */
export interface AgentMemoryConfig {
  /** false = 关闭记忆落盘钩子与 memory_search 等记忆工具 */
  enabled?: boolean;
  /** 记忆落盘策略：always（每轮，默认）/ never / throttled（节流） */
  flushTrigger?: 'always' | 'never' | 'throttled';
  /** 仅 flushTrigger=throttled 生效：落盘节流间隔（分钟，1–1440） */
  flushThrottleMinutes?: number;
  /** 记忆操作（flush + consolidation）专用模型，留空跟随 Agent 主模型 */
  modelId?: string;
}

/** feature.sessionTitle 结构：异步会话标题生成（开关 + 专用模型） */
export interface AgentSessionTitleConfig {
  /** false = 关闭异步标题生成；缺省启用 */
  enabled?: boolean;
  /** 标题生成专用模型，留空跟随 Agent 主模型 */
  modelId?: string;
}

/** feature.compaction 结构（SPEC §25 / §29.20）：摘要模型 + 尾部保留方式 + 裁剪与落盘开关 */
export interface AgentCompactionConfig {
  /** 压缩摘要专用模型，留空跟随 Agent 主模型 */
  modelId?: string;
  /**
   * 触发口径：dynamic=按「窗口 − 预缓冲」动态（框架默认）/ tokens=固定 token 阈值（提前触发）
   * / messages=把条数当主输入（token 侧仍回落窗口，先到先算，关不掉）
   */
  triggerMode?: 'dynamic' | 'messages' | 'tokens';
  /** triggerMode=tokens 时的 token 阈值 */
  triggerTokens?: number;
  /** triggerMode=dynamic 时给摘要本身预留的缓冲 token（框架默认 20000） */
  reserved?: number;
  /** 尾部保留方式：dynamic=按上下文窗口预算（框架默认，此时 compactionKeep 不起作用）/ messages / tokens */
  keepMode?: 'dynamic' | 'messages' | 'tokens';
  /** keepMode=tokens 时的尾部 token 预算 */
  keepTokens?: number;
  /** 工具结果聚合裁剪（框架默认开启；界面只在关掉时下发 enabled:false） */
  prune?: { enabled?: boolean };
  /** 单条超大工具输出落盘（框架默认 80k 字符触发） */
  eviction?: { enabled?: boolean };
}

/** feature.mcp 结构：Agent 级 MCP Server 配置（引用系统记录 或 内联完整配置，不依赖系统配置） */
export interface AgentMCPConfig {
  /** 是否启用 MCP 工具 */
  enabled: boolean;
  /** MCP Server 列表：每条可引用系统记录（record）或内联完整配置（transport + ...） */
  mcpServers?: AgentMCPServer[];
}

/** 单条 MCP Server 配置（record 与 inline 二选一） */
export interface AgentMCPServer {
  /** 引用 t_mcp_config 记录名（与 inline 配置二选一） */
  record?: string;
  /** 传输协议：stdio / streamable_http / sse（inline 必填） */
  transport?: MCPTransport;
  /** stdio 启动命令（transport=stdio 时必填） */
  command?: string;
  /** stdio 命令参数 */
  args?: string[];
  /** 环境变量 */
  env?: Record<string, string>;
  /** HTTP/SSE 远程 URL（transport=streamable_http/sse 时必填） */
  url?: string;
  /** HTTP 请求头 */
  headers?: Record<string, string>;
  /** 描述（仅展示用） */
  description?: string;
}

/** feature.channel 结构（SPEC §24.5：Agent 渠道连接器配置，可与 sandbox 共存） */
export interface AgentChannelConfig {
  enabled: boolean;
  /** 引用的渠道连接记录名（§24.4），enabled=true 必填 */
  channelRecord?: string;
  /** 会话隔离粒度：缺省 PER_CHANNEL_PEER */
  dmScope?: 'MAIN' | 'PER_PEER' | 'PER_CHANNEL_PEER';
}

/** 渠道连接记录（SPEC §24.4，GET /api/channel-config/list） */
export interface ChannelRecord {
  name: string;
  channelType: string;
  appKey?: string;
  robotCode?: string;
  remark?: string;
  /** 列表行不回明文，只回掩码 */
  appSecretMasked?: string;
  /** GitHub webhook secret 掩码（仅 github 类型，§24 修订） */
  webhookSecretMasked?: string;
  configured?: boolean;
  updatedAt?: string;
}

/** GET /api/channel-config/list 出参（§24.4） */
export interface ChannelListData {
  records: ChannelRecord[];
}

/** 渠道记录轻量名单行（GET /api/channel-config/registry，developer/viewer 可读） */
export interface ChannelRecordName {
  name: string;
  channelType: string;
}

/** 连接器测试连接结果（POST /api/channel-config/test，§24.10） */
export interface ChannelTestResult {
  success: boolean;
  message: string;
}

/** Agent 全量会话历史列表条目（SPEC §24.9，admin 视图） */
export interface SessionHistoryItem {
  /** web / dingtalk（后续渠道枚举） */
  source: string;
  /** 平台用户 / 渠道 peer 标识 */
  userId: string;
  sessionId: string;
  title?: string;
  lastActiveAt?: string;
}

/** 会话回放消息条目（agentscope_sessions 状态回放，按序渲染） */
export interface SessionMessageItem {
  role: string;
  /** text / image / reasoning / tool_call / tool_call_output */
  type: string;
  text?: string;
  toolCallId?: string;
  toolName?: string;
  arguments?: string;
  output?: string;
  imageUrl?: string;
}

/** GET /api/config/sandbox-options 出参（SPEC §16.11 / 修订：e2b·agentrun 双链路） */
export interface SandboxOptions {
  configured: boolean;
  /** E2B 兼容链路凭证是否齐备 */
  e2bConfigured?: boolean;
  /** 首选链路：e2b / agentrun（sandbox.link 配置项） */
  link?: string;
  e2bEnabled?: boolean;
  agentrunEnabled?: boolean;
  region?: string;
  defaultTemplate?: string;
  defaultWorkspaceRoot?: string;
  defaultIdleTimeoutSeconds?: number;
  apiKeyMasked?: string;
  accountIdMasked?: string;
  mcpServerUrl?: string;
  e2bApiKeyMasked?: string;
  e2bApiBaseUrl?: string;
  e2bDomain?: string;
  e2bDefaultTemplate?: string;
}

/** GET /api/config/storage-options 出参（SPEC §20.5） */
export interface StorageOptions {
  /** 管理员配置的策略：base64 | oss */
  strategy: 'base64' | 'oss';
  /** 生效策略（凭证不齐/开关关闭时回落 base64） */
  effectiveStrategy: 'base64' | 'oss';
  ossEnabled: boolean;
  ossConfigured: boolean;
  /** 激活的 OSS 连接记录名（§20.12 多记录） */
  active?: string | null;
  region?: string;
  bucket?: string;
  endpoint?: string;
  customDomain?: string;
  keyPrefix?: string;
  accessKeyIdMasked?: string;
  accessKeySecretMasked?: string;
}

/** OSS 连接记录（SPEC §20.12 多记录，GET /api/config/storage-list） */
export interface StorageRecord {
  name: string;
  region?: string;
  bucket?: string;
  endpoint?: string;
  customDomain?: string;
  keyPrefix?: string;
  remark?: string;
  /** 列表行不回明文，只回布尔 */
  accessKeyConfigured?: boolean;
  updatedAt?: string;
}

/** GET /api/config/storage-list 出参（§20.12） */
export interface StorageListData {
  active?: string | null;
  records: StorageRecord[];
}

/** 记录轻量名单行（§22：Agent 配置下拉选择用，仅名称类信息） */
export interface StorageRecordName {
  name: string;
  region?: string;
  bucket?: string;
}

export interface SandboxRecordName {
  name: string;
  linkType: 'e2b' | 'agentrun';
}

/** 沙箱连接记录（SPEC §22.2，GET /api/config/sandbox-list） */
export interface SandboxRecord {
  name: string;
  linkType: 'e2b' | 'agentrun';
  e2bApiBaseUrl?: string;
  e2bDomain?: string;
  e2bDefaultTemplate?: string;
  region?: string;
  defaultTemplate?: string;
  mcpServerUrl?: string;
  remark?: string;
  /** 列表行不回明文，只回布尔 */
  e2bConfigured?: boolean;
  agentrunConfigured?: boolean;
  updatedAt?: string;
}

/** GET /api/config/sandbox-list 出参（§22.2） */
export interface SandboxListData {
  records: SandboxRecord[];
}

/**
 * feature 驱动中间件的字段 schema（SPEC §29.23）：后端由中间件配置类内省产出，
 * 界面按 type 渲染控件 —— 声明与解析同源，前端不再手写一遍字段。
 */
export interface MiddlewareFieldSchema {
  name: string;
  type: 'STRING' | 'INTEGER' | 'NUMBER' | 'BOOLEAN' | 'ENUM' | 'STRING_MAP';
  label: string;
  description?: string;
  required?: boolean;
  defaultValue?: string | number | boolean | null;
  options?: string[];
}

/** GET /api/agent/middleware-schema 出参（SPEC §29.23） */
export interface MiddlewareSchemaView {
  key: string;
  /** feature 里的命名空间名（middleware_<key>） */
  featureKey: string;
  description: string;
  /** true = 配置本体是数组，界面暂不编辑（保存时原样保留） */
  array: boolean;
  fields: MiddlewareFieldSchema[];
  /** 该 Agent 已存的配置；未配置为 null */
  config?: Record<string, unknown> | Record<string, unknown>[] | null;
  /** 已存配置解析失败的原因（存得下但跑不起来，要在界面上说出来） */
  configError?: string | null;
}

/**
 * GET /api/agent/tool-catalog 出参（SPEC §31）：可入组的工具候选。
 * 服务端按 @Tool 注解反射产出，是"这个版本可能注册出来的工具"，不代表某个 Agent 真装了它；
 * 填了没注册的名字框架会静默忽略，所以 MCP 工具名允许手填。
 */
export interface ToolCatalogEntry {
  name: string;
  description?: string;
  /** harness=框架自带 / platform=平台扩展（OSS、MCP 查询、A2UI）/ media=生图生视频语音 */
  source: 'harness' | 'platform' | 'media';
}

export interface AgentDetail {
  agent: Agent;
  skillNames: string[];
}

export interface SkillListItem {
  name: string;
  description?: string;
  source?: string;
  /** 绑定该 skill 的 Agent（SPEC §29.10）：为空才允许删除本体 */
  boundAgents?: string[];
  /**
   * 查询带了 agentKey 时由服务端给出（SPEC §33）：这个 Agent 绑没绑这条 skill。
   * null/undefined = 本次查询没带 agentKey，与 false（带了、但没绑）是两回事。
   */
  agentBound?: boolean;
  /** 这条绑定是否生效：false = 已绑定但停用（不装配）；未绑定时不下发 */
  agentEnabled?: boolean;
}

/** GET /api/skill/git/status 出参（SPEC §15.9） */
export interface SkillGitStatus {
  enabled: boolean;
  remoteMasked?: string;
  branch?: string;
  skillCount: number;
  lastSyncAt?: string;
}

/** GET /api/skill/oss/status 出参：OSS skill 来源状态 */
export interface SkillOssStatus {
  enabled: boolean;
  bucket?: string;
  prefix?: string;
  skillCount: number;
  lastRefreshAt?: string;
}

/** POST /api/skill/import 出参 */
export interface SkillImportResult {
  target: 'oss' | 'mysql';
  imported: string[];
}

export interface ChatSession {
  id?: number;
  userId: string;
  agentKey: string;
  sessionId: string;
  title?: string;
  createdAt?: string;
  updatedAt?: string;
}

/** Redis 记忆单条文件（SPEC §27 记忆管理，GET /api/agent/{agentKey}/memory-items） */
export interface MemoryFileItem {
  path: string;
  size: number;
  modifiedAt?: string;
  content?: string;
}

/** Redis 记忆按命名空间 uid 分组 */
export interface MemoryUserGroup {
  uid: string;
  files: MemoryFileItem[];
}

/* ---------------- MCP Server 配置（参考 QwenPaw MCP 配置模型） ---------------- */

/** MCP 传输协议 */
export type MCPTransport = 'stdio' | 'streamable_http' | 'sse';

/** MCP Server 配置记录（GET /api/mcp-config/list） */
export interface MCPRecord {
  name: string;
  transport: MCPTransport;
  command?: string;
  args?: string[];
  env?: Record<string, string>;
  url?: string;
  headers?: Record<string, string>;
  enabled: boolean;
  description?: string;
  remark?: string;
  updatedAt?: string;
}

/** GET /api/mcp-config/list 出参 */
export interface MCPListData {
  records: MCPRecord[];
}

/** MCP 记录轻量名单行（developer/viewer 可读，Agent 配置下拉用） */
export interface MCPRecordName {
  name: string;
  transport: MCPTransport;
  enabled: boolean;
  description?: string;
}
