package me.whereareiam.statistica.common.error;

import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.function.Supplier;

/**
 * The code of a plugin that has a class loader of its own.
 */
@RequiredArgsConstructor
final class LoaderCode implements PluginCode {
	private final @NotNull ClassLoader plugin;
	private final @NotNull Supplier<? extends Collection<?>> plugins;

	@Override
	public @NotNull ClassLoader loader() {
		return plugin;
	}

	@Override
	public boolean owns(@NotNull Class<?> type) {
		return type.getClassLoader() == plugin;
	}

	@Override
	public boolean foreign(@NotNull Class<?> type) {
		ClassLoader loader = type.getClassLoader();
		if (loader == null || loader == plugin) return false;

		return plugins.get().stream().anyMatch(other -> other.getClass().getClassLoader() == loader);
	}
}
