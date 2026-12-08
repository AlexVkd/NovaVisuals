package me.novavisuals;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Друзья и общие метки. Обмен идёт обычными личными сообщениями (/msg). */
public final class Team {
    public record Marker(String owner, int x, int y, int z, String dim, boolean danger, long created) {}

    private record Outgoing(String to, String payload) {}

    public static final Map<String, Marker> markers = new LinkedHashMap<>();
    private static final Set<String> pending = new HashSet<>();
    private static final Set<String> requested = new HashSet<>();
    private static final ArrayDeque<Outgoing> queue = new ArrayDeque<>();
    private static final Map<String, Long> sent = new LinkedHashMap<>();
    private static int sendDelay;
    private static long lastMarker;
    private static long lastNotice;

    public static void register() {
        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, time) ->
                !handle(message.getString(), sender == null ? null : sender.name()));
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) ->
                overlay || !handle(message.getString(), null));
    }

    public static void reset() {
        markers.clear();
        pending.clear();
        requested.clear();
        queue.clear();
        sent.clear();
    }

    public static void say(String text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(Text.literal("§d[Nova] §r" + text), false);
    }

    private static String self() {
        return MinecraftClient.getInstance().getSession().getUsername();
    }

    private static Set<String> online() {
        Set<String> names = new HashSet<>();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getNetworkHandler() != null) {
            for (PlayerListEntry e : mc.getNetworkHandler().getPlayerList()) names.add(e.getProfile().name());
        }
        return names;
    }

    private static String onlineName(String name) {
        return online().stream().filter(n -> n.equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    private static String nonce() {
        String s = "000" + Integer.toString(ThreadLocalRandom.current().nextInt(36 * 36 * 36 * 36), 36);
        return s.substring(s.length() - 4);
    }

    private static void send(String to, String payload) {
        sent.put(payload, System.currentTimeMillis());
        queue.add(new Outgoing(to, payload));
    }

    /** @return true, если это служебное сообщение и его надо спрятать из чата */
    private static boolean handle(String text, String sender) {
        Protocol.Packet packet = Protocol.parse(text);
        if (packet == null) return false;
        // эхо моего же сообщения («Вы -> Друг: ...»)
        if (sent.containsKey(packet.raw()) || self().equalsIgnoreCase(sender)) return true;

        String from = sender != null ? sender : Protocol.senderFromPrefix(text, online(), self());
        if (from == null) return true;
        String key = from.toLowerCase();

        if (packet.type().equals("REQ")) {
            if (Config.isFriend(from)) {
                send(from, Protocol.simple("ACC", nonce()));
                if (requested.remove(key)) say("§a" + from + Lang.t(" теперь в друзьях", " is now your friend"));
            } else if (pending.add(key)) {
                say(from + Lang.t(" хочет в друзья. Принять: §e/nova accept ", " wants to be friends. Accept: §e/nova accept ") + from);
                Notify.push(Lang.t("Заявка от ", "Request from ") + from, Config.rgb());
            }
        } else if (!Config.isFriend(from)) {
            return true;
        } else if (packet.type().equals("ACC")) {
            if (requested.remove(key)) say("§a" + from + Lang.t(" принял заявку", " accepted your request"));
        } else if (packet.isMarker()) {
            if (!Modules.MARKERS.enabled) return true;
            boolean danger = packet.type().equals("D");
            put(new Marker(from, packet.x(), packet.y(), packet.z(), packet.dim(), danger, System.currentTimeMillis()));
            String what = from + (danger ? Lang.t(": опасность ", ": danger ") : Lang.t(": метка ", ": ping "));
            say(what + packet.x() + " " + packet.y() + " " + packet.z());
            Notify.push(what, danger ? 0xFF4040 : Config.rgb());
            if (Modules.MARKERS.flag("sound")) {
                Effects.play(MinecraftClient.getInstance(), "block.note_block.pling", danger ? 0.7f : 1.6f, 0.8f);
            }
        }
        return true;
    }

    private static void put(Marker m) {
        markers.put(m.owner().toLowerCase() + (m.danger() ? ":d" : ":p"), m);
    }

    public static void add(String name) {
        if (!name.matches("[A-Za-z0-9_]{3,16}")) {
            say(Lang.t("§cНеверный ник", "§cInvalid name"));
            return;
        }
        if (name.equalsIgnoreCase(self())) return;
        if (!Config.isFriend(name)) {
            Config.friends.add(name);
            Config.save();
        }
        String online = onlineName(name);
        if (online == null) {
            say(name + Lang.t(" добавлен, но не в сети. Повтори /nova add, когда он зайдёт", " added but offline. Run /nova add again when they join"));
            return;
        }
        requested.add(online.toLowerCase());
        send(online, Protocol.simple("REQ", nonce()));
        say(Lang.t("Заявка отправлена игроку ", "Request sent to ") + online);
    }

    public static void accept(String name) {
        if (!pending.remove(name.toLowerCase())) {
            say(Lang.t("От этого игрока нет заявки", "No request from this player"));
            return;
        }
        if (!Config.isFriend(name)) {
            Config.friends.add(name);
            Config.save();
        }
        send(name, Protocol.simple("ACC", nonce()));
        say("§a" + name + Lang.t(" добавлен в друзья", " added to friends"));
    }

    public static void remove(String name) {
        boolean removed = Config.friends.removeIf(f -> f.equalsIgnoreCase(name));
        markers.values().removeIf(m -> m.owner().equalsIgnoreCase(name));
        Config.save();
        say(removed ? name + Lang.t(" удалён из друзей", " removed") : Lang.t("Такого друга нет", "No such friend"));
    }

    public static void addLookedAt(MinecraftClient mc) {
        if (mc.targetedEntity instanceof PlayerEntity other) add(other.getGameProfile().name());
        else say(Lang.t("Наведи прицел на игрока", "Aim at a player"));
    }

    public static void placeMarker(MinecraftClient mc, boolean danger) {
        long now = System.currentTimeMillis();
        if (now - lastMarker < 2000) return;
        HitResult hit = mc.player.raycast(256, 1.0f, false);
        if (hit.getType() == HitResult.Type.MISS) {
            say(Lang.t("Слишком далеко: наведи прицел на блок", "Too far: aim at a block"));
            return;
        }
        lastMarker = now;
        Vec3d p = hit.getPos();
        int x = (int) Math.floor(p.x), y = (int) Math.floor(p.y), z = (int) Math.floor(p.z);
        String dim = mc.world.getRegistryKey().getValue().toString();
        put(new Marker(self(), x, y, z, dim, danger, now));
        if (Modules.MARKERS.flag("sound")) Effects.play(mc, "block.note_block.pling", danger ? 0.7f : 1.6f, 0.5f);

        // новая метка заменяет ещё не отправленную старую
        queue.removeIf(o -> {
            Protocol.Packet old = Protocol.parse(o.payload());
            return old != null && old.type().equals(danger ? "D" : "P");
        });
        String payload = Protocol.marker(danger, nonce(), x, y, z, dim);
        int count = 0;
        for (String friend : Config.friends) {
            String name = onlineName(friend);
            if (name != null) {
                send(name, payload);
                count++;
            }
        }
        if (count == 0 && now - lastNotice > 30_000) {
            lastNotice = now;
            say(Lang.t("Друзей в сети нет — метку видишь только ты", "No friends online — only you see it"));
        }
    }

    /** Метка на месте смерти: никому не отправляется. */
    public static void deathMarker(MinecraftClient mc) {
        Vec3d p = mc.player.getEntityPos();
        String dim = mc.world.getRegistryKey().getValue().toString();
        String label = Lang.t("Смерть", "Death");
        markers.put("#death", new Marker(label, (int) Math.floor(p.x), (int) Math.floor(p.y),
                (int) Math.floor(p.z), dim, true, System.currentTimeMillis()));
    }

    public static void tick(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        long life = (long) (Modules.MARKERS.num("time") * 1000);
        markers.values().removeIf(m -> now - m.created() > life);
        sent.values().removeIf(t -> now - t > 30_000);
        if (sendDelay > 0) {
            sendDelay--;
        } else if (!queue.isEmpty() && mc.getNetworkHandler() != null) {
            Outgoing o = queue.poll();
            sent.put(o.payload(), now);
            mc.getNetworkHandler().sendChatCommand("msg " + o.to() + " " + o.payload());
            sendDelay = 20; // не чаще раза в секунду, чтобы не кикнуло за спам
        }
    }
}
