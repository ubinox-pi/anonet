/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.logging
 * Created by: Ashish Kushwaha on 10-02-2026 15:00
 * File: LogExporter.java
 *
 * This source code is intended for educational and non-commercial purposes only.
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 *   - Attribution must be given to the original author.
 *   - The code must be shared under the same license.
 *   - Commercial use is strictly prohibited.
 */

package com.anonet.anonetclient.logging;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class LogExporter {

    private static final DateTimeFormatter FILE_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    public void exportToFile(List<LogEntry> entries, Path outputPath) throws IOException {
        Files.writeString(outputPath,exportToString(entries),StandardCharsets.UTF_8);
    }

    public void exportCurrentLogs(Path outputPath) throws IOException {
        exportToFile(AnonetLogger.getStorage().sessionEvents(), outputPath);
    }

    public Path exportToDefaultPath() throws IOException {
        String fileName = "anonet_log_" + LocalDateTime.now().format(FILE_DATE_FORMAT) + ".log";
        Path logsDir = Path.of(System.getProperty("user.home"), ".anonet", "logs");
        Files.createDirectories(logsDir);
        Path outputPath = logsDir.resolve(fileName);
        exportCurrentLogs(outputPath);
        return outputPath;
    }

    public String exportToString(List<LogEntry> entries) {
        return entries.stream().filter(LogEntry::isAppEvent).map(LogEntry::format)
                .collect(java.util.stream.Collectors.joining(System.lineSeparator()));
    }

    public void exportFiltered(LogLevel minLevel, String sourceFilter, Path outputPath) throws IOException {
        List<LogEntry> filtered = AnonetLogger.getStorage().search("", minLevel, sourceFilter);
        exportToFile(filtered, outputPath);
    }
}
