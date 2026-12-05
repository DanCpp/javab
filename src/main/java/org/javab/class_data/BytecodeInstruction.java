package org.javab.class_data;

import java.util.Objects;

public record BytecodeInstruction(int offset, Opcode opcode, int operand1, int operand2) {

    public BytecodeInstruction {
        Objects.requireNonNull(opcode, "Opcode cannot be null");
    }

    public BytecodeInstruction(int offset, Opcode opcode) {
        this(offset, opcode, 0, 0);
    }

    public BytecodeInstruction(int offset, Opcode opcode, int operand1) {
        this(offset, opcode, operand1, 0);
    }

    public int branchTarget() {
        if (!opcode.isConditionalBranch() && !opcode.isUnconditionalJump()) {
            throw new IllegalStateException("Instruction is not a branch or jump: " + opcode);
        }
        return offset + operand1;
    }

    @Override
    public String toString() {
        return switch (opcode.getOperandFormat()) {
            case NONE -> offset + ": " + opcode.getMnemonic();
            case BYTE_SIGNED, SHORT_SIGNED, LOCAL_U1 -> offset + ": " + opcode.getMnemonic() + " " + operand1;
            case CP_U1, CP_U2 -> offset + ": " + opcode.getMnemonic() + " #" + operand1;
            case BRANCH_S2, BRANCH_S4 -> offset + ": " + opcode.getMnemonic() + " -> " + branchTarget();
            case IINC -> offset + ": " + opcode.getMnemonic() + " " + operand1 + ", " + operand2;
        };
    }
}
