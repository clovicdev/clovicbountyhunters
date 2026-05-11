package me.clovic.bountyhunter.text;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

public final class TextUtil {
    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final Map<Character, Character> SMALL_CAPS = createSmallCapsMap();

    private TextUtil() {
    }

    public static String colorize(String message) {
        if (message == null || message.isEmpty()) {
            return "";
        }

        Matcher matcher = HEX_PATTERN.matcher(message);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String hex = matcher.group(1);
            StringBuilder replacement = new StringBuilder("§x");
            for (char digit : hex.toCharArray()) {
                replacement.append('§').append(digit);
            }
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(replacement.toString()));
        }
        matcher.appendTail(buffer);
        return ChatColor.translateAlternateColorCodes('&', buffer.toString());
    }

    public static String toSmallCaps(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }

        StringBuilder converted = new StringBuilder(text.length());
        for (int index = 0; index < text.length(); index++) {
            char current = text.charAt(index);
            converted.append(SMALL_CAPS.getOrDefault(Character.toLowerCase(current), current));
        }
        return converted.toString();
    }

    public static String format(String message) {
        return colorize(toSmallCapsPreservingColorCodes(message));
    }

    public static void send(CommandSender sender, String message) {
        sender.sendMessage(format(message));
    }

    public static String stripColor(String message) {
        return ChatColor.stripColor(colorize(message));
    }

    private static String toSmallCapsPreservingColorCodes(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }

        StringBuilder converted = new StringBuilder(text.length());
        for (int index = 0; index < text.length(); index++) {
            char current = text.charAt(index);
            if (current == '&' && index + 1 < text.length()) {
                char next = text.charAt(index + 1);
                if (next == '#' && index + 7 < text.length()) {
                    converted.append(text, index, index + 8);
                    index += 7;
                    continue;
                }
                converted.append(current).append(next);
                index++;
                continue;
            }

            converted.append(SMALL_CAPS.getOrDefault(Character.toLowerCase(current), current));
        }
        return converted.toString();
    }

    private static Map<Character, Character> createSmallCapsMap() {
        Map<Character, Character> map = new HashMap<>();
        map.put('a', 'ᴀ');
        map.put('b', 'ʙ');
        map.put('c', 'ᴄ');
        map.put('d', 'ᴅ');
        map.put('e', 'ᴇ');
        map.put('f', 'ꜰ');
        map.put('g', 'ɢ');
        map.put('h', 'ʜ');
        map.put('i', 'ɪ');
        map.put('j', 'ᴊ');
        map.put('k', 'ᴋ');
        map.put('l', 'ʟ');
        map.put('m', 'ᴍ');
        map.put('n', 'ɴ');
        map.put('o', 'ᴏ');
        map.put('p', 'ᴘ');
        map.put('q', 'ǫ');
        map.put('r', 'ʀ');
        map.put('s', 'ꜱ');
        map.put('t', 'ᴛ');
        map.put('u', 'ᴜ');
        map.put('v', 'ᴠ');
        map.put('w', 'ᴡ');
        map.put('x', 'x');
        map.put('y', 'ʏ');
        map.put('z', 'ᴢ');
        return Collections.unmodifiableMap(map);
    }
}
