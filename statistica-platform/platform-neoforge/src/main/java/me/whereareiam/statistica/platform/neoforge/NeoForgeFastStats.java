package me.whereareiam.statistica.platform.neoforge;

import dev.faststats.FastStatsContext;
import dev.faststats.SimpleContext;
import dev.faststats.config.SimpleConfig;
import dev.faststats.internal.LoggerFactory;
import dev.faststats.internal.PlatformLoggerFactory;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.statistica.common.Backend;
import me.whereareiam.statistica.error.ErrorPolicy;
import me.whereareiam.statistica.integration.faststats.FastStatsBackend;
import me.whereareiam.statistica.metric.MetricSet;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.loading.FMLPaths;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.nio.file.Path;

/**
 * Reaches FastStats' library, which is only loaded when a mod sends to FastStats.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class NeoForgeFastStats {
	static @NotNull Backend backend(
			@NotNull Object mod,
			@NotNull ModContainer container,
			@NotNull String token,
			@NotNull MetricSet metrics,
			@NotNull ErrorPolicy errors
	) {
		return new FastStatsBackend(metrics, errors, new ModCode(mod.getClass()), () -> context(container).token(token));
	}

	private static @NotNull FastStatsContext.Builder context(@NotNull ModContainer container) {
		LoggerFactory loggers = loggers(org.slf4j.LoggerFactory.getLogger(container.getModId()));
		SimpleConfig config = SimpleConfig.read(config(), loggers);

		return new SimpleContext.Builder("neoforge")
				.loggerFactory(loggers)
				.config(config)
				.projectName(container.getModId())
				.defaultMetrics(new ServerData(container)::append)
				.onReady(context -> {
					if (config.preSubmissionStart(loggers)) ((SimpleContext) context).startSubmission();
				});
	}

	/** The opt-out file FastStats shares between all mods of a server. */
	private static @NotNull Path config() {
		return FMLPaths.CONFIGDIR.get().resolve("faststats").resolve("config.properties");
	}

	private static @NotNull LoggerFactory loggers(@NotNull Logger logger) {
		return new PlatformLoggerFactory((level, error, message) -> {
			switch (level) {
				case INFO -> logger.info(message, error);
				case WARN -> logger.warn(message, error);
				case ERROR -> logger.error(message, error);
			}
		});
	}
}
