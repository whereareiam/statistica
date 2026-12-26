package me.whereareiam.statistica.common.error;

import me.whereareiam.statistica.error.ErrorPolicy;
import org.junit.jupiter.api.Test;

import java.net.ConnectException;
import java.net.URL;
import java.net.URLClassLoader;
import java.sql.SQLException;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ErrorFilterTest {
	private static final PluginCode PLUGIN = PluginCode.of(ErrorFilterTest.class.getClassLoader(), List::of);

	@Test
	void acceptsErrorsThrownByThePlugin() {
		ErrorFilter filter = new ErrorFilter(ErrorPolicy.defaults(), PLUGIN);

		assertTrue(filter.accepts(new IllegalStateException("broken")));
	}

	@Test
	void passesOverPlatformFramesToThePluginsCode() {
		ErrorFilter filter = new ErrorFilter(ErrorPolicy.defaults(), PLUGIN);
		RuntimeException error = new RuntimeException();
		error.setStackTrace(new StackTraceElement[]{
				frame("java.util.Objects"),
				frame(ErrorFilterTest.class.getName())
		});

		assertTrue(filter.owned(error));
	}

	@Test
	void refusesErrorsThrownBySomeoneElsesCode() {
		ErrorFilter filter = new ErrorFilter(ErrorPolicy.defaults(), PLUGIN);
		RuntimeException error = new RuntimeException();
		error.setStackTrace(new StackTraceElement[]{
				frame("com.example.extension.Provider"),
				frame(ErrorFilterTest.class.getName())
		});

		assertFalse(filter.owned(error));
	}

	@Test
	void decidesByTheDeepestCause() {
		ErrorFilter filter = new ErrorFilter(ErrorPolicy.defaults(), PLUGIN);
		RuntimeException cause = new RuntimeException();
		cause.setStackTrace(new StackTraceElement[]{frame("com.example.extension.Provider")});

		assertFalse(filter.owned(new IllegalStateException("wrapped", cause)));
	}

	@Test
	void refusesErrorsWithOnlyPlatformFrames() {
		ErrorFilter filter = new ErrorFilter(ErrorPolicy.defaults(), PLUGIN);
		RuntimeException error = new RuntimeException();
		error.setStackTrace(new StackTraceElement[]{frame("java.lang.Thread")});

		assertFalse(filter.owned(error));
	}

	@Test
	void countsReloadableModulesAsOwners() throws Exception {
		URL classes = ErrorFilterTest.class.getProtectionDomain().getCodeSource().getLocation();
		RuntimeException error = new RuntimeException();
		error.setStackTrace(new StackTraceElement[]{frame(Module.class.getName())});

		try (URLClassLoader plugin = new URLClassLoader(new URL[0], null);
			 URLClassLoader module = new URLClassLoader(new URL[]{classes}, null)) {
			ErrorFilter withModule = new ErrorFilter(ErrorPolicy.builder().owners(() -> List.of(module)).build(), code(plugin));
			ErrorFilter withoutModule = new ErrorFilter(ErrorPolicy.defaults(), code(plugin));

			assertTrue(withModule.owned(error));
			assertFalse(withoutModule.owned(error));
		}
	}

	@Test
	void refusesErrorsOfAnotherPluginItSees() throws Exception {
		URL classes = ErrorFilterTest.class.getProtectionDomain().getCodeSource().getLocation();
		RuntimeException error = new RuntimeException();
		error.setStackTrace(new StackTraceElement[]{frame(Module.class.getName()), frame(PluginMain.class.getName())});

		try (URLClassLoader other = new URLClassLoader(new URL[]{classes}, null);
			 SeeingLoader plugin = new SeeingLoader(classes, other)) {
			Object otherMain = other.loadClass(Module.class.getName()).getDeclaredConstructor().newInstance();

			assertFalse(new ErrorFilter(ErrorPolicy.defaults(), PluginCode.of(plugin, () -> List.of(otherMain))).owned(error));
			assertTrue(new ErrorFilter(ErrorPolicy.defaults(), code(plugin)).owned(error));
		}
	}

	@Test
	void refusesIgnoredTypesAlsoAsCause() {
		ErrorFilter filter = new ErrorFilter(ErrorPolicy.builder().ignore(ConnectException.class).build(), PLUGIN);

		assertFalse(filter.accepts(new SQLException("no connection", new ConnectException("refused"))));
	}

	@Test
	void refusesIgnoredMessages() {
		ErrorPolicy policy = ErrorPolicy.builder().ignore(Pattern.compile("Access denied")).build();
		ErrorFilter filter = new ErrorFilter(policy, PLUGIN);

		assertFalse(filter.accepts(new SQLException("Access denied for user")));
	}

	@Test
	void stopsAtTheLimit() {
		ErrorFilter filter = new ErrorFilter(ErrorPolicy.builder().limit(2).build(), PLUGIN);

		assertTrue(filter.accepts(new IllegalStateException()));
		assertTrue(filter.accepts(new IllegalStateException()));
		assertFalse(filter.accepts(new IllegalStateException()));
	}

	/** A class a separately loaded module, or another plugin, would define. */
	public static final class Module {
		public Module() {
		}
	}

	/** A class of the plugin itself. */
	static final class PluginMain {
	}

	/** Defines the plugin's class itself and finds every other one through another plugin's loader. */
	private static final class SeeingLoader extends URLClassLoader {
		private final ClassLoader other;

		private SeeingLoader(URL classes, ClassLoader other) {
			super(new URL[]{classes}, null);
			this.other = other;
		}

		@Override
		protected Class<?> findClass(String name) throws ClassNotFoundException {
			return name.equals(PluginMain.class.getName()) ? super.findClass(name) : other.loadClass(name);
		}
	}

	private static PluginCode code(ClassLoader plugin) {
		return PluginCode.of(plugin, List::of);
	}

	private static StackTraceElement frame(String className) {
		return new StackTraceElement(className, "run", null, 1);
	}
}
