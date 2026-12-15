package ygp.pridespecial;

import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.file.Path;

final class Platform {
    private Platform() {}

    private static final MethodHandles.Lookup LOOKUP = MethodHandles.lookup();
    private static final Path CONFIG_DIR;
    private static final MethodHandle IDENTIFIER_TRY_PARSE_FACTORY;   // (String, String) -> T

    static {
        Class<?> fabricLoader = null;
        try {
            fabricLoader = Class.forName("net.fabricmc.loader.api.FabricLoader");
        } catch (ClassNotFoundException _) {
        }

        Class<?> mojIdentifier;
        try {
            mojIdentifier = Class.forName("net.minecraft.resources.Identifier");
        } catch (ClassNotFoundException e) {
            throw new IncompatibleClassChangeError("Class not found: " + e);
        }

        final var lookup = LOOKUP;
        final MethodHandle configPathFactory; // ()Path
        try {
            IDENTIFIER_TRY_PARSE_FACTORY = lookup.findStatic(mojIdentifier, "tryParse", MethodType.methodType(mojIdentifier, String.class));

            if (fabricLoader != null) {
                final MethodHandle loaderFactory = lookup.findStatic(
                        fabricLoader, "getInstance", MethodType.methodType(fabricLoader)
                );
                configPathFactory = MethodHandles.filterReturnValue(loaderFactory, lookup.findVirtual(
                        fabricLoader, "getConfigDir", MethodType.methodType(Path.class)
                ));
            } else {
                Class<?> fmlPaths = lookup.findClass("net.neoforged.fml.loading.FMLPaths");
                final MethodHandle enumFactory = lookup.findStaticGetter(fmlPaths, "CONFIGDIR", fmlPaths);
                configPathFactory = MethodHandles.filterReturnValue(enumFactory, lookup.findVirtual(
                        fmlPaths, "get", MethodType.methodType(Path.class)
                ));
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot access platform configDir factory", e);
        }

        try {
            CONFIG_DIR = (Path) configPathFactory.invokeExact();
        } catch (Throwable e) {
            throw new IllegalStateException("Cannot invoke platform configDir factory", e);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> Error sneakyThrow0(Throwable t) throws T {
        throw (T) t;
    }

    static Error sneakyThrow(Throwable t) {
        throw sneakyThrow0(t);
    }

    static Path getConfigDir() {
        return CONFIG_DIR;
    }

    static @Nullable Object tryParseIdentifier(String s) {
        try {
            return IDENTIFIER_TRY_PARSE_FACTORY.invoke(s);
        } catch (Throwable t) {
            throw sneakyThrow(t);
        }
    }

    static Class<?> classOfIdentifier() {
        return IDENTIFIER_TRY_PARSE_FACTORY.type().returnType();
    }
}
