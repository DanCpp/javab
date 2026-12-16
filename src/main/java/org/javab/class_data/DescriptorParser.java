package org.javab.class_data;

import java.util.ArrayList;
import java.util.List;

public final class DescriptorParser {
    private DescriptorParser() {}

    public record MethodDescriptor(List<String> parameterTypes, String returnType) {}

    public static MethodDescriptor parseMethodDescriptor(String descriptor) {
        if (descriptor == null || !descriptor.startsWith("(")) {
            throw new IllegalArgumentException("Invalid method descriptor: " + descriptor);
        }
        List<String> params = new ArrayList<>();
        int idx = 1;
        while (idx < descriptor.length() && descriptor.charAt(idx) != ')') {
            int next = nextTypeEnd(descriptor, idx);
            params.add(descriptor.substring(idx, next));
            idx = next;
        }
        if (idx >= descriptor.length() || descriptor.charAt(idx) != ')') {
            throw new IllegalArgumentException("Missing ')' in method descriptor: " + descriptor);
        }
        String returnType = descriptor.substring(idx + 1);
        if (returnType.isEmpty() || nextTypeEnd(returnType, 0) != returnType.length()) {
            throw new IllegalArgumentException("Invalid return type in method descriptor: " + descriptor);
        }
        return new MethodDescriptor(List.copyOf(params), returnType);
    }

    private static int nextTypeEnd(String s, int start) {
        if (start >= s.length()) {
            throw new IllegalArgumentException("Unexpected end of descriptor: " + s);
        }
        char c = s.charAt(start);
        return switch (c) {
            case 'B', 'C', 'D', 'F', 'I', 'J', 'S', 'Z', 'V' -> start + 1;
            case 'L' -> {
                int semi = s.indexOf(';', start + 1);
                if (semi < 0) {
                    throw new IllegalArgumentException("Unterminated object descriptor: " + s);
                }
                yield semi + 1;
            }
            case '[' -> nextTypeEnd(s, start + 1);
            default -> throw new IllegalArgumentException("Unknown descriptor type char '" + c + "' in: " + s);
        };
    }

    public static String toReadableType(String descriptor) {
        return switch (descriptor) {
            case "V" -> "void";
            case "I" -> "int";
            case "Z" -> "boolean";
            case "B" -> "byte";
            case "C" -> "char";
            case "S" -> "short";
            case "J" -> "long";
            case "F" -> "float";
            case "D" -> "double";
            default -> {
                if (descriptor.startsWith("L") && descriptor.endsWith(";")) {
                    String internal = descriptor.substring(1, descriptor.length() - 1);
                    if (internal.startsWith("java/lang/")) {
                        String rest = internal.substring("java/lang/".length());
                        if (!rest.contains("/")) {
                            yield rest;
                        }
                    }
                    yield internal.replace('/', '.');
                }
                if (descriptor.startsWith("[")) {
                    yield toReadableType(descriptor.substring(1)) + "[]";
                }
                yield descriptor;
            }
        };
    }
}
