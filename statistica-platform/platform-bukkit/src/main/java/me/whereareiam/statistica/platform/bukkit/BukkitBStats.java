package me.whereareiam.statistica.platform.bukkit;

import me.whereareiam.statistica.common.Backend;
import me.whereareiam.statistica.common.ChartNames;
import me.whereareiam.statistica.integration.bstats.BStatsBackend;
import me.whereareiam.statistica.metric.MetricSet;
import org.bstats.bukkit.Metrics;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

/**
 * Reaches bStats' Bukkit library, which is only loaded when a plugin sends to bStats.
 */
final class BukkitBStats {
	private BukkitBStats() {
	}

	static @NotNull Backend backend(
			@NotNull Plugin plugin,
			int serviceId,
			@NotNull MetricSet metrics,
			@NotNull ChartNames charts
	) {
		return new BStatsBackend(metrics, charts, () -> {
			Metrics bstats = new Metrics(plugin, serviceId);
			return new BStatsBackend.Connection(bstats::addCustomChart, bstats::shutdown);
		});
	}
}
