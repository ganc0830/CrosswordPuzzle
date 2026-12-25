# 纵横词格 Android 客户端

[手机下载页](https://github.com/ganc0830/CrosswordPuzzle/releases/tag/android-v1.1.0) · [操作与截图](../README.md)

Java 原生界面，最低 Android 7.0，目标 Android 15。安装包仅嵌入与 Windows 共用的 `src/puzzles.txt`。不声明权限，不依赖网络、外部存储或第三方运行库。应用私有存储按关保存进度，通关标记和错词本也只保存在本机。

## 构建

安装 Python 3.9 以上、JDK 17 或 21、Android SDK Platform 35 和 Build Tools 35.0.0。分别设置 JAVA_HOME 和 ANDROID_HOME 指向 JDK 及 SDK 根目录。以下命令均从仓库根目录执行。

```sh
python android/build.py --out android/build
```

默认生成 unsigned.apk。如需可安装的包，使用自己的签名密钥，通过环境变量 CROSSWORD_KEY_PASSWORD 提供相同的密钥库和别名密码，再运行以下命令。密钥库应位于仓库外。

```sh
python android/build.py --out android/build --keystore /path/to/signing.p12 --alias crossword
```

脚本通过 aapt2、javac 和 D8 打包，校验对齐和签名，输出 CrosswordPuzzle.apk。自行签名的包不能覆盖另一证书签名的正式版。

## 离线引擎测试

```sh
javac --release 8 -encoding UTF-8 -d android/build/tests android/src/com/gc/crossword/Engine.java android/test/EngineTest.java
java -Xmx64m -cp android/build/tests com.gc.crossword.EngineTest src/puzzles.txt
```

覆盖 5,000 关、交叉字母、输入与纠错、提示、通关、重练、损坏存档恢复及按完整拼写检索。界面另以 Robolectric 4.14.1 的原生绘图模式在 API 28、35 上测试。未覆盖实体手机。
