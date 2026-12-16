package org.javab.parser;

import java.util.ArrayList;
import java.util.List;
import org.javab.class_data.BytecodeInstruction;
import org.javab.class_data.Opcode;

public final class BytecodeDecoder {
    private BytecodeDecoder() {}

    public static List<BytecodeInstruction> decode(byte[] code) {
        List<BytecodeInstruction> instructions = new ArrayList<>();
        int pc = 0;
        while (pc < code.length) {
            int offset = pc;
            int rawOpcode = code[pc++] & 0xFF;
            Opcode opcode = Opcode.fromCode(rawOpcode);
            if (opcode == null) {
                throw new UnsupportedOperationException(
                        String.format("Unsupported bytecode opcode 0x%02X at offset %d", rawOpcode, offset));
            }
            switch (opcode.getOperandFormat()) {
                case NONE -> instructions.add(new BytecodeInstruction(offset, opcode));
                case BYTE_SIGNED -> {
                    requireBytes(code, pc, 1, offset, opcode);
                    int val = code[pc++];
                    instructions.add(new BytecodeInstruction(offset, opcode, val));
                }
                case LOCAL_U1, CP_U1 -> {
                    requireBytes(code, pc, 1, offset, opcode);
                    int val = code[pc++] & 0xFF;
                    instructions.add(new BytecodeInstruction(offset, opcode, val));
                }
                case SHORT_SIGNED, BRANCH_S2 -> {
                    requireBytes(code, pc, 2, offset, opcode);
                    short val = (short) (((code[pc] & 0xFF) << 8) | (code[pc + 1] & 0xFF));
                    pc += 2;
                    instructions.add(new BytecodeInstruction(offset, opcode, val));
                }
                case CP_U2 -> {
                    requireBytes(code, pc, 2, offset, opcode);
                    int val = ((code[pc] & 0xFF) << 8) | (code[pc + 1] & 0xFF);
                    pc += 2;
                    instructions.add(new BytecodeInstruction(offset, opcode, val));
                }
                case BRANCH_S4 -> {
                    requireBytes(code, pc, 4, offset, opcode);
                    int val = ((code[pc] & 0xFF) << 24)
                            | ((code[pc + 1] & 0xFF) << 16)
                            | ((code[pc + 2] & 0xFF) << 8)
                            | (code[pc + 3] & 0xFF);
                    pc += 4;
                    instructions.add(new BytecodeInstruction(offset, opcode, val));
                }
                case IINC -> {
                    requireBytes(code, pc, 2, offset, opcode);
                    int index = code[pc++] & 0xFF;
                    int delta = code[pc++];
                    instructions.add(new BytecodeInstruction(offset, opcode, index, delta));
                }
            }
        }
        return List.copyOf(instructions);
    }

    private static void requireBytes(byte[] code, int pc, int needed, int offset, Opcode opcode) {
        if (pc + needed > code.length) {
            throw new IllegalArgumentException(String.format(
                    "Truncated operand for %s at offset %d (needed %d bytes, got %d)",
                    opcode.getMnemonic(), offset, needed, code.length - pc));
        }
    }
}
