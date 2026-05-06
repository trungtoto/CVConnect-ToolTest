package com.cvconnect.qa.tooltest;

import java.nio.file.Path;

final class PathsConfig {
    static final Path ROOT = Path.of("").toAbsolutePath();
    static final Path HARNESS_DIR = ROOT.resolve("harness");
    static final Path REPORT_DIR = ROOT.resolve("reports");
    static final Path SCREENSHOT_DIR = REPORT_DIR.resolve("screenshots");
    static final Path WORKBOOK_PATH = ROOT.getParent().getParent().resolve("SQA.xlsx");
    static final String BASE_URL = System.getProperty("qa.baseUrl", "http://127.0.0.1:8888/api/v1");
    static final String HARNESS_URL = System.getProperty("qa.harnessUrl", "http://127.0.0.1:3001");

    private PathsConfig() {
    }
}
