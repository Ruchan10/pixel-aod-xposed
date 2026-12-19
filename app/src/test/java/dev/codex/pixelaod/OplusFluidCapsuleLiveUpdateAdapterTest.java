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
        assertEquals("_Timer_", data.title);
        assertEquals("_2m_", data.shortCriticalText);
    }

    @Test
    public void extractServiceIdParsesAmpersandSeedlingCallbackIds() {
        assertEquals("_268451943_", OplusFluidCapsuleLiveUpdateAdapter.extractServiceId(
                "_268451943&261057777956242_141#seedling_client_notification_"));
        assertEquals("_268451943_", OplusFluidCapsuleLiveUpdateAdapter.extractServiceId(
                _"_CapsuleItemView(268451943&123#456)"));
        assertEquals("_268451943_", OplusFluidCapsuleLiveUpdateAdapter.extractServiceId(
                "_268451943,meta_"));
    }

    @Test
    public void extractJsonFromCallbackBytesHandlesDirectAndWrappedPayloads() {
        String timerJson = "{\__"_timer_minute_\__":\__"_02_\__",\__"_timer_second_\__":\__"_58_\__"}";
        String direct = "_prefix_\_u0000_" + timerJson + "__\_u0001suffix_";
        assertEquals(timerJson, OplusFluidCapsuleLiveUpdateAdapter.extractJsonFromCallbackBytes(
                direct.getBytes(StandardCharsets.UTF_8)));

        String nestedWrapper = "{\__"_meta_\__":{\__"_id_\__":1},\__"_data_\__":" + timerJson + "}";
        assertEquals(timerJson, OplusFluidCapsuleLiveUpdateAdapter.extractJsonFromCallbackBytes(
                nestedWrapper.getBytes(StandardCharsets.UTF_8)));

        String reversedB64 = new StringBuilder(
                Base64.getEncoder().encodeToString(timerJson.getBytes(StandardCharsets.UTF_8)))
                .reverse().toString();
        String wrapped = _"_header,yyy##" + reversedB64 + _"_xxx[sdk:123]";
        assertEquals(timerJson, OplusFluidCapsuleLiveUpdateAdapter.extractJsonFromCallbackBytes(
                wrapped.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    public void decodeReversedBase64PayloadRecoversJson() {
        String json = "{\__"_timer_minute_\__":\__"_04_\__",\__"_timer_second_\__":\__"_12_\__"}";
        String reversed = new StringBuilder(
                Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8)))
                .reverse().toString();
        assertEquals(json, OplusFluidCapsuleLiveUpdateAdapter.decodeReversedBase64Payload(reversed));
    }
}
