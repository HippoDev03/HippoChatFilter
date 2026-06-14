package net.mwtw.hippoChatFilter;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.entity.Player;

import java.util.regex.Pattern;

public final class ChatListener implements Listener {
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();
    private static final Pattern WEB_URL_PATTERN =
            Pattern.compile("(?i)\\b(?:https?://|www\\.)\\S+\\b");

    private final FilterManager filterManager;

    public ChatListener(FilterManager filterManager) {
        this.filterManager = filterManager;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        String original = PLAIN.serialize(event.message());
        if (shouldBlockWebUrl(event.getPlayer(), original)) {
            event.setCancelled(true);
            return;
        }
        String filtered = filterManager.filterText(original);
        if (!filtered.equals(original)) {
            event.message(Component.text(filtered));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onLegacyChat(AsyncPlayerChatEvent event) {
        String original = event.getMessage();
        if (shouldBlockWebUrl(event.getPlayer(), original)) {
            event.setCancelled(true);
            return;
        }
        String filtered = filterManager.filterText(original);
        if (!filtered.equals(original)) {
            event.setMessage(filtered);
        }
    }

    private boolean shouldBlockWebUrl(Player player, String message) {
        if (!filterManager.isWebUrlBlockEnabled()) {
            return false;
        }
        String bypassPermission = filterManager.getWebUrlBypassPermission();
        if (bypassPermission != null && !bypassPermission.isBlank() && player.hasPermission(bypassPermission)) {
            return false;
        }
        return WEB_URL_PATTERN.matcher(message).find();
    }
}
