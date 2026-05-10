# FitTrack

> AI 驱动的力量训练追踪 Android 应用 — 记录每一次训练，让 AI 成为你的私人教练。

## 功能

### 训练模板
- 创建/编辑/删除自定义训练模板，支持为每个动作设置目标组数、次数、重量
- 新建计划先进入「待保存」列表，带"待保存"标签提示，可逐条移除
- TopAppBar「保存(N)」按钮一键批量提交所有待保存模板，随手关页面也不丢失
- 模板卡片带专属 emoji + 配色，一键开始训练

### 动作库
- 内置 **78 个精选动作**，覆盖胸、背、腿、肩、二头、三头、核心、有氧、热身九大肌群
- 每个动作预设组数、次数、休息时长，可直接使用或自定义覆盖
- 有氧类动作（跑步机、椭圆机、动感单车等）自动切换为计时模式，实时显示 MM:SS

### 休息计时
- 组间休息倒计时，长按 ±15 秒微调，最小 15 秒
- 有氧训练到达目标时间后**自动停止**，配合 880Hz AudioTrack 提示音 + 震动
- 训练页实时显示当前动作、完成组数、下一动作预览

### AI 教练分析
- **多厂商支持** — Gemini / ChatGPT (OpenAI) / DeepSeek / 通义千问 / 智谱 GLM / Kimi / Ollama
- **训练后自动分析** — 每次训练完成后后台自动生成 AI 评价，推送到通知栏
- **专业教练 Prompt** — 覆盖组间疲劳模式、自评分析、估计 1RM、历史容量对比，按肌肥大/增力/减脂目标调整建议方向
- **Markdown 渲染** — AI 返回的粗体、斜体、删除线、代码、标题、列表、分割线、引用、代码块全部可视化渲染
- **分析页待处理状态** — AI 分析中的训练卡片显示脉冲动画 + 预估剩余时间（基于历史平均响应时长加权计算）

### 训练记录
- **日历视图** — 按月浏览训练历史，点击日期查看当天详情
- **月度统计** — 本月训练次数、总组数、总容量一键查看
- **展开式详情卡片** — 每组动作的组数、次数、容量完整展开
- **长按删除** — 误操作可删除单条训练记录

### 个性化
- **个人目标** — 肌肥大 / 增力 / 减脂，AI 建议会据此调整侧重点
- **数据导出/导入** — JSON 格式备份恢复完整训练数据（含设置，不含 API Key）
- **设置页一键保存** — TopAppBar 右侧保存按钮，测试连接自动保存 AI 配置

### UI/UX
- **Material Design 3** — slate+blue 配色，统一圆角体系
- **底部四标签导航** — 训练 / 分析 / 历史 / 设置
- **78 个精选动作** — 覆盖胸背腿肩臂腹 + 有氧 + 热身
- **暗色模式** — 支持系统自动切换

## 技术栈

| 层 | 技术 |
|---|------|
| 语言 | Kotlin |
| UI | Jetpack Compose + Material 3 |
| 架构 | MVVM + Repository |
| 数据库 | Room (SQLite) |
| 本地存储 | DataStore Preferences |
| HTTP | OkHttp (AI API 调用) |
| 协程 | Kotlin Coroutines + Flow |
| 最小 SDK | Android 8.0 (API 26) |
| 目标 SDK | Android 14 (API 34) |

## 快速开始

### 环境要求
- Android Studio Hedgehog (2023.1) 或更新
- JDK 17
- Android SDK 34+
- 一部 Android 手机或模拟器

### 构建 & 安装

```bash
# 克隆仓库
git clone https://github.com/your-username/fittrack.git
cd fittrack/android

# 构建 Debug APK
./gradlew assembleDebug

# 安装到设备
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## AI 配置

### 1. 获取 API Key

| 厂商 | 注册地址 | 模型示例 |
|------|---------|---------|
| Gemini | [aistudio.google.com](https://aistudio.google.com) | `gemini-2.5-pro` |
| OpenAI | [platform.openai.com](https://platform.openai.com) | `gpt-5.2` |
| DeepSeek | [platform.deepseek.com](https://platform.deepseek.com) | `deepseek-v4-pro` |
| 通义千问 (阿里) | [dashscope.aliyun.com](https://dashscope.aliyun.com) | `qwen3.6-max-preview` |
| 智谱 GLM | [open.bigmodel.cn](https://open.bigmodel.cn) | `GLM-5.1` |
| Kimi | [platform.kimi.com](https://platform.kimi.com) | `kimi-k2.6` |

### 2. 配置步骤

1. 打开 App → 设置
2. 选择厂商
3. 填入 API Key
4. 填写 Model 名称（或使用默认）
5. 点击「测试连接」确认可用
6. 完成一次训练 → 自动生成 AI 分析

> **注意**：API Key 只存储在设备本地 DataStore 中，不会上传到任何服务器。数据导出不含 API Key。

## 项目结构

```
app/src/main/java/com/fittrack/
├── FitTrackApplication.kt      # Application 入口
├── MainActivity.kt              # 唯一 Activity
├── NotificationHelper.kt        # 通知频道管理
│
├── data/
│   ├── ai/
│   │   ├── AiAdvisor.kt         # 教练 Prompt 构建
│   │   └── AiProvider.kt        # Gemini/OpenAI 兼容 Provider + 响应计时
│   ├── local/
│   │   └── FitTrackDatabase.kt  # Room 数据库 + DAO + Entity
│   ├── remote/
│   │   └── SettingsManager.kt   # DataStore 偏好存储
│   └── repository/
│       └── TrainingRepository.kt # 训练数据仓库（CRUD + 导入导出）
│
├── domain/model/
│   └── Models.kt                # 数据类（Exercise, SetRecord, TrainingSession, PlanTemplate）
│
└── ui/
    ├── theme/Theme.kt           # M3 主题配色 + 统一圆角
    ├── navigation/Navigation.kt # 底部导航 + 路由
    ├── components/
    │   ├── MarkdownText.kt      # 纯 Kotlin Markdown 渲染器
    │   └── IconMapper.kt        # 模板卡片图标/颜色映射
    └── screens/
        ├── train/               # 训练计划 + 模板管理
        ├── training/            # 训练执行 + 计时器
        ├── ai/                  # AI 分析页
        ├── history/             # 历史记录 + 日历
        └── settings/            # 设置页
```

## 架构决策

| 决策 | 原因 |
|------|------|
| Room + DataStore（非网络同步） | 纯本地应用，无需服务端 |
| `fallbackToDestructiveMigration` | 开发期频繁改字段，避免手写 Migration |
| AI 评价独立标签页 | 不在历史页混合展示，职责分离 |
| AI Provider 多态工厂 | 一个接口支持 Gemini 和 OpenAI 兼容的 7 个厂商 |
| Markdown 自研渲染 | 无外部依赖，轻量可控 |
| `AiTiming` 全局计时器 | 跨 Provider 实例累积统计，用于分析页 ETA |
| Prompt 分区 `▼ ─── 📊 ───` | 分隔线 + 标签防止 AI 混淆本次/历史数据 |
| 数据库排序 `ORDER BY date, id DESC` | 同天多次训练保证最新记录先返回 |
| WAL 模式导出兼容 | 数据库文件连同 `-wal`/`-shm` 一起读写 |

## License

MIT
