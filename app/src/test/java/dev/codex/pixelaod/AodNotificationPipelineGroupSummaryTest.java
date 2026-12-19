package dev.codex.pixelaod;

import org.junit.Test;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class AodNotificationPipelineGroupSummaryTest {
    private static final int FLAG_GROUP_SUMMARY = 0x00000200;

    @Test
    public void suppressesGroupSummaryWhenGroupHasVisibleChildren() {
        Set<String> withChildren = new HashSet<>(Collections.singletonList("group:gemini"));
        assertTrue(AodNotificationPipeline.shouldSuppressGroupSummary(
                FLAG_GROUP_SUMMARY, "group:gemini", withChildren));
        assertFalse(AodNotificationPipeline.shouldSuppressGroupSummary(
                0, "group:gemini", withChildren));
    }

    @Test
    public void keepsStandaloneGroupSummaryWithoutVisibleChildren() {
        Set<String> withChildren = new HashSet<>(Collections.singletonList("group:other"));
        assertFalse(AodNotificationPipeline.shouldSuppressGroupSummary(
                FLAG_GROUP_SUMMARY, "group:gemini", withChildren));
    }
}
