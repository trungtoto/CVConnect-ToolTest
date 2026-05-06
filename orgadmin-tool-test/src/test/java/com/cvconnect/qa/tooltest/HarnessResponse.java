package com.cvconnect.qa.tooltest;

import com.fasterxml.jackson.databind.JsonNode;

record HarnessResponse(
        String requestStatus,
        int httpStatus,
        String businessCode,
        int elapsedMs,
        JsonNode body
) {
}
