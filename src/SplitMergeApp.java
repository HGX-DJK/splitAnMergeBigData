import java.io.*;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;

public class SplitMergeApp {

    private static final int BUFFER_SIZE = 1024 * 1024;  // 1MB buffer
    private static final String PART_EXTENSION = ".part";
    private static final String MANIFEST_EXTENSION = ".manifest";
    private static final char[] HEX_CHARS = "0123456789abcdef".toCharArray();

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            printUsage();
            return;
        }

        String command = args[0].toLowerCase();

        switch (command) {
            case "analyze":
            case "a":
                if (args.length < 2) {
                    System.out.println("请指定要分析的文件路径");
                    return;
                }
                analyzeArchive(args[1]);
                break;

            case "split":
            case "s":
                if (args.length < 4) {
                    System.out.println("用法: split <文件路径> <分块大小(MB)> <输出目录>");
                    return;
                }
                long chunkSize = Long.parseLong(args[2]) * 1024 * 1024;
                splitFile(args[1], chunkSize, args[3]);
                break;

            case "merge":
            case "m":
                if (args.length < 3) {
                    System.out.println("用法: merge <分块目录> <输出文件>");
                    return;
                }
                mergeFiles(args[1], args[2]);
                break;

            case "verify":
            case "v":
                if (args.length < 3) {
                    System.out.println("用法: verify <文件或分块目录> <预期MD5>");
                    return;
                }
                verifyMd5(args[1], args[2]);
                break;

            case "md5":
                if (args.length < 2) {
                    System.out.println("请指定要计算MD5的文件路径");
                    return;
                }
                String md5 = calculateMd5(args[1]);
                System.out.println("MD5: " + md5);
                break;

            case "listmd5":
            case "lm":
                if (args.length < 2) {
                    System.out.println("用法: listmd5 <目录或文件路径>");
                    return;
                }
                listMd5(args[1]);
                break;

            default:
                printUsage();
        }
    }

    private static void printUsage() {
        System.out.println("=== 大压缩文件分析、拆分、合并及MD5校验工具 ===\n");
        System.out.println("用法: java SplitMergeApp <命令> [参数]\n");
        System.out.println("命令:");
        System.out.println("  analyze, a <文件路径>     - 分析压缩文件信息");
        System.out.println("  split, s <文件> <大小(MB)> <输出目录>  - 拆分文件");
        System.out.println("  merge, m <分块目录> <输出文件>  - 合并文件");
        System.out.println("  verify, v <文件或目录> <预期MD5>  - 验证MD5");
        System.out.println("  md5 <文件路径>            - 计算文件MD5");
        System.out.println("  listmd5, lm <目录或文件>  - 列出文件MD5列表");
        System.out.println("\n示例:");
        System.out.println("  java SplitMergeApp analyze big.zip");
        System.out.println("  java SplitMergeApp split big.zip 100 output_dir");
        System.out.println("  java SplitMergeApp merge output_dir merged.zip");
        System.out.println("  java SplitMergeApp verify output_dir d41d8cd98f00b204e9800998ecf8427e");
    }

    public static void analyzeArchive(String filePath) throws Exception {
        File file = new File(filePath);
        if (!file.exists()) {
            throw new FileNotFoundException("文件不存在: " + filePath);
        }

        System.out.println("=== 压缩文件分析 ===");
        System.out.println("文件名: " + file.getName());
        System.out.println("文件大小: " + formatSize(file.length()));
        System.out.println("文件路径: " + file.getAbsolutePath());

        String lowerName = file.getName().toLowerCase();
        if (lowerName.endsWith(".zip")) {
            analyzeZipFile(file);
        } else if (lowerName.endsWith(".rar")) {
            System.out.println("格式: RAR (需要WinRAR支持)");
        } else if (lowerName.endsWith(".7z")) {
            System.out.println("格式: 7z (需要7-Zip支持)");
        } else {
            System.out.println("格式: 未知");
        }

        System.out.println("\n正在计算MD5...");
        String md5 = calculateMd5(filePath);
        System.out.println("文件MD5: " + md5);
    }

    private static void analyzeZipFile(File file) throws IOException {
        System.out.println("格式: ZIP");

        try (ZipFile zipFile = new ZipFile(file)) {
            System.out.println("压缩文件数量: " + zipFile.size());

            long totalUncompressed = 0;
            long totalCompressed = 0;
            int fileCount = 0;
            String largestFile = "";
            long largestSize = 0;

            System.out.println("\n文件列表:");
            System.out.println("----------------------------------------------------------------------");

            Enumeration<? extends ZipEntry> entries = zipFile.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (!entry.isDirectory()) {
                    fileCount++;
                    long uncompressed = entry.getSize();
                    long compressed = entry.getCompressedSize();

                    totalUncompressed += uncompressed;
                    totalCompressed += compressed;

                    if (uncompressed > largestSize) {
                        largestSize = uncompressed;
                        largestFile = entry.getName();
                    }

                    if (fileCount <= 20) {
                        System.out.printf("  %s (压缩后: %s)%n",
                            entry.getName(),
                            formatSize(compressed));
                    }
                }
            }

            if (fileCount > 20) {
                System.out.println("  ... 还有 " + (fileCount - 20) + " 个文件");
            }

            System.out.println("----------------------------------------------------------------------");
            System.out.println("\n统计信息:");
            System.out.println("  总文件数: " + fileCount);
            System.out.println("  压缩前总大小: " + formatSize(totalUncompressed));
            System.out.println("  压缩后总大小: " + formatSize(totalCompressed));
            if (totalUncompressed > 0) {
                System.out.printf("  压缩比: %.2f%%%n",
                    (1 - (double) totalCompressed / totalUncompressed) * 100);
            }
            if (!largestFile.isEmpty()) {
                System.out.println("  最大文件: " + largestFile + " (" + formatSize(largestSize) + ")");
            }
        }
    }

    public static void splitFile(String filePath, long chunkSize, String outputDir) throws Exception {
        File inputFile = new File(filePath);
        if (!inputFile.exists()) {
            throw new FileNotFoundException("文件不存在: " + filePath);
        }

        File outDir = new File(outputDir);
        if (!outDir.exists()) {
            outDir.mkdirs();
        }

        String baseName = inputFile.getName();
        long fileSize = inputFile.length();
        int partCount = (int) Math.ceil((double) fileSize / chunkSize);

        System.out.println("=== 文件拆分 ===");
        System.out.println("源文件: " + inputFile.getName());
        System.out.println("文件大小: " + formatSize(fileSize));
        System.out.println("分块大小: " + formatSize(chunkSize));
        System.out.println("分块数量: " + partCount);
        System.out.println("输出目录: " + outputDir);

        // 计算原始文件MD5和分块MD5（一次读取完成）
        System.out.println("\n正在计算MD5并拆分...");
        MessageDigest originalMd = MessageDigest.getInstance("MD5");
        List<String> partMd5List = new ArrayList<>();

        try (FileInputStream fis = new FileInputStream(inputFile);
             BufferedInputStream bis = new BufferedInputStream(fis, BUFFER_SIZE);
             FileChannel inChannel = fis.getChannel()) {

            ByteBuffer buffer = ByteBuffer.allocate(BUFFER_SIZE);

            for (int i = 0; i < partCount; i++) {
                String partPath = new File(outDir, baseName + PART_EXTENSION + String.format("%03d", i)).getAbsolutePath();

                System.out.printf("\n正在创建分块 %d/%d: %s%n", i + 1, partCount, new File(partPath).getName());

                MessageDigest partMd = MessageDigest.getInstance("MD5");
                long remaining = chunkSize;

                try (FileOutputStream fos = new FileOutputStream(partPath);
                     BufferedOutputStream bos = new BufferedOutputStream(fos, BUFFER_SIZE)) {
                    while (remaining > 0) {
                        int bytesToRead = (int) Math.min(remaining, BUFFER_SIZE);
                        buffer.clear();
                        int read = inChannel.read(buffer);
                        if (read == -1) break;

                        buffer.flip();
                        byte[] bytes = new byte[read];
                        buffer.get(bytes);
                        originalMd.update(bytes);
                        partMd.update(bytes);
                        bos.write(bytes);

                        remaining -= read;
                    }
                }

                String partMd5 = bytesToHex(partMd.digest());
                partMd5List.add(partMd5);
                System.out.println("  分块MD5: " + partMd5);
            }
        }

        String originalMd5 = bytesToHex(originalMd.digest());

        // 生成清单文件
        String manifestPath = new File(outDir, baseName + MANIFEST_EXTENSION).getAbsolutePath();
        writeManifest(manifestPath, baseName, fileSize, originalMd5, partMd5List);

        System.out.println("\n拆分完成！");
        System.out.println("原始文件MD5: " + originalMd5);
        System.out.println("清单文件: " + manifestPath);
    }

    private static void writeManifest(String path, String originalName, long originalSize,
                                      String originalMd5, List<String> partMd5List) throws IOException {
        Properties props = new Properties();
        props.setProperty("original_name", originalName);
        props.setProperty("original_size", String.valueOf(originalSize));
        props.setProperty("original_md5", originalMd5);
        props.setProperty("part_count", String.valueOf(partMd5List.size()));
        for (int i = 0; i < partMd5List.size(); i++) {
            props.setProperty("part" + String.format("%03d", i) + "_md5", partMd5List.get(i));
        }

        try (FileOutputStream fos = new FileOutputStream(path)) {
            props.store(fos, "文件拆分清单 - 生成时间: " + new Date());
        }
    }

    public static void mergeFiles(String partDir, String outputFile) throws Exception {
        File directory = new File(partDir);
        if (!directory.exists() || !directory.isDirectory()) {
            throw new FileNotFoundException("分块目录不存在: " + partDir);
        }

        // 从 manifest 获取原始文件名
        File[] manifestFiles = directory.listFiles((dir, name) -> name.endsWith(MANIFEST_EXTENSION));
        if (manifestFiles == null || manifestFiles.length == 0) {
            throw new FileNotFoundException("未找到清单文件: " + MANIFEST_EXTENSION);
        }

        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(manifestFiles[0])) {
            props.load(fis);
        }

        String originalName = props.getProperty("original_name");
        String expectedMd5 = props.getProperty("original_md5");

        // 查找分块文件
        List<String> partFiles = new ArrayList<>();
        String pattern = originalName + PART_EXTENSION;

        File[] files = directory.listFiles((dir, name) ->
            name.startsWith(pattern) && name.matches(pattern + "\\d{3}"));

        if (files != null) {
            Arrays.sort(files, Comparator.comparing(File::getName));
            for (File f : files) {
                partFiles.add(f.getAbsolutePath());
            }
        }

        if (partFiles.isEmpty()) {
            throw new FileNotFoundException("未找到分块文件: " + pattern + "*");
        }

        System.out.println("=== 文件合并 ===");
        System.out.println("原始文件: " + originalName);
        System.out.println("找到分块: " + partFiles.size());
        System.out.println("输出文件: " + outputFile);
        System.out.println("预期MD5: " + expectedMd5);

        MessageDigest md = MessageDigest.getInstance("MD5");

        try (FileOutputStream fos = new FileOutputStream(outputFile);
             BufferedOutputStream bos = new BufferedOutputStream(fos, BUFFER_SIZE)) {
            byte[] buffer = new byte[BUFFER_SIZE];

            for (int i = 0; i < partFiles.size(); i++) {
                String partPath = partFiles.get(i);
                System.out.printf("正在合并分块 %d/%d: %s%n", i + 1, partFiles.size(),
                    new File(partPath).getName());

                try (FileInputStream fis = new FileInputStream(partPath);
                     BufferedInputStream bis = new BufferedInputStream(fis, BUFFER_SIZE)) {
                    int bytesRead;
                    while ((bytesRead = bis.read(buffer)) != -1) {
                        bos.write(buffer, 0, bytesRead);
                        md.update(buffer, 0, bytesRead);
                    }
                }
            }
        }

        String mergedMd5 = bytesToHex(md.digest());
        System.out.println("合并完成!");
        System.out.println("输出文件: " + outputFile);
        System.out.println("MD5: " + mergedMd5);
        System.out.println("文件大小: " + formatSize(new File(outputFile).length()));
    }

    public static boolean verifyMd5(String path, String expectedMd5) throws Exception {
        System.out.println("=== MD5验证 ===");
        System.out.println("预期MD5: " + expectedMd5);

        File file = new File(path);

        if (file.isDirectory()) {
            // 查找manifest文件
            File[] manifestFiles = file.listFiles((dir, name) -> name.endsWith(MANIFEST_EXTENSION));
            if (manifestFiles == null || manifestFiles.length == 0) {
                System.out.println("未找到清单文件");
                return false;
            }

            // 读取manifest验证每个分块
            Properties props = new Properties();
            try (FileInputStream fis = new FileInputStream(manifestFiles[0])) {
                props.load(fis);
            }

            String originalMd5 = props.getProperty("original_md5");
            int partCount = Integer.parseInt(props.getProperty("part_count"));
            String originalName = props.getProperty("original_name");

            System.out.println("原始文件MD5: " + originalMd5);
            System.out.println("验证分块数量: " + partCount);

            // 验证每个分块MD5
            int verified = 0;
            for (int i = 0; i < partCount; i++) {
                String expectedPartMd5 = props.getProperty("part" + String.format("%03d", i) + "_md5");
                String partPath = new File(file, originalName + PART_EXTENSION + String.format("%03d", i)).getAbsolutePath();

                if (new File(partPath).exists()) {
                    String actualPartMd5 = calculateMd5(partPath);
                    if (expectedPartMd5.equals(actualPartMd5)) {
                        verified++;
                    } else {
                        System.out.printf("  分块 %03d MD5不匹配!%n", i);
                    }
                } else {
                    System.out.printf("  分块 %03d 缺失!%n", i);
                }
            }

            boolean allVerified = verified == partCount;
            System.out.println("分块验证结果: " + verified + "/" + partCount +
                (allVerified ? " ✓" : " ✗"));

            // 验证合并后MD5
            System.out.println("\n提示: 合并后请使用 verify <合并文件> " + originalMd5 + " 验证完整性");
            return allVerified;
        } else {
            String actualMd5 = calculateMd5(path);
            System.out.println("实际MD5: " + actualMd5);
            boolean match = actualMd5.equalsIgnoreCase(expectedMd5);
            System.out.println("验证结果: " + (match ? "通过 ✓" : "失败 ✗"));
            return match;
        }
    }

    public static String calculateMd5(String filePath) throws Exception {
        File file = new File(filePath);
        if (!file.exists()) {
            throw new FileNotFoundException("文件不存在: " + filePath);
        }

        MessageDigest md = MessageDigest.getInstance("MD5");

        try (FileInputStream fis = new FileInputStream(file);
             FileChannel channel = fis.getChannel()) {

            ByteBuffer buffer = ByteBuffer.allocate(BUFFER_SIZE);
            long fileSize = file.length();
            long totalRead = 0;
            int lastProgress = 0;

            int bytesRead;
            while ((bytesRead = channel.read(buffer)) != -1) {
                buffer.flip();
                md.update(buffer);
                buffer.clear();

                totalRead += bytesRead;
                if (fileSize > 0) {
                    int progress = (int) Math.min(100, totalRead * 100 / fileSize);
                    if (progress >= lastProgress + 10) {
                        System.out.printf("\r计算进度: %d%%", progress);
                        System.out.flush();
                        lastProgress = progress;
                    }
                }
            }
            System.out.print("\r计算进度: 100%      \n");
        }

        return bytesToHex(md.digest());
    }

    public static void listMd5(String path) throws Exception {
        File file = new File(path);

        if (file.isFile()) {
            System.out.println("=== 文件MD5 ===");
            System.out.printf("%s  %s%n", calculateMd5(path), file.getName());
            return;
        }

        if (!file.isDirectory()) {
            throw new FileNotFoundException("路径不存在: " + path);
        }

        System.out.println("=== 目录MD5列表 ===");
        System.out.printf("%-32s  %s%n", "MD5", "文件名");
        System.out.println("--------------------------------");

        File[] files = file.listFiles();
        if (files == null || files.length == 0) {
            System.out.println("(空目录)");
            return;
        }

        // 排序显示
        Arrays.sort(files, Comparator.comparing(File::getName));

        int fileCount = 0;
        long totalSize = 0;

        for (File f : files) {
            if (f.isFile()) {
                String md5 = calculateMd5(f.getAbsolutePath());
                System.out.printf("%s  %s%n", md5, f.getName());
                fileCount++;
                totalSize += f.length();
            }
        }

        System.out.println("--------------------------------");
        System.out.println("文件数: " + fileCount);
        System.out.println("总大小: " + formatSize(totalSize));
    }

    private static String bytesToHex(byte[] bytes) {
        char[] hexChars = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int v = bytes[i] & 0xFF;
            hexChars[i * 2] = HEX_CHARS[v >>> 4];
            hexChars[i * 2 + 1] = HEX_CHARS[v & 0x0F];
        }
        return new String(hexChars);
    }

    private static String formatSize(long size) {
        if (size < 1024) {
            return size + " B";
        } else if (size < 1024 * 1024) {
            return String.format("%.2f KB", size / 1024.0);
        } else if (size < 1024 * 1024 * 1024) {
            return String.format("%.2f MB", size / (1024.0 * 1024));
        } else {
            return String.format("%.2f GB", size / (1024.0 * 1024 * 1024));
        }
    }
}
