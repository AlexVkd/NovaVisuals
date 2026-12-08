package me.novavisuals;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;

import java.util.function.Consumer;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public final class Commands {
    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            var root = literal("nova");
            withName(root, "add", Team::add);
            withName(root, "accept", Team::accept);
            withName(root, "remove", Team::remove);
            root.then(literal("list").executes(c -> {
                Team.say(Config.friends.isEmpty() ? Lang.t("Друзей пока нет", "No friends yet")
                        : Lang.t("Друзья: ", "Friends: ") + String.join(", ", Config.friends));
                return 1;
            }));
            root.then(literal("clear").executes(c -> {
                Team.markers.clear();
                Team.say(Lang.t("Метки убраны", "Markers cleared"));
                return 1;
            }));
            dispatcher.register(root);
        });
    }

    private static void withName(com.mojang.brigadier.builder.LiteralArgumentBuilder<
            net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource> root,
                                 String command, Consumer<String> action) {
        root.then(literal(command).then(argument("name", StringArgumentType.word()).executes(c -> {
            action.accept(StringArgumentType.getString(c, "name"));
            return 1;
        })));
    }
}
