package com.techmiss.textanalyzer.service;

import java.util.Arrays;
import java.util.List;

public final class WordCounter {

    private WordCounter() {
    }

    public static int count(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        return text.trim().split("\\s+").length;
    }

    public static String limit(String text, int maximumWords) {
        List<String> words = Arrays.stream(text.trim().split("\\s+"))
                .filter(word -> !word.isEmpty())
                .limit(maximumWords)
                .toList();
        return String.join(" ", words);
    }
}
