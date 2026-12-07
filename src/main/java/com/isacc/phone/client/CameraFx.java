package com.isacc.phone.client;

import java.lang.reflect.Method;
import org.jetbrains.annotations.Nullable;

public final class CameraFx {
    @Nullable
    private static Boolean iris;
    @Nullable
    private static Object irisApi;
    @Nullable
    private static Method irisOn;

    public static boolean usable() {
        return false;
    }

    public static boolean shaderPack() {
        if (iris == null) {
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisApi = api.getMethod("getInstance").invoke(null);
                irisOn = api.getMethod("isShaderPackInUse");
                iris = true;
            } catch (LinkageError | ReflectiveOperationException var2) {
                iris = false;
            }
        }

        if (iris && irisOn != null) {
            try {
                return (Boolean)irisOn.invoke(irisApi);
            } catch (RuntimeException | ReflectiveOperationException var1) {
                return false;
            }
        } else {
            return false;
        }
    }

    public static void process(float partialTick, int filter, boolean portrait, float flash, float lens) {
        // PostChain shader filters are disabled on 1.21.11; Camera automatically falls back cleanly.
    }

    public static void close() {
    }

    public static void reload() {
    }

    private CameraFx() {
    }
}
