# 纵横词格 · Crossword Puzzle

读英文线索，填英文单词。先解出最有把握的一条，再用交点推断另一条。Android 和 Windows x64 均可离线游玩，5 档难度、5,000 个不同关卡、40,000 个答题位置、33,956 个不同的字母答案。

[下载 Android APK](https://github.com/ganc0830/CrosswordPuzzle/releases/download/android-v1.1.0/CrosswordPuzzle-1.1.0-Android.apk) · [手机安装说明](https://github.com/ganc0830/CrosswordPuzzle/releases/tag/android-v1.1.0) · [下载 Windows 版](https://github.com/ganc0830/CrosswordPuzzle/releases/download/v1.1.0/CrosswordPuzzle-1.1.0-Windows-x64.zip) · [版本与校验文件](https://github.com/ganc0830/CrosswordPuzzle/releases/tag/v1.1.0)

1.1.0 的全部线索、通关回顾和错词默写都使用英文。菜单和操作说明保留中文。已有进度可以继续使用。

## Android 玩法图解

Android 7.0 及以上可直接安装 APK，无需账号或联网。手机和电脑各自保存进度。点“关卡”可按难度、关号或完整英文单词选题。点“···”可练习字母或重练本关。

| **选格填字** | **借助交点** | **检查错误** |
|:---:|:---:|:---:|
| ![初学者第一关早餐时间，纵向四个空格对应英文线索 A white drink from a cow](images/android-start.png) | ![纵向 MILK 与横向 CAKE 共用深蓝色的 K，横向线索是 A birthday treat with candles](images/android-cross.png) | ![交点误填 X 后，检查标出红格，提示已收录错词](images/android-error.png) |
| 读英文线索，用内置键盘输入 MILK | 点交点换向，利用末尾 K 猜出 CAKE | 交点拼错时，两个相关单词都会进入错词本 |

| **遮住答案默写** | **通关回顾** | **挑战长词** |
|:---:|:---:|:---:|
| ![错词本隐藏字格，显示英文线索、四个字母空位和提交按钮](images/android-recall.png) | ![早餐时间通关，下方列出八个单词，选中 RICE 可回顾英文释义](images/android-done.png) | ![第 5000 关放大后正在填写 37 个字母的短语，光标已到第 32 格](images/android-zoom.png) |
| 根据释义独立拼写，答对后移出错词本 | 填对八个词后，点任一答案即可复习线索 | 在第 5,000 关放大字格，光标随输入向右移动 |

点图片可查看大图。以上画面用安卓应用和演示进度在 Robolectric 原生绘图模式下渲染。双指缩放或点“放大”后拖动字格，长线索可上下滚动。横屏时字格与键盘并排。

## Windows 玩法图解

**1　选一条会做的线索。** 点击右侧线索或方格，深蓝格是输入位置，浅蓝格是当前单词。在键盘上输入英文字母。每关有八条线索，右侧的数字表示词长。

![初学者早餐时间开局，第一条纵向线索为 A white drink from a cow](images/01-start.png)

**2　利用交点。** 纵向填出的 MILK 给横向甜点留下了 K。重复点击交点或按空格换向，横竖共用同一格。

![纵向单词 MILK 的末尾 K 也是横向甜点的第三个字母](images/02-cross.png)

**3　找到影响两个词的错误。** 按回车检查，把标红的 X 改回 K。还想不出答案时，“提示一格”会补入一个字母。

![交点被写成 X，检查后标红，两个相关单词进入错词本](images/03-check.png)

**4　回顾整张字格。** 八个词全部拼对即通关。点击线索可回看答案和英文释义，重练会保留通关记录及最少提示次数。

![八条线索全部打勾，选中 APPLE 复习英文单词和英文线索](images/04-finish.png)

**5　遮住答案再默写。** 错词本收录检查时出错的相关单词和使用过提示的单词。输入完整单词按回车，拼对才会移出。查看答案不会直接算作拼对。

![错词本独立默写界面，遮住棋盘，仅显示释义与字母空位](images/06-recall.png)

**6　直接挑战长词。** 顶部切换难度，无需解锁。在托福档第 4657 关“海洋研究”里，试着用已填字母推断“Organisms that drift in water”对应的单词。

![托福海洋研究关，长词和交叉字母构成更密集的纵横字格](images/05-ocean.png)

以上图片由本版 WPF 界面使用独立演示数据渲染。

## 由易到难

| 难度 | 全局关号 | 平均每题字母数 |
|---|---|---|
| 初学者 | 1–1000 | 5.75 |
| 大学四级 | 1001–2000 | 6.63 |
| 大学六级 | 2001–3000 | 7.64 |
| 雅思 | 3001–4000 | 8.73 |
| 托福 | 4001–5000 | 11.06 |

每档 1,000 关，按估算难度递增。主要考虑常见程度、词长、短语分段、提示长度、交点和字格跨度。原 30 关保留原难度档并按原题迁移。分数是相对排序指标，与官方考纲和考试分数无关。词汇包含动词变化、短语、缩略语、专名和不同拼写，同一个词可能在多个关卡复现。

输入数字可直接跳关，输入英文可定位该答案第一次出现的关卡。试试第 4657 关或输入 plankton。Page Up 与 Page Down 翻关。“下个未通关”会跳过已完成的题目。独立字母练习涵盖 A–Z，进度限当前进程。

只填 A–Z，省略空格和标点。多段答案的括号数字表示各段长度。Unscramble 表示把给出的字母重新排列。每题接受一个指定拼写，近义答案可结合长度、交点或提示排除。题目经过程序校验，部分词条含少见拼法或多义释义，未做逐条人工审订。遇到大字格时可以滚动或点击“看全图”。

## Windows 运行与操作

完整解压 Windows 压缩包，保留同目录文件，双击 `CrosswordPuzzle.exe`。需要 [.NET 8 Desktop Runtime x64](https://dotnet.microsoft.com/download/dotnet/8.0)。签名信任状态取决于目标电脑。

- 按 A–Z 输入，方向键沿单词移动。Tab 与 Shift+Tab 切换线索，空格切换交点方向。
- Backspace 退格，Delete 清除当前格，Enter 检查或在通关后继续。按 Esc 可关闭错词本或取消重练。
- 本机自动保存到 `%LOCALAPPDATA%\CrosswordPuzzle\progress-5000.json`。首次启动会读取同目录的旧版 progress.json，并单独保存新版进度。请先关闭旧版。游戏不需要账号或网络。

## 从源码构建

Android 构建步骤和全题库测试见 [安卓开发说明](android/README.md)。两个客户端共用同一份题库。

Windows x64 安装 .NET 8 SDK 或兼容的更新版本，使用 PowerShell 在仓库根目录运行以下命令。无需私有证书或第三方 NuGet 包。

```powershell
dotnet publish ./src/CrosswordPuzzle.csproj -c Release -r win-x64 --self-contained false -o ./publish
& ./publish/CrosswordPuzzle.exe --self-test ./checks.txt | Out-Null
Get-Content ./checks.txt
& ./publish/CrosswordPuzzle.exe
```

题目在 `src/puzzles.txt`。关卡头依次记录难度分的百分之一单位、原版序号（新增关卡为 -1）和关名。每条记录依次是起点列、起点行、方向（0 横、1 竖）、答案与线索，坐标从零开始。自检覆盖连通性、相邻字格、交点一致性、键入、提示、重练、错词本和存档恢复。
