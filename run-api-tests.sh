#!/bin/bash
# Script: run-api-tests.sh
# Description: Automate CVConnect API Testing using Newman (Linux/Mac)

COLLECTION_PATH="postman/cvconnect_tests.postman_collection.json"
REPORT_DIR="reports"
JSON_REPORT="$REPORT_DIR/report.json"
HTML_REPORT="$REPORT_DIR/report.html"

# 1. Create reports directory if not exists
mkdir -p "$REPORT_DIR"

# 2. Check for Newman installation
if ! command -v newman &> /dev/null
then
    echo "Newman not found. Installing via npm..."
    npm install -g newman newman-reporter-htmlextra
fi

# 3. Run Newman
echo "Starting API Tests for CVConnect..."
newman run "$COLLECTION_PATH" \
    --reporters cli,json,htmlextra \
    --reporter-json-export "$JSON_REPORT" \
    --reporter-htmlextra-export "$HTML_REPORT" \
    --color on

# 4. Result
if [ $? -eq 0 ]; then
    echo -e "\n[SUCCESS] All API tests passed!"
else
    echo -e "\n[FAILURE] Some tests failed. Check the reports in $REPORT_DIR/"
fi
