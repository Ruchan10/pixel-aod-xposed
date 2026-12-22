package dev.codex.pixelaod;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelPeekAvatarPolicyTest {
    @Test
    public void groupConversationPrefersShortcutThenLargeIconAndNeverSender() {
        assertEquals(
                Arrays.asList(
                        PixelPeekAvatarPolicy.AvatarSource.SHORTCUT_ICON,
                        PixelPeekAvatarPolicy.AvatarSource.LARGE_ICON),
                PixelPeekAvatarPolicy.resolutionOrder(true, true, true));
        assertEquals(
                Collections.singletonList(PixelPeekAvatarPolicy.AvatarSource.LARGE_ICON),
                PixelPeekAvatarPolicy.resolutionOrder(false, true, true));
    }

    @Test
    public void oneToOneMessagingPrefersShortcutThenLargeIconThenSender() {
        assertEquals(
                Arrays.asList(
                        PixelPeekAvatarPolicy.AvatarSource.SHORTCUT_ICON,
                        PixelPeekAvatarPolicy.AvatarSource.LARGE_ICON,
                        PixelPeekAvatarPolicy.AvatarSource.MESSAGING_SENDER_ICON),
                PixelPeekAvatarPolicy.resolutionOrder(true, true, false));
        assertEquals(
                Arrays.asList(
                        PixelPeekAvatarPolicy.AvatarSource.LARGE_ICON,
                        PixelPeekAvatarPolicy.AvatarSource.MESSAGING_SENDER_ICON),
                PixelPeekAvatarPolicy.resolutionOrder(false, true, false));
    }

    @Test
    public void nonMessagingNotificationIgnoresShortcutIcon() {
        assertEquals(
                Arrays.asList(
                        PixelPeekAvatarPolicy.AvatarSource.LARGE_ICON,
                        PixelPeekAvatarPolicy.AvatarSource.MESSAGING_SENDER_ICON),
                PixelPeekAvatarPolicy.resolutionOrder(true, false, false));
    }

    @Test
    public void messagingAndGroupClassificationMatchesFrameworkSemantics() {
        assertTrue(PixelPeekAvatarPolicy.isMessagingStyle(
                PixelPeekAvatarPolicy.MESSAGING_STYLE_TEMPLATE, false, false));
        assertTrue(PixelPeekAvatarPolicy.isMessagingStyle(null, true, false));
        assertTrue(PixelPeekAvatarPolicy.isMessagingStyle(null, false, true));
        assertFalse(PixelPeekAvatarPolicy.isMessagingStyle(
                "android.app.Notification$BigTextStyle", false, false));

        assertTrue(PixelPeekAvatarPolicy.isGroupConversation(true, true, true, null));
        assertFalse(PixelPeekAvatarPolicy.isGroupConversation(true, true, false, "Group title"));
        assertTrue(PixelPeekAvatarPolicy.isGroupConversation(true, false, false, "Team chat"));
        assertFalse(PixelPeekAvatarPolicy.isGroupConversation(true, false, false, "   "));
        assertFalse(PixelPeekAvatarPolicy.isGroupConversation(false, true, true, "Team chat"));
    }
}
