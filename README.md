# SplitMergeApp

大压缩文件分析、拆分、合并及 MD5 校验工具。

## 功能特性

- **文件分析** - 分析 ZIP 压缩包内容、统计文件数量和大小
- **文件拆分** - 将大文件拆分为指定大小的分块
- **文件合并** - 将分块文件合并为原始文件
- **MD5 校验** - 计算和验证文件 MD5 值
- **批量查看** - 列出目录下所有文件的 MD5

## 环境要求

- JDK 8 或更高版本

## 编译打包

### 命令行编译

```bash
# 编译
javac -encoding UTF-8 src/SplitMergeApp.java -d out

# 运行
java -cp out SplitMergeApp <命令> [参数]
```

### Maven 打包

```bash
# 清理并打包
mvn clean package

# 打包产物
target/split-merge-app-1.0.jar
```

### IDEA 中运行

1. File → Open → 选择项目目录
2. 右侧 Maven 面板 → split-merge-app → Lifecycle → package
3. 在 target 目录生成 `split-merge-app-1.0.jar`

## 使用方法

### analyze - 分析压缩文件

分析 ZIP 文件的结构、统计信息和 MD5。

```bash
java -jar split-merge-app-1.0.jar analyze <文件路径>
java -jar split-merge-app-1.0.jar a <文件路径>
```

**示例：**
```bash
java -jar split-merge-app-1.0.jar analyze big.zip
```

**输出示例：**
```
=== 压缩文件分析 ===
文件名: big.zip
文件大小: 1.50 GB
文件路径: /path/to/big.zip
格式: ZIP
压缩文件数量: 128

文件列表:
----------------------------------------------------------------------
  docs/readme.txt (压缩后: 4.23 KB)
  images/logo.png (压缩后: 128.34 KB)
  ...

统计信息:
  总文件数: 128
  压缩前总大小: 5.23 GB
  压缩后总大小: 1.50 GB
  压缩比: 71.32%
  最大文件: video/intro.mp4 (256.00 MB)

正在计算MD5...
文件MD5: d41d8cd98f00b204e9800998ecf8427e
```

---

### split - 拆分文件

将大文件拆分为指定大小的分块，便于拷贝和传输。

```bash
java -jar split-merge-app-1.0.jar split <文件路径> <分块大小(MB)> <输出目录>
java -jar split-merge-app-1.0.jar s <文件路径> <分块大小(MB)> <输出目录>
```

**参数说明：**
| 参数 | 说明 |
|------|------|
| 文件路径 | 要拆分的文件路径 |
| 分块大小(MB) | 每个分块的大小，单位为 MB |
| 输出目录 | 分块文件的输出目录 |

**示例：**
```bash
# 将大文件拆分为每块 100MB
java -jar split-merge-app-1.0.jar split big.zip 100 output_dir

# 将大文件拆分为每块 50MB
java -jar split-merge-app-1.0.jar split movie.mkv 50 backup
```

**输出示例：**
```
=== 文件拆分 ===
源文件: big.zip
文件大小: 1.50 GB
分块大小: 100.00 MB
分块数量: 16
输出目录: output_dir

正在计算原始文件MD5...
计算进度: 100%

正在创建分块 1/16: big.zip.part000
  分块MD5: b2d1236c286a3c0704224fe4105eca49
正在创建分块 2/16: big.zip.part001
  分块MD5: c3e2345d297b4c0805235ff5116fda50
...

拆分完成！
原始文件MD5: d41d8cd98f00b204e9800998ecf8427e
清单文件: output_dir/big.zip.manifest
```

**生成文件：**
```
output_dir/
├── big.zip.part000      # 分块1
├── big.zip.part001      # 分块2
├── big.zip.part002      # 分块3
├── ...
├── big.zip.part015      # 分块16
└── big.zip.manifest     # 清单文件（包含MD5信息）
```

---

### merge - 合并文件

将分块文件合并为原始文件。

```bash
java -jar split-merge-app-1.0.jar merge <分块目录> <输出文件>
java -jar split-merge-app-1.0.jar m <分块目录> <输出文件>
```

**参数说明：**
| 参数 | 说明 |
|------|------|
| 分块目录 | 存放分块文件的目录（需包含 .manifest 清单文件） |
| 输出文件 | 合并后的输出文件路径 |

**示例：**
```bash
java -jar split-merge-app-1.0.jar merge output_dir merged.zip
```

**输出示例：**
```
=== 文件合并 ===
原始文件: big.zip
找到分块: 16
输出文件: merged.zip
预期MD5: d41d8cd98f00b204e9800998ecf8427e

正在合并分块 1/16: big.zip.part000
正在合并分块 2/16: big.zip.part001
...

正在计算合并后文件的MD5...
计算进度: 100%
合并完成！
输出文件: merged.zip
MD5: d41d8cd98f00b204e9800998ecf8427e
文件大小: 1.50 GB
```

---

### md5 - 计算单个文件 MD5

计算并显示文件的 MD5 值。

```bash
java -jar split-merge-app-1.0.jar md5 <文件路径>
```

**示例：**
```bash
java -jar split-merge-app-1.0.jar md5 big.zip
```

**输出示例：**
```
正在计算MD5...
计算进度: 100%
MD5: d41d8cd98f00b204e9800998ecf8427e
```

---

### listmd5 - 批量查看 MD5 列表

列出目录下所有文件的 MD5 值。

```bash
java -jar split-merge-app-1.0.jar listmd5 <目录或文件路径>
java -jar split-merge-app-1.0.jar lm <目录或文件路径>
```

**示例：**
```bash
# 查看目录
java -jar split-merge-app-1.0.jar listmd5 output_dir

# 查看单个文件
java -jar split-merge-app-1.0.jar lm test/sample.dat
```

**输出示例：**
```
=== 目录MD5列表 ===
MD5                               文件名
----------------------------------------------------------------
dedab6d9d6503e49e6f2c65d0a7fcff7  big.zip.manifest
b2d1236c286a3c0704224fe4105eca49  big.zip.part000
b2d1236c286a3c0704224fe4105eca49  big.zip.part001
b6d81b360a5672d80c27430f39153e2c  big.zip.part002
----------------------------------------------------------------
文件数: 4
总大小: 1.50 GB
```

---

### verify - 验证 MD5

验证文件或分块目录的完整性。

```bash
java -jar split-merge-app-1.0.jar verify <文件或目录> <预期MD5>
java -jar split-merge-app-1.0.jar v <文件或目录> <预期MD5>
```

**示例：**
```bash
# 验证合并后的文件
java -jar split-merge-app-1.0.jar verify merged.zip d41d8cd98f00b204e9800998ecf8427e

# 验证分块目录（自动从 manifest 读取预期值）
java -jar split-merge-app-1.0.jar verify output_dir
```

**输出示例：**
```
=== MD5验证 ===
预期MD5: d41d8cd98f00b204e9800998ecf8427e
实际MD5: d41d8cd98f00b204e9800998ecf8427e
验证结果: 通过 ✓
```

---

## 完整工作流程

### 场景：拷贝大文件到另一台电脑

**Step 1：A 电脑上拆分文件**
```bash
java -jar split-merge-app-1.0.jar split large_file.zip 100 usb_drive/parts
```

**Step 2：拷贝分块到 B 电脑**
```
usb_drive/parts/
├── large_file.zip.part000
├── large_file.zip.part001
├── ...
├── large_file.zip.part014
└── large_file.zip.part015
└── large_file.zip.manifest   <-- 必须一起拷贝
```

**Step 3：B 电脑上合并文件**
```bash
java -jar split-merge-app-1.0.jar merge usb_drive/parts merged_file.zip
```

**Step 4：验证完整性**
```bash
java -jar split-merge-app-1.0.jar verify merged_file.zip <原始MD5>
```

---

## 清单文件格式

`.manifest` 文件记录了拆分信息，用于合并时恢复原始文件名：

```ini
# 文件拆分清单
# 生成时间: Thu Jun 18 12:00:00 CST 2026

original_name=big.zip
original_size=1610612736
original_md5=d41d8cd98f00b204e9800998ecf8427e
part_count=16

# 分块MD5列表
part000_md5=b2d1236c286a3c0704224fe4105eca49
part001_md5=c3e2345d297b4c0805235ff5116fda50
part002_md5=a1b2c3d4e5f678901234567890123456
...
```

---

## 命令汇总

| 命令 | 别名 | 功能 |
|------|------|------|
| `analyze` | `a` | 分析压缩文件信息 |
| `split` | `s` | 拆分文件 |
| `merge` | `m` | 合并文件 |
| `md5` | - | 计算文件 MD5 |
| `listmd5` | `lm` | 列出目录 MD5 列表 |
| `verify` | `v` | 验证 MD5 |

## 常见问题

### Q: 合并时提示"未找到清单文件"？

清单文件（.manifest）是拆分时自动生成的，合并时必须放在分块同一目录下。

### Q: 如何验证合并后的文件是否正确？

```bash
# 方法1：使用 verify 命令
java -jar split-merge-app-1.0.jar verify merged.zip <预期MD5>

# 方法2：比较 MD5
java -jar split-merge-app-1.0.jar md5 original.zip
java -jar split-merge-app-1.0.jar md5 merged.zip
```

### Q: 拆分后的分块可以单独验证吗？

可以。每个分块都有自己的 MD5，记录在 .manifest 文件中。使用 `listmd5` 可以查看所有分块的 MD5。

### Q: 分块丢失怎么办？

如果分块丢失，将无法完整合并文件。请从原文件重新拆分，确保所有分块完整。

---

## 许可证

MIT License
