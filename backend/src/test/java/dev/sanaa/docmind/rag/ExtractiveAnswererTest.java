package dev.sanaa.docmind.rag;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExtractiveAnswererTest {

    private final ExtractiveAnswerer answerer = new ExtractiveAnswerer();

    @Test
    void picksTheSentenceThatStatesTheLeaveAllowance() {
        Citation hr = new Citation(1, "hr", "atlas-forge-hr-policy.md", 0, null,
                "snippet",
                "Full-time employees receive 25 working days of paid annual leave per calendar year, "
                        + "in addition to Moroccan public holidays observed in Casablanca. "
                        + "Contractors and interns do not accrue paid annual leave.",
                0.8);
        Citation api = new Citation(2, "api", "atlas-forge-platform-api.md", 0, null,
                "snippet",
                "Each access token may send 120 requests per minute, with a burst allowance of 30 requests.",
                0.2);

        String answer = answerer.compose(
                "How many days of paid annual leave do full-time Atlas Forge employees receive?",
                List.of(hr, api));

        assertThat(answer).contains("25 working days");
        assertThat(answer).contains("[1]");
        assertThat(answer).doesNotContain("120 requests");
    }

    @Test
    void saysWhenTheLibraryHasNoPassages() {
        assertThat(answerer.compose("Anything?", List.of()))
                .contains("couldn't find a matching passage");
    }
}
