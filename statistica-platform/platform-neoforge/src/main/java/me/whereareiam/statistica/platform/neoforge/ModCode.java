package me.whereareiam.statistica.platform.neoforge;

import lombok.RequiredArgsConstructor;
import me.whereareiam.statistica.common.error.PluginCode;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * The code of a mod. NeoForge defines all mods, and the game, in one class loader and gives each a Java
 * module of its own, named after the mod's id; a library is a module too, but no mod.
 */
@RequiredArgsConstructor
final class ModCode implements PluginCode {
	/** Mods every other one calls into. */
	private static final Set<String> PLATFORM = Set.of("minecraft", "neoforge");

	private final @NotNull Class<?> mod;

	@Override
	public @NotNull ClassLoader loader() {
		return mod.getClassLoader();
	}

	@Override
	public boolean owns(@NotNull Class<?> type) {
		return type.getModule() == mod.getModule();
	}

	@Override
	public boolean foreign(@NotNull Class<?> type) {
		String module = type.getModule().getName();
		return module != null && !owns(type) && !PLATFORM.contains(module) && ModList.get().isLoaded(module);
	}
}
