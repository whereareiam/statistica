package me.whereareiam.statistica.common.error;

import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.function.Supplier;

/**
 * Tells a plugin's code from that of others, the way its platform keeps them apart: by class loader
 * where every plugin has one, or by Java module where all share one, as NeoForge's mods do.
 * <p>
 * A class that is neither the plugin's own nor another plugin's belongs to the platform, the JDK or
 * a library, which every plugin calls into.
 */
public interface PluginCode {
	/**
	 * Returns the class loader that defined the plugin's classes and sees those it calls.
	 *
	 * @return the class loader
	 */
	@NotNull ClassLoader loader();

	/**
	 * Tells whether a class is the plugin's own.
	 *
	 * @param type the class
	 * @return whether the plugin brought it
	 */
	boolean owns(@NotNull Class<?> type);

	/**
	 * Tells whether a class belongs to another plugin.
	 *
	 * @param type a class the plugin does not own
	 * @return whether another plugin brought it
	 */
	boolean foreign(@NotNull Class<?> type);

	/**
	 * Describes a plugin of a platform that gives each plugin a class loader of its own, through
	 * which it may also see the classes of others.
	 *
	 * @param plugin  class loader of the plugin
	 * @param plugins returns the main instances of the plugins loaded, this one included; called from
	 *                any thread
	 * @return the plugin's code
	 */
	static @NotNull PluginCode of(@NotNull ClassLoader plugin, @NotNull Supplier<? extends Collection<?>> plugins) {
		return new LoaderCode(plugin, plugins);
	}
}
