package me.whereareiam.statistica.integration.faststats;

import dev.faststats.Config;
import dev.faststats.FastStatsContext;
import me.whereareiam.statistica.common.Backend;
import me.whereareiam.statistica.common.error.PluginCode;
import me.whereareiam.statistica.error.ErrorPolicy;
import me.whereareiam.statistica.error.ErrorReporter;
import me.whereareiam.statistica.metric.Metric;
import me.whereareiam.statistica.metric.MetricSet;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Sends metrics and errors to FastStats.
 * <p>
 * Each platform prepares its own FastStats context; the platform module hands over its builder with
 * the token set, and this backend adds the metrics and the error tracker. FastStats submits nothing
 * on a server's first start, when it only writes its opt-out file, and nothing a server owner turned
 * off; this backend then keeps no error reports, and error reports carry no metrics while metrics
 * are off.
 */
public final class FastStatsBackend implements Backend {
	/**
	 * System property FastStats sets on a server's first start, for every plugin of the server.
	 */
	private static final String FIRST_RUN = "faststats.first-run";

	private final @NotNull MetricSet metrics;
	private final @NotNull Supplier<FastStatsContext.Builder> builder;
	private final @NotNull FastStatsErrors errors;
	private @Nullable FastStatsContext context;

	/**
	 * Creates the backend.
	 *
	 * @param metrics metrics to send
	 * @param errors  which errors to report
	 * @param plugin  the plugin's code, whose errors are reported
	 * @param builder creates the platform's context builder, with the token set
	 */
	public FastStatsBackend(
			@NotNull MetricSet metrics,
			@NotNull ErrorPolicy errors,
			@NotNull PluginCode plugin,
			@NotNull Supplier<FastStatsContext.Builder> builder
	) {
		this.metrics = metrics;
		this.builder = builder;
		this.errors = new FastStatsErrors(errors, plugin);
	}

	@Override
	public synchronized void start() {
		if (context != null) return;

		FastStatsContext context = create(builder.get());
		context.ready();

		this.context = context;
	}

	@Override
	public synchronized void stop() {
		if (context == null) return;

		errors.deactivate();
		context.shutdown();
		context = null;
	}

	@Override
	public @NotNull ErrorReporter errors() {
		return errors;
	}

	@Override
	public String toString() {
		return "FastStats";
	}

	private @NotNull FastStatsContext create(@NotNull FastStatsContext.Builder builder) {
		FastStatsMetrics mapping = new FastStatsMetrics();

		return builder
				.metrics(factory -> {
					for (Metric<?> metric : metrics.getMetrics())
						factory.addMetric(metric.accept(mapping));

					return factory.onFlush(mapping::flush).create();
				})
				.errorTrackerService(errors.tracker())
				.onReady(context -> activate(context.getConfig(), mapping))
				.build();
	}

	/**
	 * Turns on what the server owner allows. FastStats runs this after the platform's own hook, which
	 * starts the submission or, on the first start, does not.
	 */
	private void activate(@NotNull Config config, @NotNull FastStatsMetrics mapping) {
		if (Boolean.getBoolean(FIRST_RUN)) return;

		if (config.submitMetrics()) mapping.activate();
		if (config.errorTracking()) errors.activate();
	}
}
