# Script: run-api-tests.ps1
# Description: Automate CVConnect API Testing using Newman

$COLLECTION_PATH = "postman/cvconnect_tests.postman_collection.json"
$REPORT_DIR = "reports"
$JSON_REPORT = "$REPORT_DIR/report.json"
$HTML_REPORT = "$REPORT_DIR/report.html"

# 1. Create reports directory if not exists
if (!(Test-Path $REPORT_DIR)) {
    New-Item -ItemType Directory -Path $REPORT_DIR
}

# 2. Check for Newman installation
if (!(Get-Command newman -ErrorAction SilentlyContinue)) {
    Write-Host "Newman not found. Installing via npm..." -ForegroundColor Yellow
    npm install -g newman newman-reporter-htmlextra
}

# 3. Run Newman
Write-Host "Starting API Tests for CVConnect..." -ForegroundColor Cyan
newman run $COLLECTION_PATH `
    --reporters cli,json,htmlextra `
    --reporter-json-export $JSON_REPORT `
    --reporter-htmlextra-export $HTML_REPORT `
    --color on

# 4. Success Message
if ($LASTEXITCODE -eq 0) {
    Write-Host "`n[SUCCESS] All API tests passed!" -ForegroundColor Green
} else {
    Write-Host "`n[FAILURE] Some tests failed. Check the reports in $REPORT_DIR/" -ForegroundColor Red
}

Write-Host "`nReports available at:"
Write-Host "- CLI: (Above output)"
Write-Host "- JSON: $JSON_REPORT"
Write-Host "- HTML: $HTML_REPORT"
