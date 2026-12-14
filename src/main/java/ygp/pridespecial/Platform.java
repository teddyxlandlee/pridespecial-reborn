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
        Class<?> mojIdentifier;

        try {
            mojIdentifier = Class.forName("net.minecraft.resources.Identifier");
        } catch (ClassNotFoundException e) {
            throw new IncompatibleClassChangeError("Class not found: " + e);
        }

        try {
            fabricLoader = Class.forName("net.fabricmc.loader.api.FabricLoader");
        } catch (ClassNotFoundException ignore) {
        }

        var lookup = LOOKUP;
        try {
            if (fabricLoader != null) {    // is Fabric
                final Object loaderInstance = lookup.findStatic(fabricLoader, "getInstance", MethodType.methodType(fabricLoader)).invoke();
                CONFIG_DIR = (Path) lookup.findVirtual(fabricLoader, "getConfigDir", MethodType.methodType(Path.class)).invoke(loaderInstance);
            } else {
                Class<?> c = Class.forName("net.neoforged.fml.loading.FMLPaths");
                Object enumPath = lookup.findStaticGetter(c, "CONFIGDIR", c).invoke();
                CONFIG_DIR = (Path) lookup.findVirtual(c, "get", MethodType.methodType(Path.class)).invoke(enumPath);
            }

            IDENTIFIER_TRY_PARSE_FACTORY = lookup.findStatic(mojIdentifier, "tryParse", MethodType.methodType(mojIdentifier, String.class));
        } catch (Throwable t) {
            throw new ExceptionInInitializerError(t);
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
