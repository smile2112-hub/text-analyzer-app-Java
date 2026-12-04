package com.techmiss.textanalyzer.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class WordCounterTest {

    @Test
    void countsWordsSeparatedByWhitespace() {
        assertEquals(4, WordCounter.count("  One\t two\nthree   four "));
        assertEquals(0, WordCounter.count(" \n\t "));
    }

    @Test
    void limitsGeneratedAnalysisToOneHundredWords() {
        String generated = String.join(" ", java.util.Collections.nCopies(107, "word"));
        String bounded = WordCounter.limit(generated, 100);

        assertEquals(100, WordCounter.count(bounded));
    }
}
