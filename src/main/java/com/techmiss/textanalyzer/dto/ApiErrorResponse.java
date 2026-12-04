package com.techmiss.textanalyzer.dto;

import java.util.Map;

public record ApiErrorResponse(String message, Map<String, String> errors) {
}
