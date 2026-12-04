package com.shreya.hospital.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utility to preprocess HTML templates by expanding {{include:...}} tags using partial files.
 * It copies all files from the source web directory to a target directory, processing .html files.
 */
public class TemplateProcessor {
    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("Usage: java TemplateProcessor <sourceDir> <targetDir>");
            return;
        }
        processAll(args[0], args[1]);
        System.out.println("Template processing completed.");
    }

    private static final Pattern INCLUDE_PATTERN = Pattern.compile("\\{\\{include:([a-zA-Z0-9_-]+)\\}\\}");

    /**
     * Process all files from {@code sourceDir} into {@code targetDir}.
     * @param sourceDir path to the original web directory (e.g., "web")
     * @param targetDir path to the directory where processed files will be written
     * @throws IOException if any file operation fails
     */
    public static void processAll(String sourceDir, String targetDir) throws IOException {
        Path src = Paths.get(sourceDir).toAbsolutePath().normalize();
        Path tgt = Paths.get(targetDir).toAbsolutePath().normalize();
        if (!Files.exists(src) || !Files.isDirectory(src)) {
            throw new IOException("Source web directory does not exist: " + src);
        }
        // Clean target if exists
        if (Files.exists(tgt)) {
            deleteRecursively(tgt);
        }
        Files.createDirectories(tgt);
        copyAndProcess(src, tgt);
    }

    private static void copyAndProcess(Path src, Path tgt) throws IOException {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(src)) {
            for (Path entry : stream) {
                Path dest = tgt.resolve(entry.getFileName());
                if (Files.isDirectory(entry)) {
                    // Skip the partials directory – we still need it for includes but copy its content as is
                    Files.createDirectories(dest);
                    copyAndProcess(entry, dest);
                } else {
                    // For HTML files, process includes; otherwise copy raw
                    if (entry.getFileName().toString().toLowerCase().endsWith(".html")) {
                        String raw = Files.readString(entry, StandardCharsets.UTF_8);
                        String processed = resolveIncludes(raw, src);
                        Files.writeString(dest, processed, StandardCharsets.UTF_8);
                    } else {
                        Files.copy(entry, dest);
                    }
                }
            }
        }
    }

    private static String resolveIncludes(String content, Path webRoot) throws IOException {
        Matcher matcher = INCLUDE_PATTERN.matcher(content);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String partialName = matcher.group(1);
            Path partialPath = webRoot.resolve("partials").resolve(partialName + ".html");
            String replacement = "";
            if (Files.exists(partialPath) && Files.isRegularFile(partialPath)) {
                replacement = Files.readString(partialPath, StandardCharsets.UTF_8);
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static void deleteRecursively(Path path) throws IOException {
        if (Files.isDirectory(path)) {
            try (DirectoryStream<Path> entries = Files.newDirectoryStream(path)) {
                for (Path entry : entries) {
                    deleteRecursively(entry);
                }
            }
        }
        Files.deleteIfExists(path);
    }
}
