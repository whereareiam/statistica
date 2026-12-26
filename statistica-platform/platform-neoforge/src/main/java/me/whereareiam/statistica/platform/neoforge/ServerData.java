package me.whereareiam.statistica.platform.neoforge;

import com.google.gson.JsonObject;
import dev.faststats.SimpleContext;
import lombok.RequiredArgsConstructor;
import net.minecraft.server.MinecraftServer;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.NotNull;

/**
 * What FastStats sends about every server besides a mod's own metrics, under the names its other
 * platforms use.
 */
@RequiredArgsConstructor
final class ServerData {
	private final @NotNull ModContainer mod;

	void append(@NotNull SimpleContext context, @NotNull JsonObject data) {
		data.addProperty("server_type", "NeoForge");
		data.addProperty("plugin_version", version(mod));
		appendVersion(data, "game_version", "minecraft");
		appendVersion(data, "platform_version", "neoforge");

		MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
		if (server == null) return;

		data.addProperty("online_mode", server.usesAuthentication());
		data.addProperty("player_count", server.getPlayerCount());
	}

	private static void appendVersion(@NotNull JsonObject data, @NotNull String name, @NotNull String modId) {
		ModList.get().getModContainerById(modId).ifPresent(container -> data.addProperty(name, version(container)));
	}

	private static @NotNull String version(@NotNull ModContainer container) {
		return container.getModInfo().getVersion().toString();
	}
}
