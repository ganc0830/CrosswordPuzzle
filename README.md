# 纵横词格 · Crossword Puzzle

读英文线索，填英文单词。先解出最有把握的一条，再用交点推断另一条。Windows x64 离线游戏，5 档难度、30 个主题、240 个不同单词。

[下载 Windows 版](https://github.com/ganc0830/CrosswordPuzzle/releases/download/v1.0.1/CrosswordPuzzle-1.0.1-Windows-x64.zip) · [版本与校验文件](https://github.com/ganc0830/CrosswordPuzzle/releases/tag/v1.0.1)

1.0.1 的全部线索、通关回顾和错词默写都使用英文。菜单和操作说明保留中文。已有进度可以继续使用。

## 从早餐时间开始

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

**6　直接挑战长词。** 顶部切换难度，无需解锁。托福档的海洋研究关里，试着用已填字母推断“Organisms that drift in water”对应的单词。

![托福海洋研究关，长词和交叉字母构成更密集的纵横字格](images/05-ocean.png)

以上图片由本版 WPF 界面使用独立演示数据渲染。

## 选哪一档

| 难度 | 六个主题 |
|---|---|
| 初学者 | 早餐时间、动物朋友、我的教室、抬头看天、城市漫步、动起来 |
| 大学四级 | 校园一日、踏上旅途、职场起步、健康习惯、观点交流、理性消费 |
| 大学六级 | 思辨方法、经济观察、数字时代、社会议题、科研流程、情绪与成长 |
| 雅思 | 自然生态、城市规划、教育发展、气候挑战、描述图表、文化传承 |
| 托福 | 地质考察、生物演化、天文讲堂、考古现场、认知科学、海洋研究 |

分档依据词义、主题和拼写难度自行编排。雅思、托福分别侧重社会议题和学科词汇。与官方考试词表、真题或成绩换算无关。每条线索接受一个预设拼写，可以结合长度、交点和标明的英美拼写作答。

## 运行与操作

完整解压 Windows 压缩包，保留同目录文件，双击 `CrosswordPuzzle.exe`。需要 [.NET 8 Desktop Runtime x64](https://dotnet.microsoft.com/download/dotnet/8.0)。签名信任状态取决于目标电脑。

- 按 A–Z 输入，方向键沿单词移动。Tab 与 Shift+Tab 切换线索，空格切换交点方向。
- Backspace 退格，Delete 清除当前格，Enter 检查或在通关后继续。按 Esc 可关闭错词本或取消重练。
- 本机自动保存到 `%LOCALAPPDATA%\CrosswordPuzzle\progress.json`。游戏不需要账号或网络。

## 从源码构建

Windows x64 安装 .NET 8 SDK 或兼容的更新版本，使用 PowerShell 在仓库根目录运行以下命令。无需私有证书或第三方 NuGet 包。

```powershell
dotnet publish ./src/CrosswordPuzzle.csproj -c Release -r win-x64 --self-contained false -o ./publish
& ./publish/CrosswordPuzzle.exe --self-test ./checks.txt | Out-Null
Get-Content ./checks.txt
& ./publish/CrosswordPuzzle.exe
```

题目在 `src/puzzles.txt`。每个主题下依次是起点列、起点行、方向（0 横、1 竖）、答案与线索，坐标从零开始。自检覆盖连通性、相邻字格、交点一致性、键入、提示、重练、错词本和存档恢复。
