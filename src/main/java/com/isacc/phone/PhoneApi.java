package com.isacc.phone;

import java.util.function.BooleanSupplier;

public final class PhoneApi {
    private static volatile BooleanSupplier basicPhone = () -> true;

    public static void basicPhone(BooleanSupplier enabled) {
        basicPhone = enabled;
    }

    public static boolean basicPhoneEnabled() {
        return basicPhone.getAsBoolean();
    }

    private PhoneApi() {
    }
}
