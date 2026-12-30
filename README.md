# HorizonSkin

面向 Minecraft 1.7.10 / Forge 的客户端皮肤模组。HorizonSkin 自行完成 Mojang / LittleSkin 解析、本地 SkinCache、PNG 校验与缩放以及皮肤渲染，不依赖 HorizonChat 或其它模组提供皮肤数据。

## 功能

- 本地查询 Mojang 与 LittleSkin，支持配置来源顺序与 LittleSkin 回退；网络失败按 TTL 与退避规则处理。
- 自带可开关的 `SkinCache/` 缓存，保存皮肤纹理、查询结果与配置；只由客户端访问，不需要服务端安装或参与解析。
- 接管受管玩家的 SKIN 解析并抑制重复的原版下载；披风仍走原版流程。
- 与 SimpleSkinBackport 共存，复用纤细手臂、64×64 外层、头颅等兼容能力；可选的聊天头像也使用同一份本地皮肤数据。
- 将 64×32 旧皮肤归一化为 64×64，支持高清等比皮肤按 alpha 加权缩小后渲染。
- 独立向可选安装的 HorizonChat 3.0.0 提供 8×8 正脸头像投影；不安装聊天模组时，皮肤解析与游戏内渲染照常工作。
- 断线回调只登记释放请求，由客户端 tick 在主线程清理动态纹理，避免在网络线程操作 OpenGL。

## 安装

- 将 `horizonskin-1.7.10-0.2.0.jar` 放入客户端 `.minecraft/mods/`。只安装本模组即可使用皮肤解析与渲染，无需同时安装 HorizonChat。
- 可选：安装 HorizonChat 3.0.0 后，聊天与 Tab 头像会检测到本模组的头像接口并自动启用。若 HorizonChat 已更新但本模组未安装、版本过旧或未就绪，聊天头像保持关闭。
- 推荐安装 SimpleSkinBackport `1.1.1-GTNH`；未安装时不提供独立的纤细模型渲染后端。
- 检测到其它会接管玩家皮肤的模组时默认让出接管；若已启用 EtFuturum 的皮肤功能，不要同时启用其他接管皮肤的模组。

## 配置

`config/horizonskin.cfg` 控制本模组的客户端渲染与兼容行为：

- `client.enabled`：是否启用客户端皮肤应用，默认 `true`；总开关关闭时不启动皮肤服务。
- `client.backend`：`auto` 或 `ssb`。
- `client.debug`：输出皮肤应用调试日志。
- `compat.forceTakeover`：是否在检测到冲突皮肤模组时强制接管，默认 `false`。
- `compat.warnOnOtherSkinMods`：检测到可能重复处理皮肤或模型的模组时告警。

`SkinCache/config.json` 归 HorizonSkin 所有：`enabled` 控制本地缓存与皮肤服务开关（默认 `true`），同文件还保存来源列表、查询顺序、TTL、线程并发与超时。该文件不再包含聊天头像开关；旧文件中的 `chatAvatars` 字段会被忽略，聊天头像设置由 HorizonChat 自身管理。

## 构建

需要 JDK 8：

```bash
export JAVA_HOME="<JDK 8 安装目录>"
./gradlew test --offline
./gradlew build --offline
```

产物位于 `build/libs/horizonskin-1.7.10-0.2.0.jar`。

## 已知限制

- 独立模型后端（无 SimpleSkinBackport）尚未实现。
- 披风、资源重载与光影组合尚未完整验证；资源包与光影请在测试前按客户端环境要求处理。
- 许可证待定。
