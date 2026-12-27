# HorizonSkin

面向 Minecraft 1.7.10 / Forge 的客户端皮肤渲染模组，复用 HorizonChat（原 AEMobileChat）的本地 SkinCache，并与 SimpleSkinBackport 共存。

## 功能

- 通过反射调用 HorizonChat `SkinApi.provider()` 获取皮肤解析结果。优先识别更名后的 `dev.dsmnh.horizon.chat.skin.api`，并回退兼容旧 AEMobileChat 的 `com.huaxidesu.gtnchat.skin.api`；聊天模组未安装或 SkinCache 未启用时退回原版 `SkinManager` 流程。
- 客户端模组加载顺序可能早于本地 SkinCache 提供者就绪；首次查询遇到 `disabled` 或提供者尚未安装时不会永久停用，后续查询会重新探测。
- 接管受管玩家的 SKIN 解析并抑制重复的原版 SKIN 下载；披风仍走原版流程。
- 与 SimpleSkinBackport 共存，复用其纤细手臂、64×64 外层、头颅与暮色森林巨人补丁，并通过反射设置纤细模型状态。
- 将 `64×32` 旧皮肤归一化为 `64×64`；支持 LittleSkin 等比高清皮肤（如 `1024×512`），按 alpha 加权缩小到逻辑 `64×64` 后渲染。
- 断线回调只登记释放请求，由客户端 tick 在主线程清理动态纹理与显示列表，避免在网络线程操作 OpenGL 资源。

## 安装

- 将 `horizonskin-1.7.10-0.1.2-dev.jar` 放入客户端 `.minecraft/mods/`。
- 需要同时安装 HorizonChat 2.x 提供 SkinCache 与皮肤解析；旧 AEMobileChat 仍可使用本版本的回退兼容路径。
- 推荐同时安装 SimpleSkinBackport（已验证 `1.1.1-GTNH`）；未安装时本版不提供独立纤细模型渲染后端。
- 检测到其它会接管玩家皮肤的模组时默认让出接管；可在 `config/horizonskin.cfg` 中查看或调整 `compat.forceTakeover`。

## 配置

`config/horizonskin.cfg`：

- `client.enabled`：是否启用客户端皮肤应用，默认 `true`。
- `client.backend`：`auto` / `ssb` / `standalone`；当前实现 `auto` 与 `ssb` 路径。
- `client.debug`：输出皮肤应用调试日志。
- `compat.forceTakeover`：是否在检测到冲突皮肤模组时强制接管，默认 `false`。
- `compat.warnOnOtherSkinMods`：检测到可能重复处理皮肤/模型的模组时告警。

皮肤查询顺序、缓存、TTL 与 LittleSkin 配置由 HorizonChat 管理，位于客户端 `SkinCache/config.json`。

## 构建

需要 JDK 8：

```bash
export JAVA_HOME="<JDK 8 安装目录>"
./gradlew test --offline
./gradlew build --offline
```

产物位于 `build/libs/horizonskin-1.7.10-0.1.2-dev.jar`。

## 已知限制

- 开发测试版：死亡/重生后的纤细状态、披风、资源重载与光影组合尚未完整验证。
- 独立模型后端（无 SimpleSkinBackport）尚未实现。
- 若客户端使用 EtFuturum 皮肤功能，不要同时启用其他会接管皮肤的模组。
- 许可证待定。
