package com.cvconnect.qa.tooltest;

import com.fasterxml.jackson.databind.JsonNode;

record ApiResponse(int statusCode, JsonNode body, String rawBody) {
}
