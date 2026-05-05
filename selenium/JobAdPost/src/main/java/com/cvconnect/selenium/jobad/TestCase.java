package com.cvconnect.selenium.jobad;

/**
 * Model class đại diện cho một test case được đọc từ file Excel.
 * Mỗi test case tương ứng với một dòng dữ liệu trong sheet Excel.
 */
public class TestCase {

    /** Mã định danh test case, ví dụ: TC-JAP-01 */
    private String testCaseId;

    /** Mục tiêu / mô tả của test case */
    private String objective;

    /** Kỹ thuật kiểm thử được áp dụng (ECP, BVA, …) */
    private String technique;

    /** Các bước thực hiện */
    private String steps;

    /** Dữ liệu đầu vào theo định dạng key=value; */
    private String inputData;

    /** Kết quả mong đợi */
    private String expectedResult;

    /** Số dòng trong Excel (dùng để ghi kết quả trả về) */
    private int rowIndex;

    // -----------------------------------------------------------------
    // Constructor
    // -----------------------------------------------------------------

    public TestCase() {}

    public TestCase(String testCaseId, String objective, String technique,
                    String steps, String inputData, String expectedResult,
                    int rowIndex) {
        this.testCaseId     = testCaseId;
        this.objective      = objective;
        this.technique      = technique;
        this.steps          = steps;
        this.inputData      = inputData;
        this.expectedResult = expectedResult;
        this.rowIndex       = rowIndex;
    }

    // -----------------------------------------------------------------
    // Getters / Setters
    // -----------------------------------------------------------------

    public String getTestCaseId()     { return testCaseId; }
    public void   setTestCaseId(String v) { this.testCaseId = v; }

    public String getObjective()     { return objective; }
    public void   setObjective(String v) { this.objective = v; }

    public String getTechnique()     { return technique; }
    public void   setTechnique(String v) { this.technique = v; }

    public String getSteps()         { return steps; }
    public void   setSteps(String v) { this.steps = v; }

    public String getInputData()     { return inputData; }
    public void   setInputData(String v) { this.inputData = v; }

    public String getExpectedResult()     { return expectedResult; }
    public void   setExpectedResult(String v) { this.expectedResult = v; }

    public int  getRowIndex()         { return rowIndex; }
    public void setRowIndex(int v)    { this.rowIndex = v; }

    @Override
    public String toString() {
        return String.format("TestCase{id='%s', objective='%s', technique='%s'}",
                testCaseId, objective, technique);
    }
}
