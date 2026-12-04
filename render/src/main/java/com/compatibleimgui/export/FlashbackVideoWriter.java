package com.compatibleimgui.export;

import com.compatibleimgui.Reflect;

import java.lang.reflect.Proxy;
import java.util.function.Consumer;

/**
 * Creates a runtime proxy implementing Flashback's {@code VideoWriter}
 * interface without a compile-time Flashback dependency.
 */
public final class FlashbackVideoWriter {

    private FlashbackVideoWriter() {
    }

    public static Object create(Object original) throws ReflectiveOperationException {
        Object settings = Reflect.getDeclared(original, "settings");
        String filename = (String) Reflect.getDeclared(original, "filename");

        PureJavaVideoWriter writer = new PureJavaVideoWriter(settings, filename);
        ClassLoader loader = original.getClass().getClassLoader();
        Class<?> iface = Class.forName("com.moulberry.flashback.exporting.VideoWriter", false, loader);

        return Proxy.newProxyInstance(loader, new Class<?>[]{iface}, (proxy, method, args) -> {
            return switch (method.getName()) {
                case "encode" -> {
                    writer.encode(args[0]);
                    yield null;
                }
                case "finish" -> {
                    writer.finish((Consumer<String>) args[0]);
                    yield null;
                }
                case "close" -> {
                    writer.close();
                    yield null;
                }
                case "equals" -> proxy == args[0];
                case "hashCode" -> System.identityHashCode(proxy);
                case "toString" -> "PureJavaVideoWriter";
                default -> throw new UnsupportedOperationException(method.toString());
            };
        });
    }
}
