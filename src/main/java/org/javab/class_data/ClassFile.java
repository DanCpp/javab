package org.javab.class_data;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record ClassFile(
        ClassHeader header,
        ConstantPool constantPool,
        int accessFlags,
        String thisClass,
        String superClass,
        List<String> interfaces,
        List<FieldInfo> fields,
        List<MethodInfo> methods) {

    public ClassFile {
        Objects.requireNonNull(header, "Header cannot be null");
        Objects.requireNonNull(constantPool, "ConstantPool cannot be null");
        Objects.requireNonNull(thisClass, "thisClass cannot be null");
        interfaces = List.copyOf(Objects.requireNonNull(interfaces, "Interfaces cannot be null"));
        fields = List.copyOf(Objects.requireNonNull(fields, "Fields cannot be null"));
        methods = List.copyOf(Objects.requireNonNull(methods, "Methods cannot be null"));
    }

    public String simpleName() {
        int lastSlash = thisClass.lastIndexOf('/');
        return lastSlash >= 0 ? thisClass.substring(lastSlash + 1) : thisClass;
    }

    public Optional<MethodInfo> findMethod(String name, String descriptor) {
        return methods.stream()
                .filter(m -> m.name().equals(name) && m.descriptor().equals(descriptor))
                .findFirst();
    }
}
