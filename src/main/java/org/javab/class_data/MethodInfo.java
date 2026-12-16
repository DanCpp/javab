package org.javab.class_data;

import java.util.List;
import java.util.Objects;

public record MethodInfo(int accessFlags, String name, String descriptor, CodeAttribute code) {

    public MethodInfo {
        Objects.requireNonNull(name, "Method name cannot be null");
        Objects.requireNonNull(descriptor, "Method descriptor cannot be null");
    }

    public boolean isStatic() {
        return AccessFlags.isStatic(accessFlags);
    }

    public boolean hasCode() {
        return code != null;
    }

    public boolean isConstructor() {
        return "<init>".equals(name);
    }

    public DescriptorParser.MethodDescriptor parsedDescriptor() {
        return DescriptorParser.parseMethodDescriptor(descriptor);
    }

    public List<String> parameterTypes() {
        return parsedDescriptor().parameterTypes();
    }

    public String returnType() {
        return parsedDescriptor().returnType();
    }
}
