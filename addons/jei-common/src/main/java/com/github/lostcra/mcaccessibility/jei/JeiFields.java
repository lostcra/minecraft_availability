package com.github.lostcra.mcaccessibility.jei;

import java.lang.reflect.Field;

final class JeiFields {
    private JeiFields() {}

    static Field field(Class<?> owner, String name) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException error) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    static <T> T get(Field field, Object target) {
        if (field == null || target == null || !field.getDeclaringClass().isInstance(target)) return null;
        try {
            return (T) field.get(target);
        } catch (IllegalAccessException error) {
            throw new IllegalStateException(error);
        }
    }
}
