package me.aic1x.gladiators.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.ChatColor;

/**
 * Helper for consistent, visually pleasing chat messages.
 */
public final class MessageStyler {
    private static final Component COMPONENT_PREFIX = Component.text("⟡ ", NamedTextColor.DARK_GRAY)
            .append(Component.text("Gladiators", NamedTextColor.GOLD, TextDecoration.BOLD))
            .append(Component.text(" » ", NamedTextColor.DARK_GRAY));
    private static final String LEGACY_PREFIX = ChatColor.DARK_GRAY + "⟡ "
            + ChatColor.GOLD + ChatColor.BOLD.toString() + "Gladiators"
            + ChatColor.DARK_GRAY + " » "
            + ChatColor.RESET;

    private MessageStyler() {
    }

    public static Component prefixed(Component message) {
        return COMPONENT_PREFIX.append(message);
    }

    public static Component prefixed(String message, NamedTextColor color) {
        return prefixed(Component.text(message, color));
    }

    public static String prefixed(String message) {
        return LEGACY_PREFIX + message;
    }

    public static String accent(String label, String value, ChatColor valueColor) {
        return ChatColor.GRAY + label + ChatColor.DARK_GRAY + " » " + valueColor + value;
    }

    public static String sectionTitle(String title) {
        return ChatColor.DARK_GRAY + "—— " + ChatColor.GOLD + ChatColor.BOLD + title + ChatColor.DARK_GRAY + " ——";
    }
}
