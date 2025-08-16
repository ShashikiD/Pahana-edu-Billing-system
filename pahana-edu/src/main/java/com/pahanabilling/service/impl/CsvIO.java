package com.pahanabilling.service.impl;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

final class CsvIO {
    private CsvIO() {}

    static List<String[]> read(Path file, boolean skipHeader) {
        List<String[]> rows = new ArrayList<>();
        if (!Files.exists(file)) return rows;
        try (BufferedReader br = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line; boolean headerSeen = !skipHeader;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                if (!headerSeen) { headerSeen = true; continue; }
            rows.add(line.split(",", -1));
            }
        } catch (IOException ignored) {}
        return rows;
    }

    static void write(Path file, String header, List<String[]> rows) {
        try {
            Files.createDirectories(file.getParent());
            try (BufferedWriter bw = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                if (header != null && !header.isEmpty()) {
                    bw.write(header); bw.newLine();
                }
                for (String[] r : rows) {
                    bw.write(String.join(",", r)); bw.newLine();
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("CSV write failed: " + file + " :: " + e.getMessage(), e);
        }
    }
}
