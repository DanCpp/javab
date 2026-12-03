package org.javab.class_data;

import java.util.Objects;

public class ConstantPool {

    public sealed interface CpEntry permits
            Utf8, IntValue, FloatValue, LongValue, DoubleValue,
            ClassRef, StringRef, FieldRef, MethodRef, InterfaceMethodRef,
            NameAndType, MethodHandle, MethodType, Dynamic, InvokeDynamic,
            ModuleRef, PackageRef {
    }

    public record Utf8(String value) implements CpEntry {}
    public record IntValue(int value) implements CpEntry {}
    public record FloatValue(float value) implements CpEntry {}
    public record LongValue(long value) implements CpEntry {}
    public record DoubleValue(double value) implements CpEntry {}
    public record ClassRef(int nameIndex) implements CpEntry {}
    public record StringRef(int stringIndex) implements CpEntry {}
    public record FieldRef(int classIndex, int nameAndTypeIndex) implements CpEntry {}
    public record MethodRef(int classIndex, int nameAndTypeIndex) implements CpEntry {}
    public record InterfaceMethodRef(int classIndex, int nameAndTypeIndex) implements CpEntry {}
    public record NameAndType(int nameIndex, int descriptorIndex) implements CpEntry {}
    public record MethodHandle(int referenceKind, int referenceIndex) implements CpEntry {}
    public record MethodType(int descriptorIndex) implements CpEntry {}
    public record Dynamic(int bootstrapMethodAttrIndex, int nameAndTypeIndex) implements CpEntry {}
    public record InvokeDynamic(int bootstrapMethodAttrIndex, int nameAndTypeIndex) implements CpEntry {}
    public record ModuleRef(int nameIndex) implements CpEntry {}
    public record PackageRef(int nameIndex) implements CpEntry {}

    public record MemberRef(String owner, String name, String descriptor) {}

    private final CpEntry[] entries;

    public ConstantPool(CpEntry[] entries) {
        this.entries = Objects.requireNonNull(entries, "Constant pool entries cannot be null").clone();
    }

    public int size() {
        return entries.length;
    }

    public CpEntry get(int index) {
        if (index <= 0 || index >= entries.length) {
            throw new IllegalArgumentException("Constant pool index out of bounds: " + index);
        }
        CpEntry entry = entries[index];
        if (entry == null) {
            throw new IllegalArgumentException("Empty constant pool slot (e.g. after Long/Double): " + index);
        }
        return entry;
    }

    public String getUtf8(int index) {
        CpEntry entry = get(index);
        if (entry instanceof Utf8 utf8) {
            return utf8.value();
        }
        throw new IllegalArgumentException("Expected Utf8 at CP #" + index + ", got " + entry);
    }

    public String getClassName(int classIndex) {
        CpEntry entry = get(classIndex);
        if (entry instanceof ClassRef classRef) {
            return getUtf8(classRef.nameIndex());
        }
        throw new IllegalArgumentException("Expected ClassRef at CP #" + classIndex + ", got " + entry);
    }

    public NameAndType getNameAndType(int index) {
        CpEntry entry = get(index);
        if (entry instanceof NameAndType nat) {
            return nat;
        }
        throw new IllegalArgumentException("Expected NameAndType at CP #" + index + ", got " + entry);
    }

    public MemberRef resolveMemberRef(int index) {
        CpEntry entry = get(index);
        int classIndex;
        int natIndex;
        if (entry instanceof FieldRef fr) {
            classIndex = fr.classIndex();
            natIndex = fr.nameAndTypeIndex();
        } else if (entry instanceof MethodRef mr) {
            classIndex = mr.classIndex();
            natIndex = mr.nameAndTypeIndex();
        } else if (entry instanceof InterfaceMethodRef imr) {
            classIndex = imr.classIndex();
            natIndex = imr.nameAndTypeIndex();
        } else {
            throw new IllegalArgumentException("Expected FieldRef/MethodRef at CP #" + index + ", got " + entry);
        }
        String owner = getClassName(classIndex);
        NameAndType nat = getNameAndType(natIndex);
        return new MemberRef(owner, getUtf8(nat.nameIndex()), getUtf8(nat.descriptorIndex()));
    }

    public Object resolveLdcConstant(int index) {
        CpEntry entry = get(index);
        return switch (entry) {
            case IntValue iv -> iv.value();
            case FloatValue fv -> fv.value();
            case LongValue lv -> lv.value();
            case DoubleValue dv -> dv.value();
            case StringRef sr -> getUtf8(sr.stringIndex());
            case ClassRef cr -> getUtf8(cr.nameIndex());
            default -> throw new UnsupportedOperationException("Unsupported LDC constant pool entry at #" + index + ": " + entry);
        };
    }
}
