package org.javab.class_data;

import java.util.List;
import java.util.Objects;

public record CodeAttribute(
        int maxStack,
        int maxLocals,
        byte[] code,
        List<BytecodeInstruction> instructions) {

    public CodeAttribute {
        code = Objects.requireNonNull(code, "Code bytes cannot be null").clone();
        instructions = List.copyOf(Objects.requireNonNull(instructions, "Instructions cannot be null"));
    }

    @Override
    public byte[] code() {
        return code.clone();
    }
}
