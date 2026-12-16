package org.javab.class_data;

public enum Opcode {
    NOP(0x00, "nop", OperandFormat.NONE),
    ACONST_NULL(0x01, "aconst_null", OperandFormat.NONE),
    ICONST_M1(0x02, "iconst_m1", OperandFormat.NONE),
    ICONST_0(0x03, "iconst_0", OperandFormat.NONE),
    ICONST_1(0x04, "iconst_1", OperandFormat.NONE),
    ICONST_2(0x05, "iconst_2", OperandFormat.NONE),
    ICONST_3(0x06, "iconst_3", OperandFormat.NONE),
    ICONST_4(0x07, "iconst_4", OperandFormat.NONE),
    ICONST_5(0x08, "iconst_5", OperandFormat.NONE),

    BIPUSH(0x10, "bipush", OperandFormat.BYTE_SIGNED),
    SIPUSH(0x11, "sipush", OperandFormat.SHORT_SIGNED),
    LDC(0x12, "ldc", OperandFormat.CP_U1),
    LDC_W(0x13, "ldc_w", OperandFormat.CP_U2),

    ILOAD(0x15, "iload", OperandFormat.LOCAL_U1),
    ALOAD(0x19, "aload", OperandFormat.LOCAL_U1),
    ILOAD_0(0x1A, "iload_0", OperandFormat.NONE),
    ILOAD_1(0x1B, "iload_1", OperandFormat.NONE),
    ILOAD_2(0x1C, "iload_2", OperandFormat.NONE),
    ILOAD_3(0x1D, "iload_3", OperandFormat.NONE),
    ALOAD_0(0x2A, "aload_0", OperandFormat.NONE),
    ALOAD_1(0x2B, "aload_1", OperandFormat.NONE),
    ALOAD_2(0x2C, "aload_2", OperandFormat.NONE),
    ALOAD_3(0x2D, "aload_3", OperandFormat.NONE),

    ISTORE(0x36, "istore", OperandFormat.LOCAL_U1),
    ASTORE(0x3A, "astore", OperandFormat.LOCAL_U1),
    ISTORE_0(0x3B, "istore_0", OperandFormat.NONE),
    ISTORE_1(0x3C, "istore_1", OperandFormat.NONE),
    ISTORE_2(0x3D, "istore_2", OperandFormat.NONE),
    ISTORE_3(0x3E, "istore_3", OperandFormat.NONE),
    ASTORE_0(0x4B, "astore_0", OperandFormat.NONE),
    ASTORE_1(0x4C, "astore_1", OperandFormat.NONE),
    ASTORE_2(0x4D, "astore_2", OperandFormat.NONE),
    ASTORE_3(0x4E, "astore_3", OperandFormat.NONE),

    POP(0x57, "pop", OperandFormat.NONE),
    DUP(0x59, "dup", OperandFormat.NONE),

    IADD(0x60, "iadd", OperandFormat.NONE),
    ISUB(0x64, "isub", OperandFormat.NONE),
    IMUL(0x68, "imul", OperandFormat.NONE),
    IDIV(0x6C, "idiv", OperandFormat.NONE),
    IREM(0x70, "irem", OperandFormat.NONE),
    INEG(0x74, "ineg", OperandFormat.NONE),
    IINC(0x84, "iinc", OperandFormat.IINC),

    IFEQ(0x99, "ifeq", OperandFormat.BRANCH_S2),
    IFNE(0x9A, "ifne", OperandFormat.BRANCH_S2),
    IFLT(0x9B, "iflt", OperandFormat.BRANCH_S2),
    IFGE(0x9C, "ifge", OperandFormat.BRANCH_S2),
    IFGT(0x9D, "ifgt", OperandFormat.BRANCH_S2),
    IFLE(0x9E, "ifle", OperandFormat.BRANCH_S2),

    IF_ICMPEQ(0x9F, "if_icmpeq", OperandFormat.BRANCH_S2),
    IF_ICMPNE(0xA0, "if_icmpne", OperandFormat.BRANCH_S2),
    IF_ICMPLT(0xA1, "if_icmplt", OperandFormat.BRANCH_S2),
    IF_ICMPGE(0xA2, "if_icmpge", OperandFormat.BRANCH_S2),
    IF_ICMPGT(0xA3, "if_icmpgt", OperandFormat.BRANCH_S2),
    IF_ICMPLE(0xA4, "if_icmple", OperandFormat.BRANCH_S2),

    IF_ACMPEQ(0xA5, "if_acmpeq", OperandFormat.BRANCH_S2),
    IF_ACMPNE(0xA6, "if_acmpne", OperandFormat.BRANCH_S2),

    GOTO(0xA7, "goto", OperandFormat.BRANCH_S2),

    IRETURN(0xAC, "ireturn", OperandFormat.NONE),
    ARETURN(0xB0, "areturn", OperandFormat.NONE),
    RETURN(0xB1, "return", OperandFormat.NONE),

    GETSTATIC(0xB2, "getstatic", OperandFormat.CP_U2),
    PUTSTATIC(0xB3, "putstatic", OperandFormat.CP_U2),
    GETFIELD(0xB4, "getfield", OperandFormat.CP_U2),
    PUTFIELD(0xB5, "putfield", OperandFormat.CP_U2),
    INVOKEVIRTUAL(0xB6, "invokevirtual", OperandFormat.CP_U2),
    INVOKESPECIAL(0xB7, "invokespecial", OperandFormat.CP_U2),
    INVOKESTATIC(0xB8, "invokestatic", OperandFormat.CP_U2),
    NEW(0xBB, "new", OperandFormat.CP_U2),

    IFNULL(0xC6, "ifnull", OperandFormat.BRANCH_S2),
    IFNONNULL(0xC7, "ifnonnull", OperandFormat.BRANCH_S2),
    GOTO_W(0xC8, "goto_w", OperandFormat.BRANCH_S4);

    public enum OperandFormat {
        NONE,
        BYTE_SIGNED,
        SHORT_SIGNED,
        CP_U1,
        CP_U2,
        LOCAL_U1,
        BRANCH_S2,
        BRANCH_S4,
        IINC
    }

    private static final Opcode[] BY_CODE = new Opcode[256];

    static {
        for (Opcode op : values()) {
            BY_CODE[op.code] = op;
        }
    }

    private final int code;
    private final String mnemonic;
    private final OperandFormat operandFormat;

    Opcode(int code, String mnemonic, OperandFormat operandFormat) {
        this.code = code;
        this.mnemonic = mnemonic;
        this.operandFormat = operandFormat;
    }

    public int getCode() {
        return code;
    }

    public String getMnemonic() {
        return mnemonic;
    }

    public OperandFormat getOperandFormat() {
        return operandFormat;
    }

    public boolean isConditionalBranch() {
        return switch (this) {
            case IFEQ, IFNE, IFLT, IFGE, IFGT, IFLE,
                 IF_ICMPEQ, IF_ICMPNE, IF_ICMPLT, IF_ICMPGE, IF_ICMPGT, IF_ICMPLE,
                 IF_ACMPEQ, IF_ACMPNE, IFNULL, IFNONNULL -> true;
            default -> false;
        };
    }

    public boolean isUnconditionalJump() {
        return this == GOTO || this == GOTO_W;
    }

    public boolean isReturn() {
        return this == RETURN || this == IRETURN || this == ARETURN;
    }

    public boolean isBlockTerminator() {
        return isConditionalBranch() || isUnconditionalJump() || isReturn();
    }

    public static Opcode fromCode(int code) {
        if (code < 0 || code >= 256) {
            return null;
        }
        return BY_CODE[code];
    }
}
