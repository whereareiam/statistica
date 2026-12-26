package me.whereareiam.statistica.platform.neoforge;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import me.whereareiam.statistica.Statistica;
import me.whereareiam.statistica.common.Backend;
import me.whereareiam.statistica.common.ChartNames;
import me.whereareiam.statistica.common.StatisticaBuilder;
import me.whereareiam.statistica.error.ErrorPolicy;
import me.whereareiam.statistica.metric.MetricSet;
import net.neoforged.fml.ModContainer;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Creates the {@link Statistica} of a mod on a dedicated NeoForge server. It sends to FastStats alone,
 * because bStats does not support NeoForge.
 *
 * <pre>{@code
 * public MyMod(ModContainer container) {
 *     Statistica statistica = NeoForgeStatistica.builder(this, container)
 *             .faststats("0123456789abcdef0123456789abcdef")
 *             .metrics(metrics -> metrics.string("storage", () -> storage.name()))
 *             .build();
 *
 *     NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, event -> statistica.start());
 *     NeoForge.EVENT_BUS.addListener(ServerStoppingEvent.class, event -> statistica.stop());
 * }
 * }</pre>
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class NeoForgeStatistica {
	/**
	 * Starts the configuration of a mod's statistics.
	 *
	 * @param mod       the mod's main instance
	 * @param container the mod's container, which NeoForge passes to its constructor
	 * @return a new builder
	 */
	public static @NotNull Builder builder(@NotNull Object mod, @NotNull ModContainer container) {
		return new Builder(Objects.requireNonNull(mod, "mod"), Objects.requireNonNull(container, "container"));
	}

	/**
	 * Configures the statistics of a NeoForge mod.
	 */
	@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
	public static final class Builder extends StatisticaBuilder<Builder> {
		private final @NotNull Object mod;
		private final @NotNull ModContainer container;

		/** Never called: this builder offers no bStats id to set. */
		@Override
		protected @NotNull Backend createBStats(
				int serviceId,
				@NotNull MetricSet metrics,
				@NotNull ChartNames charts
		) {
			throw new UnsupportedOperationException("bStats does not support NeoForge");
		}

		@Override
		protected @NotNull Backend createFastStats(
				@NotNull String token,
				@NotNull MetricSet metrics,
				@NotNull ErrorPolicy errors
		) {
			return NeoForgeFastStats.backend(mod, container, token, metrics, errors);
		}
	}
}
