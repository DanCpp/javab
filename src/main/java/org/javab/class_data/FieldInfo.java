package org.javab.class_data;

import java.util.Objects;

public record FieldInfo(int accessFlags, String name, String descriptor) {

    public FieldInfo {
        Objects.requireNonNull(name, "Field name cannot be null");
        Objects.requireNonNull(descriptor, "Field descriptor cannot be null");
    }

    public boolean isStatic() {
        return AccessFlags.isStatic(accessFlags);
    }
}
