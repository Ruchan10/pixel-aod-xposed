package dev.codex.pixelaod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pure resolution policy matching Android's MessagingStyle / ConversationLayout avatar priority.
 *
 * <p>Group conversations prefer the conversation shortcut icon (group photo) over {@code largeIcon}
 * and never impersonate the group using an individual message sender's avatar. One-to-one
 * conversations fall back from shortcut icon to {@code largeIcon} to the latest sender icon.</p>
 */
final class PixelPeekAvatarPolicy {
    static final String MESSAGING_STYLE_TEMPLATE = "android.app.Notification$MessagingStyle";

    enum AvatarSource {
        SHORTCUT_ICON,
        LARGE_ICON,
        MESSAGING_SENDER_ICON
    }

    private PixelPeekAvatarPolicy() {
    }

    static boolean isMessagingStyle(String templateClassName, boolean hasMessagesExtra,
            boolean hasGroupConversationExtra) {
        return MESSAGING_STYLE_TEMPLATE.equals(templateClassName)
                || hasMessagesExtra
                || hasGroupConversationExtra;
    }

    static boolean isGroupConversation(boolean isMessagingStyle, boolean hasGroupConversationExtra,
            boolean groupConversationFlag, CharSequence conversationTitle) {
        if (!isMessagingStyle) {
            return false;
        }
        if (hasGroupConversationExtra) {
            return groupConversationFlag;
        }
        return conversationTitle != null && conversationTitle.toString().trim().length() > 0;
    }

    static List<AvatarSource> resolutionOrder(boolean hasShortcutId, boolean isMessagingStyle,
            boolean isGroupConversation) {
        List<AvatarSource> order = new ArrayList<>(3);
        if (isMessagingStyle && hasShortcutId) {
            order.add(AvatarSource.SHORTCUT_ICON);
        }
        order.add(AvatarSource.LARGE_ICON);
        if (!isGroupConversation) {
            order.add(AvatarSource.MESSAGING_SENDER_ICON);
        }
        return Collections.unmodifiableList(order);
    }
}
