# Create Utilities · Forge 1.12.2 移植版 0.1.0（固定版本，后续构建不递增）

Mod ID：`cogwork_bridge_utilities`。虚空设备的频率与归属标记复用创造马达的立体边框。旧测试版 `createutilities` 的注册名和频道数据文件不同，不支持直接载入旧存档；请使用新存档，勿同时安装两版。

## 安装

本版是 Cogwork Bridge 附属，不是完整前置整合包。客户端和专用服均使用 Java 8、Forge 14.23.5.2864，并在 `mods/` 中放入以下文件，各一份：

- `cogwork-bridge-utilities-1.12.2-0.1.0.jar`（本次产物）
- 本次指定工程编译出的 `cogworkbridge-forge-0.1.0-alpha.jar`（测试用 2026-12-28 构建）
- `farmers-future-delight-1.7.1.jar`（FFD，运行验证版本；按桥接器声明最低 1.6.0）
- `create-1.21.1-6.0.10.jar`（原始资源包，由 Cogwork Bridge 读取，保持原样；不是 1.20.1 的 Create）

可选：客户端装 `ponder_legacy-0.3.7-beta-forge.1.jar` 及 MixinBooter 10.7 启用思索。独立服务端不用装。不要将源码 ZIP、探针或 1.20.1 版 Create Utilities 放进 mods。先用独立实例或存档副本验证；本移植不转换 1.20.1 世界。

## 玩法与实现

- 六轴齿轮箱、L 形齿轮箱接入 Cogwork 的动力图。扳手右击 L 形箱轮换第二个输出面。虚空马达按世界、所有者和有序双频率连接，传动比 1:1，仅连接已加载设备。
- 手持物品右击两处频率槽可设频，不消耗物品；空手清除。右击头像槽认领或取消。遵循原版附属：马达、箱子和罐放置时绑定玩家，蓄电池放置时默认公共。认领限制的是改频，不是箱锁。剪贴板右键复制、左键粘贴。扳手右击罐切换窗口，潜行加扳手回收机器。
- 虚空箱子每频道 27 格；流体罐容量跟随前置单罐配置；蓄电池 32,000 FE，单次收发上限 4,096 FE。三类存储按频道跨维度共享，使用主世界 `data/cogwork_bridge_utilities_channels.dat`；搬迁或备份请连同世界数据保留。使用 Forge Capability 供自动化和前置移动结构访问。
- FFD 下界合金锭 + 末影珍珠加热搅拌为虚空钢锭；辊压成板，对黑曜石应用钢锭获得机壳；用砂纸磨制 FFD 紫水晶碎片。虚空罐配方使用 FFD 木桶。切石机处理两种瓦和钢梯、脚手架、栏杆。未设置钻石、石英或普通箱子替代上述 FFD 物料。
- 13 种方块、4 种独立物品；12 个工作台配方、4 个机械加工配方、5 个 FFD 切石配方。原资源转成 1.12.2 模型和语言格式，保留五种语言。思索基于六份原结构重新编排，动态轴、表针、箱盖、液面及虚空效果由 1.12.2 渲染器实现，非新版渲染引擎逐帧复刻。

## 自动构建

推送到 `main`、向 `main` 提交 PR 或在 [Actions](https://github.com/NNYYOONNIIOO/Cogwork-Bridge-Utilities/actions/workflows/build.yml) 手动运行时，工作流先编译固定提交的 Cogwork Bridge，再构建并检查重混淆 JAR。成功后可在运行页面的 Artifacts 下载模组和 SHA256SUMS.txt（保留 30 天）。构建编号只用于区分下载包，模组版本固定为 `0.1.0`。CI 不启动游戏。

## 本地构建

在仓库根目录运行以下命令，使用 JDK 8、Gradle Wrapper 5.6.4、ForgeGradle 3.0.197 和 stable_39。FFD 编译依赖与前置一致（CurseMaven 9594118）。

```powershell
git clone --branch Forge https://github.com/NNYYOONNIIOO/Cogwork-Bridge.git ../Cogwork-Bridge-Forge
git -C ../Cogwork-Bridge-Forge checkout 65d3730038eeff1f6e83cc0444d13b04634f54fe
.\gradlew.bat -p ../Cogwork-Bridge-Forge classes
.\gradlew.bat clean build
```

如前置位于其他目录，可用 `-PbridgeDir=前置工程路径` 指定已编译的工程。产物位于 `build/libs/`，不包含前置及其他模组。开发环境和客户端联调需另配运行期依赖。
