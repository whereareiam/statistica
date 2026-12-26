package me.whereareiam.statistica.integration.faststats;

import com.sun.net.httpserver.HttpServer;
import dev.faststats.FastStatsContext;
import dev.faststats.SimpleContext;
import dev.faststats.config.SimpleConfig;
import dev.faststats.internal.LoggerFactory;
import dev.faststats.internal.PlatformLoggerFactory;
import me.whereareiam.statistica.common.error.PluginCode;
import me.whereareiam.statistica.error.ErrorContext;
import me.whereareiam.statistica.error.ErrorPolicy;
import me.whereareiam.statistica.metric.Counter;
import me.whereareiam.statistica.metric.MetricSet;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs the backend against FastStats' own submission code and a local server standing in for
 * FastStats, so the test sees exactly what would leave the server.
 */
class FastStatsBackendTest {
	private static final String TOKEN = "0123456789abcdef0123456789abcdef";

	private final Map<String, String> received = new ConcurrentHashMap<>();
	private HttpServer server;

	@TempDir
	Path directory;

	@BeforeEach
	void start() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/", exchange -> {
			try (InputStream body = new GZIPInputStream(exchange.getRequestBody())) {
				String content = new String(body.readAllBytes(), StandardCharsets.UTF_8);
				received.merge(exchange.getRequestURI().getPath(), content, String::concat);
			}
			byte[] response = "{}".getBytes(StandardCharsets.UTF_8);
			exchange.sendResponseHeaders(200, response.length);
			exchange.getResponseBody().write(response);
			exchange.close();
		});
		server.start();

		String url = "http://127.0.0.1:" + server.getAddress().getPort();
		System.setProperty("faststats.metrics-server", url);
		System.setProperty("faststats.error-tracker-server", url);
	}

	@AfterEach
	void stop() {
		server.stop(0);
		System.clearProperty("faststats.metrics-server");
		System.clearProperty("faststats.error-tracker-server");
		System.clearProperty("faststats.first-run");
	}

	@Test
	void sendsMetricsAndErrorsWithoutWhatWasHidden() throws Exception {
		Counter logins = new Counter();
		logins.add(2);
		FastStatsBackend backend = backend(MetricSet.builder()
				.string("storage", () -> "H2")
				.number("logins", logins)
				.build());

		backend.start();
		backend.errors().report(
				new IllegalStateException("Registration of Alice failed", new IllegalArgumentException(
						"arguments:{positional:{0:alice}} for 0b7c2a1e-3f4d-4c5b-9a8e-1f2d3c4b5a69"
				)),
				ErrorContext.builder().attribute("message", "Registration of %s failed").redact("Alice").build()
		);
		backend.stop();

		String metrics = received.get("/v1/collect");
		String errors = received.get("/v1/error");
		assertTrue(metrics.contains("\"storage\":\"H2\""), metrics);
		assertTrue(metrics.contains("\"logins\":2"), metrics);
		assertTrue(errors.contains("Registration of [value hidden] failed"), errors);
		assertTrue(errors.contains("\"message\":\"Registration of %s failed\""), errors);
		assertTrue(errors.contains("[uuid hidden]"), errors);
		assertFalse(errors.toLowerCase().contains("alice"), errors);
		assertFalse(errors.contains("0b7c2a1e"), errors);
	}

	@Test
	void keepsNothingWhenErrorTrackingIsOff() throws Exception {
		writeConfig(true, false);
		FastStatsBackend backend = capturing();

		backend.start();
		backend.errors().report(new IllegalStateException("broken"), ErrorContext.empty());
		boolean capturing = isCapturing(backend);
		backend.stop();

		assertFalse(capturing);
		assertTrue(received.containsKey("/v1/collect"));
		assertFalse(received.containsKey("/v1/error"));
	}

	@Test
	void sendsNoMetricsWithErrorsWhenMetricsAreOff() throws Exception {
		writeConfig(false, true);
		FastStatsBackend backend = backend(MetricSet.builder().string("storage", () -> "H2").build());

		backend.start();
		backend.errors().report(new IllegalStateException("broken"), ErrorContext.empty());
		backend.stop();

		String errors = received.get("/v1/error");
		assertTrue(errors.contains("broken"), errors);
		assertFalse(errors.contains("storage"), errors);
		assertFalse(received.containsKey("/v1/collect"));
	}

	@Test
	void sendsAndKeepsNothingOnTheFirstStart() {
		FastStatsBackend backend = capturing();

		backend.start();
		backend.errors().report(new IllegalStateException("broken"), ErrorContext.empty());
		boolean capturing = isCapturing(backend);
		backend.stop();

		assertTrue(Files.exists(config()));
		assertFalse(capturing);
		assertTrue(received.isEmpty(), received::toString);
	}

	@Test
	void capturesUncaughtErrorsWhileItRuns() throws Exception {
		writeConfig(true, true);
		FastStatsBackend backend = capturing();

		assertFalse(isCapturing(backend));
		backend.start();
		assertTrue(isCapturing(backend));
		backend.stop();
		assertFalse(isCapturing(backend));
	}

	@Test
	void leavesOutUncaughtErrorsOfAnotherPluginInTheSameClassLoader() throws Exception {
		writeConfig(true, true);
		FastStatsBackend backend = new FastStatsBackend(
				MetricSet.empty(), ErrorPolicy.defaults(), new SharedLoaderCode(), this::builder
		);

		backend.start();
		throwUncaught(() -> {
			throw new IllegalStateException("from the plugin");
		});
		throwUncaught(new OtherPlugin());
		backend.stop();

		String errors = received.get("/v1/error");
		assertTrue(errors.contains("from the plugin"), errors);
		assertFalse(errors.contains("from another plugin"), errors);
	}

	private static void throwUncaught(Runnable task) throws InterruptedException {
		Thread thread = new Thread(task);
		thread.start();
		thread.join();
	}

	private FastStatsBackend capturing() {
		return backend(MetricSet.empty(), ErrorPolicy.builder().captureUncaught(true).build());
	}

	private FastStatsBackend backend(MetricSet metrics) throws IOException {
		if (!Files.exists(config())) writeConfig(true, true);

		return backend(metrics, ErrorPolicy.builder().captureUncaught(false).build());
	}

	private FastStatsBackend backend(MetricSet metrics, ErrorPolicy errors) {
		return new FastStatsBackend(metrics, errors, PluginCode.of(getClass().getClassLoader(), List::of), this::builder);
	}

	/**
	 * A FastStats context of a platform that has nothing to add and no scheduler: everything is
	 * sent when it shuts down.
	 */
	private FastStatsContext.Builder builder() {
		LoggerFactory loggers = new PlatformLoggerFactory((level, error, message) -> {
		});
		SimpleConfig config = SimpleConfig.read(config(), loggers);

		return new SimpleContext.Builder("test")
				.loggerFactory(loggers)
				.config(config)
				.projectName("statistica-test")
				.scheduler((task, initialDelay, period, unit) -> () -> {
				})
				.onReady(context -> {
					if (config.preSubmissionStart(loggers)) ((SimpleContext) context).startSubmission();
				})
				.token(TOKEN);
	}

	private static boolean isCapturing(FastStatsBackend backend) {
		return ((FastStatsErrors) backend.errors()).tracker().isContextAttached();
	}

	private void writeConfig(boolean metrics, boolean errors) throws IOException {
		Files.writeString(config(), """
				enabled=true
				submitMetrics=%s
				submitAdditionalMetrics=true
				submitErrors=%s
				serverId=11111111-2222-3333-4444-555555555555
				debug=false
				configVersion=3
				""".formatted(metrics, errors));
	}

	private Path config() {
		return directory.resolve("config.properties");
	}

	/** Another plugin's class, defined by the class loader both share. */
	private static final class OtherPlugin implements Runnable {
		@Override
		public void run() {
			throw new IllegalStateException("from another plugin");
		}
	}

	/** A platform whose plugins share a class loader. */
	private static final class SharedLoaderCode implements PluginCode {
		@Override
		public ClassLoader loader() {
			return FastStatsBackendTest.class.getClassLoader();
		}

		@Override
		public boolean owns(Class<?> type) {
			return type.getName().startsWith(FastStatsBackendTest.class.getName()) && !foreign(type);
		}

		@Override
		public boolean foreign(Class<?> type) {
			return type == OtherPlugin.class;
		}
	}
}
