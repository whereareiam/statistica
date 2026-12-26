package me.whereareiam.statistica.platform.bukkit;

import me.whereareiam.statistica.Statistica;
import me.whereareiam.statistica.common.Backend;
import me.whereareiam.statistica.common.ChartNames;
import me.whereareiam.statistica.common.StatisticaBuilder;
import me.whereareiam.statistica.error.ErrorPolicy;
import me.whereareiam.statistica.metric.MetricSet;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Creates the {@link Statistica} of a Bukkit, Spigot, Paper or Folia plugin.
 *
 * <pre>{@code
 * @Override
 * public void onEnable() {
 *     statistica = BukkitStatistica.builder(this)
 *             .bstats(12345)
 *             .faststats("0123456789abcdef0123456789abcdef")
 *             .metrics(metrics -> metrics.string("storage", () -> storage.name()))
 *             .build();
 *     statistica.start();
 * }
 *
 * @Override
 * public void onDisable() {
 *     statistica.stop();
 * }
 * }</pre>
 */
public final class BukkitStatistica {
	private BukkitStatistica() {
	}

	/**
	 * Starts the configuration of a plugin's statistics.
	 *
	 * @param plugin the plugin
	 * @return a new builder
	 */
	public static @NotNull Builder builder(@NotNull Plugin plugin) {
		return new Builder(Objects.requireNonNull(plugin, "plugin"));
	}

	/**
	 * Configures the statistics of a Bukkit plugin.
	 */
	public static final class Builder extends StatisticaBuilder<Builder> {
		private final @NotNull Plugin plugin;

		private Builder(@NotNull Plugin plugin) {
			this.plugin = plugin;
		}

		/**
		 * Sends to bStats. Requires the {@code bstats} capability of this module.
		 *
		 * @param serviceId id of the plugin on bStats
		 * @return this builder
		 * @throws IllegalArgumentException if {@code serviceId} is not positive
		 */
		public @NotNull Builder bstats(int serviceId) {
			return bstatsService(serviceId);
		}

		@Override
		protected @NotNull Backend createBStats(
				int serviceId,
				@NotNull MetricSet metrics,
				@NotNull ChartNames charts
		) {
			return BukkitBStats.backend(plugin, serviceId, metrics, charts);
		}

		@Override
		protected @NotNull Backend createFastStats(
				@NotNull String token,
				@NotNull MetricSet metrics,
				@NotNull ErrorPolicy errors
		) {
			return BukkitFastStats.backend(plugin, token, metrics, errors);
		}
	}
}
