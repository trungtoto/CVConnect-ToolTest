package com.cvconnect.qa.tooltest;

record ToolTestCase(
        String group,
        String id,
        String sourceSystemTc,
        String inputData,
        String expectedUi,
        String expectedDatabase,
        String rollback,
        String tester
) {
}
