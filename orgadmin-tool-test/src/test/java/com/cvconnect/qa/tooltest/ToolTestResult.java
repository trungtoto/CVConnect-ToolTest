package com.cvconnect.qa.tooltest;

record ToolTestResult(
        ToolTestCase testCase,
        String actualUi,
        String actualDatabase,
        String result,
        String note,
        String screenshot
) {
}
