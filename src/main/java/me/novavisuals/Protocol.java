package me.novavisuals;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Формат служебных сообщений в личке. Не зависит от Minecraft. */
public final class Protocol {
    public record Packet(String raw, String type, int x, int y, int z, String dim) {
        public boolean isMarker() {
            return type.equals("P") || type.equals("D");
        }
    }

    private static final Pattern PACKET = Pattern.compile(
            "NV1\\|(REQ|ACC|P|D)\\|([a-z0-9]{4})(?:\\|(-?\\d{1,8})\\|(-?\\d{1,5})\\|(-?\\d{1,8})\\|([a-z0-9_.:/-]{1,64}))?\\s*$");
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");

    public static String simple(String type, String nonce) {
        return "NV1|" + type + "|" + nonce;
    }

    public static String marker(boolean danger, String nonce, int x, int y, int z, String dim) {
        return simple(danger ? "D" : "P", nonce) + "|" + x + "|" + y + "|" + z + "|" + dim;
    }

    public static Packet parse(String text) {
        Matcher m = PACKET.matcher(text);
        if (!m.find()) return null;
        boolean marker = m.group(1).equals("P") || m.group(1).equals("D");
        if (marker != (m.group(3) != null)) return null;
        String raw = m.group().trim();
        if (!marker) return new Packet(raw, m.group(1), 0, 0, 0, "");
        return new Packet(raw, m.group(1), Integer.parseInt(m.group(3)), Integer.parseInt(m.group(4)),
                Integer.parseInt(m.group(5)), m.group(6));
    }

    /**
     * Для серверов с плагинами на личку: отправитель определяется по тексту до пакета.
     * Если там не ровно один чужой ник из списка онлайна, сообщение не принимается.
     */
    public static String senderFromPrefix(String text, Set<String> online, String self) {
        int at = text.indexOf("NV1|");
        if (at < 0) return null;
        Set<String> found = new LinkedHashSet<>();
        Matcher m = NAME.matcher(text.substring(0, at));
        while (m.find()) {
            String word = m.group();
            if (!word.equalsIgnoreCase(self) && online.contains(word)) found.add(word);
        }
        return found.size() == 1 ? found.iterator().next() : null;
    }
}
