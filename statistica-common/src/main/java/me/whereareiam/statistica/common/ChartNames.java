package me.whereareiam.statistica.common;

import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * The names of a plugin's charts on bStats, which may differ from the ids of its metrics.
 */
public final class ChartNames {
	private final @NotNull Map<String, String> names;

	/**
	 * Creates the names.
	 *
	 * @param names chart names by metric id, for the charts not named after their metric
	 */
	public ChartNames(@NotNull Map<String, String> names) {
		this.names = Map.copyOf(names);
	}

	/**
	 * Returns the chart of a metric.
	 *
	 * @param metricId id of the metric
	 * @return the chart's name, the metric's id unless another was given
	 */
	public @NotNull String of(@NotNull String metricId) {
		return names.getOrDefault(metricId, metricId);
	}
}
