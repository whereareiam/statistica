package me.whereareiam.statistica.platform.bukkit;

import dev.faststats.bukkit.FastStatsBukkit;
import me.whereareiam.statistica.common.Backend;
import me.whereareiam.statistica.common.error.PluginCode;
import me.whereareiam.statistica.error.ErrorPolicy;
import me.whereareiam.statistica.integration.faststats.FastStatsBackend;
import me.whereareiam.statistica.metric.MetricSet;
import org.bukkit.Server;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Reaches FastStats' Bukkit library, which is only loaded when a plugin sends to FastStats.
 */
final class BukkitFastStats {
	private BukkitFastStats() {
	}

	static @NotNull Backend backend(
			@NotNull Plugin plugin,
			@NotNull String token,
			@NotNull MetricSet metrics,
			@NotNull ErrorPolicy errors
	) {
		return new FastStatsBackend(
				metrics,
				errors,
				PluginCode.of(plugin.getClass().getClassLoader(), () -> plugins(plugin.getServer())),
				() -> FastStatsBukkit.builder(plugin).token(token)
		);
	}

	private static @NotNull List<Plugin> plugins(@NotNull Server server) {
		return List.of(server.getPluginManager().getPlugins());
	}
}
