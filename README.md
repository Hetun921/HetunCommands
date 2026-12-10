# HetunCommands

一个 Fabric 指令模组：**`/back`** 与 **`/home`**。

## 功能

### /back

`/back` 会把玩家送回**上一次的位置**，规则只有一条——以最后一次发生的事件为准：

- 被**指令传送**（`/tp`、`/teleport`、`/execute ... run tp`）之前所在的位置；
- 或者**执行 `/back` 之前**所在的位置（所以可以连着用 `/back` 一路退回去）；
- 或者**上一次死亡**的位置（只保留最近一次死亡，不保留更早的）。

以下情况**不会**被记录：地狱/末地传送门、末影珍珠、紫颂果、重生点等。

指令没有参数、不需要权限等级（所有玩家可用）。没有可返回的位置时会提示错误而不是乱传送。

### /home

玩家自定义传送点，`/home` 本身不做事（只打印用法）：

| 用法 | 说明 |
| --- | --- |
| `/home set <名称> [描述]` | 在当前位置创建传送点；同名则覆盖，描述可省略 |
| `/home del <名称>` | 删除传送点 |
| `/home tp <名称>` | 传送到传送点，**同样会被 `/back` 记录**（可随时 `/back` 回来） |
| `/home list` | 在聊天框列出全部传送点，含名称与描述 |

名称与描述都支持中文：名称不加引号即可写 `家`、`仓库` 这类中文（含空格时才需要用引号包住），描述则直接写整句，空格和中文都会原样保留，例如 `/home set 家 主城北门外的铁匠铺`。`/home del`、`/home tp` 的名称取整段剩余文本，所以 `我的 家` 这种带空格的名称不加引号也能直接写。

在 `/home del`、`/home tp` 的名称位置按 Tab，会逐个列出当前玩家已有的传送点名称（按名称前缀过滤）。`/home set` 刻意不提供补全——新建传送点时不该弹出已有名称挡着输入。

数据保存在玩家身上（Fabric Data Attachment），会随存档持久化，死亡重生后仍然保留。传送点为玩家私有，不跨玩家共享。

提示文字全部为代码内的字面量，不做本地化，工程内没有任何语言文件——这样纯服务端运行时，未装模组的原版客户端也能正常显示中文，而不是翻译键名。

**纯服务端可用**：命令树里只使用原版参数类型（`greedyString`），不注册自定义参数类型、不下发资源包、不依赖任何客户端内容，因此未装模组的原版客户端可以直接进服并使用全部指令。

## 实现

| 文件 | 作用 |
| --- | --- |
| `command/BackCommand.java` | 注册并执行 `/back` |
| `command/HomeCommand.java` | 注册并执行 `/home` 的四个子指令，并提供名称补全 |
| `home/HomeInput.java` | 解析 `greedyString` 收到的文本，切分名称与描述（支持中文与引号） |
| `util/Teleports.java` | 统一的“带记录传送”：先记返回点，再传送（`/back` 与 `/home tp` 共用） |
| `back/BackPoint.java` | 位置数据（维度 + 精确坐标 + 朝向）及 Codec |
| `back/BackPoints.java` | 每个玩家一个返回点，持久化 + 死亡复制 |
| `home/Home.java` | 传送点数据（位置 + 描述）及 Codec |
| `home/Homes.java` | 每个玩家的传送点表（名称 → 传送点），持久化 + 死亡复制 |
| `mixin/TeleportCommandMixin.java` | 在 `TeleportCommand.performTeleport` 头部记录传送前的位置（只有指令走这条路） |
| `mixin/ServerPlayerMixin.java` | 在 `ServerPlayer.die` 头部记录死亡位置 |

版本：Minecraft 26.3 / Fabric Loader 0.20.1 / Java 25。

## 构建

```bash
./gradlew build
```

产物位于 `build/libs/hetuncommands-<版本>-26.3.jar`，放入 `mods/` 即可（需要 Fabric API）。

## License

CC0-1.0

## 作者声明
本模组由Deepseek制作，只是为了自己使用
