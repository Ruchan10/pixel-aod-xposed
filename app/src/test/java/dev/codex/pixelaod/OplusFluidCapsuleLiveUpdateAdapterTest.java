package dev.codex.pixelaod;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;

public class OplusFluidCapsuleLiveUpdateAdapterTest {
    @Test
    public void extractServiceIdSkipsNotificationCapsules() {
        assertEquals("", OplusFluidCapsuleLiveUpdateAdapter.extractServiceId(
                "CapsuleItemView(notification_capsule56124572)"));
        assertEquals("268451943", OplusFluidCapsuleLiveUpdateAdapter.extractServiceId(
                "CapsuleItemView(268451943|261057777956242_141|0|1797662889343)"));
        assertTrue(OplusFluidCapsuleLiveUpdateAdapter.isNotificationCapsuleId(
                "notification_capsule123"));
        assertFalse(OplusFluidCapsuleLiveUpdateAdapter.isNotificationCapsuleId("268451943"));
    }

    @Test
    public void normalizeMinuteChipRoundsDownToMinuteGranularity() {
        assertEquals("3m", OplusFluidCapsuleLiveUpdateAdapter.normalizeMinuteChip("02:58"));
        assertEquals("3m", OplusFluidCapsuleLiveUpdateAdapter.normalizeMinuteChip("2 min 57 s"));
        assertEquals("<1m", OplusFluidCapsuleLiveUpdateAdapter.normalizeMinuteChip("00:42"));
        assertEquals("1h 3m", OplusFluidCapsuleLiveUpdateAdapter.normalizeMinuteChip("1:02:09"));
        assertEquals("", OplusFluidCapsuleLiveUpdateAdapter.normalizeMinuteChip("Timer"));
    }

    @Test
    public void parseSeedlingJsonNormalizesTimerFields() {
        String json = "{\"timer_hour\":\"\",\"timer_minute\":\"02\","
                + "\"timer_second\":\"58\",\"timer_capsule_play\":true,"
                + "\"timer_operate_checked\":true,"
                + "\"timer_icon_image\":\"$r('images.web_logo')\"}";
        PixelAodLiveUpdatePolicy.LiveUpdateData data =
                OplusFluidCapsuleLiveUpdateAdapter.parseSeedlingJson(
                        json, "268451943", "Timer", "Paused", null, 1000L);
        assertTrue(data.hasDisplayableText());
        assertEquals("fluid:268451943", data.notificationKey);
        assertEquals("Timer", data.title);
        assertEquals("3m", data.shortCriticalText);
        assertEquals("", data.subtitle);
    }

    @Test
    public void parseSeedlingJsonMarksPausedTimer() {
        String json = "{\"timer_minute\":\"05\",\"timer_second\":\"10\","
                + "\"timer_capsule_play\":false,\"timer_operate_checked\":false}";
        PixelAodLiveUpdatePolicy.LiveUpdateData data =
                OplusFluidCapsuleLiveUpdateAdapter.parseSeedlingJson(
                        json, "268451943", "Timer", "Paused", null, 1000L);
        assertEquals("6m", data.shortCriticalText);
        assertEquals("Paused", data.subtitle);
    }

    @Test
    public void parseCapsuleTextsIgnoresNoiseAndExtractsChip() {
        PixelAodLiveUpdatePolicy.LiveUpdateData data =
                OplusFluidCapsuleLiveUpdateAdapter.parseCapsuleTexts(
                        "268451943",
                        Arrays.asList(":", "02:58", "Kitchen"),
                        "Timer", null, 1000L);
        assertTrue(data.hasDisplayableText());
        assertEquals("Kitchen", data.title);
        assertEquals("3m", data.shortCriticalText);
    }

    @Test
    public void parseCapsuleTextsUsesFallbackTitleWhenOnlyTimerPresent() {
        PixelAodLiveUpdatePolicy.LiveUpdateData data =
                OplusFluidCapsuleLiveUpdateAdapter.parseCapsuleTexts(
                        "268451943", Collections.singletonList("01:15"), "Timer", null, 1000L);
        assertEquals("Timer", data.title);
        assertEquals("2m", data.shortCriticalText);
    }

    @Test
    public void extractServiceIdParsesAmpersandSeedlingCallbackIds() {
        assertEquals("268451943", OplusFluidCapsuleLiveUpdateAdapter.extractServiceId(
                "268451943&261057777956242_141#seedling_client_notification"));
        assertEquals("268451943", OplusFluidCapsuleLiveUpdateAdapter.extractServiceId(
                "CapsuleItemView(268451943&123#456)"));
        assertEquals("268451943", OplusFluidCapsuleLiveUpdateAdapter.extractServiceId(
                "268451943,meta"));
    }

    @Test
    public void extractJsonFromCallbackBytesHandlesDirectAndWrappedPayloads() {
        String timerJson = "{\"timer_minute\":\"02\",\"timer_second\":\"58\"}";
        String direct = "prefix\u0000" + timerJson + "\u0001suffix";
        assertEquals(timerJson, OplusFluidCapsuleLiveUpdateAdapter.extractJsonFromCallbackBytes(
                direct.getBytes(StandardCharsets.UTF_8)));

        String nestedWrapper = "{\"meta\":{\"id\":1},\"data\":" + timerJson + "}";
        assertEquals(timerJson, OplusFluidCapsuleLiveUpdateAdapter.extractJsonFromCallbackBytes(
                nestedWrapper.getBytes(StandardCharsets.UTF_8)));

        String reversedB64 = new StringBuilder(
                Base64.getEncoder().encodeToString(timerJson.getBytes(StandardCharsets.UTF_8)))
                .reverse().toString();
        String wrapped = "header,yyy##" + reversedB64 + "xxx[sdk:123]";
        assertEquals(timerJson, OplusFluidCapsuleLiveUpdateAdapter.extractJsonFromCallbackBytes(
                wrapped.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    public void decodeReversedBase64PayloadRecoversJson() {
        String json = "{\"timer_minute\":\"04\",\"timer_second\":\"12\"}";
        String reversed = new StringBuilder(
                Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8)))
                .reverse().toString();
        assertEquals(json, OplusFluidCapsuleLiveUpdateAdapter.decodeReversedBase64Payload(reversed));
    }
}
