package org.javab.ssa;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import org.javab.class_data.BytecodeInstruction;
import org.javab.class_data.ClassFile;
import org.javab.class_data.CodeAttribute;
import org.javab.class_data.ConstantPool;
import org.javab.class_data.ConstantPool.MemberRef;
import org.javab.class_data.DescriptorParser;
import org.javab.class_data.MethodInfo;
import org.javab.class_data.Opcode;
import org.javab.ssa.expr.SsaBinaryExpr;
import org.javab.ssa.expr.SsaBinaryExpr.Op;
import org.javab.ssa.expr.SsaConstant;
import org.javab.ssa.expr.SsaExpression;
import org.javab.ssa.expr.SsaFieldAccessExpr;
import org.javab.ssa.expr.SsaInvokeExpr;
import org.javab.ssa.expr.SsaInvokeExpr.InvokeKind;
import org.javab.ssa.expr.SsaNewExpr;
import org.javab.ssa.expr.SsaUnaryExpr;
import org.javab.ssa.expr.SsaVariable;
import org.javab.ssa.stmt.PhiNode;
import org.javab.ssa.stmt.SsaAssignStatement;
import org.javab.ssa.stmt.SsaBranchStatement;
import org.javab.ssa.stmt.SsaFieldStoreStatement;
import org.javab.ssa.stmt.SsaInvokeStatement;
import org.javab.ssa.stmt.SsaJumpStatement;
import org.javab.ssa.stmt.SsaReturnStatement;

public class SsaBuilder {

    public static SsaGraph buildMethod(ClassFile classFile, MethodInfo method) {
        return new SsaBuilder().build(classFile, method);
    }

    public Map<MethodInfo, SsaGraph> buildAll(ClassFile classFile) {
        Objects.requireNonNull(classFile, "ClassFile cannot be null");
        Map<MethodInfo, SsaGraph> result = new LinkedHashMap<>();
        for (MethodInfo method : classFile.methods()) {
            if (method.hasCode()) {
                result.put(method, build(classFile, method));
            }
        }
        return result;
    }

    public SsaGraph build(ClassFile classFile, MethodInfo method) {
        Objects.requireNonNull(classFile, "ClassFile cannot be null");
        Objects.requireNonNull(method, "MethodInfo cannot be null");
        if (!method.hasCode()) {
            throw new IllegalArgumentException("Method has no Code attribute: " + method.name() + method.descriptor());
        }
        return new BuilderSession(classFile, method).build();
    }

    private static final class RawBlock {
        final int startOffset;
        final List<BytecodeInstruction> instructions;
        RawBlock trueTarget;
        RawBlock falseTarget;
        RawBlock fallthrough;
        SsaBasicBlock ssaBlock;
        int entryStackDepth = -1;

        RawBlock(int startOffset, List<BytecodeInstruction> instructions) {
            this.startOffset = startOffset;
            this.instructions = instructions;
        }

        List<RawBlock> successors() {
            if (trueTarget != null) {
                return trueTarget == falseTarget ? List.of(trueTarget) : List.of(trueTarget, falseTarget);
            }
            if (fallthrough != null) {
                return List.of(fallthrough);
            }
            return List.of();
        }
    }

    private static final class BuilderSession {
        private final ConstantPool cp;
        private final MethodInfo method;
        private final CodeAttribute code;
        private final SsaGraph graph = new SsaGraph();

        private final Map<Integer, RawBlock> blockByOffset = new LinkedHashMap<>();
        private final Map<SsaBasicBlock, RawBlock> rawBySsa = new HashMap<>();
        private final Map<SsaBasicBlock, Map<String, SsaExpression>> currentDef = new HashMap<>();
        private final Map<SsaBasicBlock, Map<String, PhiNode>> incompletePhis = new HashMap<>();
        private final Set<SsaBasicBlock> sealedBlocks = new HashSet<>();
        private final Set<SsaBasicBlock> filledBlocks = new HashSet<>();
        private final Map<String, Integer> nextVersion = new HashMap<>();

        private RawBlock firstCodeBlock;
        private int stackDepth;

        BuilderSession(ClassFile classFile, MethodInfo method) {
            this.cp = classFile.constantPool();
            this.method = method;
            this.code = method.code();
        }

        SsaGraph build() {
            List<BytecodeInstruction> instructions = code.instructions();
            if (instructions.isEmpty()) {
                graph.createBlock();
                return graph;
            }

            List<RawBlock> rawBlocks = splitIntoRawBlocks(instructions);
            computeReachableStackDepths();
            materializeSsaCfg(rawBlocks);
            initializeParameters();
            translateBlocksInRpo();
            return graph;
        }

        private List<RawBlock> splitIntoRawBlocks(List<BytecodeInstruction> instructions) {
            Map<Integer, Integer> offsetToIdx = new HashMap<>();
            for (int i = 0; i < instructions.size(); i++) {
                offsetToIdx.put(instructions.get(i).offset(), i);
            }

            Set<Integer> leaders = new TreeSet<>();
            leaders.add(instructions.get(0).offset());

            for (int i = 0; i < instructions.size(); i++) {
                BytecodeInstruction instr = instructions.get(i);
                Opcode op = instr.opcode();
                if (op.isConditionalBranch() || op.isUnconditionalJump()) {
                    int target = instr.branchTarget();
                    if (!offsetToIdx.containsKey(target)) {
                        throw new IllegalArgumentException(
                                "Invalid jump target offset " + target + " at " + instr);
                    }
                    leaders.add(target);
                }
                if (op.isBlockTerminator() && i + 1 < instructions.size()) {
                    leaders.add(instructions.get(i + 1).offset());
                }
            }

            List<Integer> sortedLeaders = new ArrayList<>(leaders);
            List<RawBlock> rawBlocks = new ArrayList<>(sortedLeaders.size());
            for (int b = 0; b < sortedLeaders.size(); b++) {
                int startOffset = sortedLeaders.get(b);
                int startIdx = offsetToIdx.get(startOffset);
                int endIdx = (b + 1 < sortedLeaders.size())
                        ? offsetToIdx.get(sortedLeaders.get(b + 1))
                        : instructions.size();

                RawBlock raw = new RawBlock(startOffset, instructions.subList(startIdx, endIdx));
                rawBlocks.add(raw);
                blockByOffset.put(startOffset, raw);
            }

            firstCodeBlock = rawBlocks.get(0);

            for (int b = 0; b < rawBlocks.size(); b++) {
                RawBlock raw = rawBlocks.get(b);
                BytecodeInstruction last = raw.instructions.get(raw.instructions.size() - 1);
                Opcode op = last.opcode();
                if (op.isUnconditionalJump()) {
                    raw.fallthrough = blockByOffset.get(last.branchTarget());
                } else if (op.isConditionalBranch()) {
                    raw.trueTarget = blockByOffset.get(last.branchTarget());
                    raw.falseTarget = requireFallthroughBlock(rawBlocks, b, last);
                } else if (!op.isReturn()) {
                    raw.fallthrough = requireFallthroughBlock(rawBlocks, b, last);
                }
            }

            return rawBlocks;
        }

        private void materializeSsaCfg(List<RawBlock> rawBlocks) {
            boolean firstBlockTargeted = false;
            for (RawBlock raw : rawBlocks) {
                if (raw.entryStackDepth < 0) {
                    continue;
                }
                for (RawBlock succ : raw.successors()) {
                    if (succ == firstCodeBlock) {
                        firstBlockTargeted = true;
                    }
                }
            }

            SsaBasicBlock dedicatedEntry = firstBlockTargeted ? graph.createBlock() : null;

            for (RawBlock raw : rawBlocks) {
                if (raw.entryStackDepth < 0) {
                    continue; // Skip statically unreachable bytecode blocks
                }
                raw.ssaBlock = graph.createBlock();
                rawBySsa.put(raw.ssaBlock, raw);
            }

            if (dedicatedEntry != null) {
                graph.setEntryBlock(dedicatedEntry);
                graph.addEdge(dedicatedEntry, firstCodeBlock.ssaBlock);
                dedicatedEntry.addStatement(new SsaJumpStatement(firstCodeBlock.ssaBlock));
                filledBlocks.add(dedicatedEntry);
                sealedBlocks.add(dedicatedEntry);
            }

            for (RawBlock raw : rawBlocks) {
                if (raw.ssaBlock == null) {
                    continue;
                }
                for (RawBlock succ : raw.successors()) {
                    graph.addEdge(raw.ssaBlock, succ.ssaBlock);
                }
            }
        }

        private RawBlock requireFallthroughBlock(List<RawBlock> rawBlocks, int index, BytecodeInstruction last) {
            if (index + 1 >= rawBlocks.size()) {
                throw new IllegalStateException("Control falls off end of method after " + last);
            }
            return rawBlocks.get(index + 1);
        }

        private void computeReachableStackDepths() {
            firstCodeBlock.entryStackDepth = 0;
            Deque<RawBlock> worklist = new ArrayDeque<>();
            worklist.add(firstCodeBlock);

            while (!worklist.isEmpty()) {
                RawBlock block = worklist.poll();
                int depth = block.entryStackDepth;
                for (BytecodeInstruction instr : block.instructions) {
                    depth += stackDelta(instr);
                    if (depth < 0) {
                        throw new IllegalStateException("Operand stack underflow at " + instr);
                    }
                }
                for (RawBlock succ : block.successors()) {
                    if (succ.entryStackDepth == -1) {
                        succ.entryStackDepth = depth;
                        worklist.add(succ);
                    } else if (succ.entryStackDepth != depth) {
                        throw new IllegalStateException(
                                "Inconsistent stack depth entering offset " + succ.startOffset
                                        + ": " + succ.entryStackDepth + " vs " + depth);
                    }
                }
            }
        }

        private int stackDelta(BytecodeInstruction instr) {
            Opcode op = instr.opcode();
            return switch (op) {
                case NOP, INEG, IINC, GETFIELD, GOTO, GOTO_W, RETURN -> 0;
                case ACONST_NULL, ICONST_M1, ICONST_0, ICONST_1, ICONST_2, ICONST_3, ICONST_4, ICONST_5,
                     BIPUSH, SIPUSH, LDC, LDC_W,
                     ILOAD, ALOAD, ILOAD_0, ILOAD_1, ILOAD_2, ILOAD_3, ALOAD_0, ALOAD_1, ALOAD_2, ALOAD_3,
                     GETSTATIC, NEW, DUP -> 1;
                case ISTORE, ASTORE, ISTORE_0, ISTORE_1, ISTORE_2, ISTORE_3,
                     ASTORE_0, ASTORE_1, ASTORE_2, ASTORE_3,
                     POP, PUTSTATIC,
                     IADD, ISUB, IMUL, IDIV, IREM,
                     IFEQ, IFNE, IFLT, IFGE, IFGT, IFLE, IFNULL, IFNONNULL,
                     IRETURN, ARETURN -> -1;
                case PUTFIELD,
                     IF_ICMPEQ, IF_ICMPNE, IF_ICMPLT, IF_ICMPGE, IF_ICMPGT, IF_ICMPLE,
                     IF_ACMPEQ, IF_ACMPNE -> -2;
                case INVOKESTATIC, INVOKEVIRTUAL, INVOKESPECIAL -> {
                    MemberRef ref = cp.resolveMemberRef(instr.operand1());
                    DescriptorParser.MethodDescriptor desc = DescriptorParser.parseMethodDescriptor(ref.descriptor());
                    int popped = desc.parameterTypes().size() + (op == Opcode.INVOKESTATIC ? 0 : 1);
                    int pushed = "V".equals(desc.returnType()) ? 0 : 1;
                    yield pushed - popped;
                }
            };
        }

        private void initializeParameters() {
            SsaBasicBlock entry = graph.getEntryBlock();
            int localSlot = 0;
            if (!method.isStatic()) {
                SsaVariable thisVar = newVariable("loc" + localSlot);
                writeVariable("loc" + localSlot, entry, thisVar);
                graph.setThisVariable(thisVar);
                localSlot++;
            }
            for (int i = 0; i < method.parameterTypes().size(); i++) {
                SsaVariable paramVar = newVariable("loc" + localSlot);
                writeVariable("loc" + localSlot, entry, paramVar);
                graph.addParameter(paramVar);
                localSlot++;
            }
        }

        private void translateBlocksInRpo() {
            List<SsaBasicBlock> rpo = graph.getReversePostOrder();
            for (SsaBasicBlock ssaBlock : rpo) {
                RawBlock raw = rawBySsa.get(ssaBlock);
                if (raw == null) {
                    continue;
                }
                if (!sealedBlocks.contains(ssaBlock) && allPredecessorsFilled(ssaBlock)) {
                    sealBlock(ssaBlock);
                }
                translateBlock(raw);
                filledBlocks.add(ssaBlock);
                for (SsaBasicBlock succ : ssaBlock.getSuccessors()) {
                    if (!sealedBlocks.contains(succ) && allPredecessorsFilled(succ)) {
                        sealBlock(succ);
                    }
                }
            }
        }

        private boolean allPredecessorsFilled(SsaBasicBlock block) {
            for (SsaBasicBlock pred : block.getPredecessors()) {
                if (!filledBlocks.contains(pred)) {
                    return false;
                }
            }
            return true;
        }

        private void sealBlock(SsaBasicBlock block) {
            sealedBlocks.add(block);
            Map<String, PhiNode> phis = incompletePhis.remove(block);
            if (phis != null) {
                for (Map.Entry<String, PhiNode> entry : phis.entrySet()) {
                    addPhiOperands(entry.getKey(), entry.getValue(), block);
                }
            }
        }

        private void addPhiOperands(String slot, PhiNode phi, SsaBasicBlock block) {
            for (SsaBasicBlock pred : block.getPredecessors()) {
                phi.addOperand(pred, readVariable(slot, pred));
            }
        }

        private void translateBlock(RawBlock raw) {
            SsaBasicBlock block = raw.ssaBlock;
            this.stackDepth = raw.entryStackDepth;

            for (BytecodeInstruction instr : raw.instructions) {
                translateInstruction(instr, raw);
            }

            BytecodeInstruction last = raw.instructions.get(raw.instructions.size() - 1);
            if (!last.opcode().isBlockTerminator()) {
                block.addStatement(new SsaJumpStatement(raw.fallthrough.ssaBlock));
            }
        }

        private void translateInstruction(BytecodeInstruction instr, RawBlock raw) {
            SsaBasicBlock block = raw.ssaBlock;
            Opcode op = instr.opcode();
            switch (op) {
                case NOP -> {}
                case ACONST_NULL -> push(block, new SsaConstant(null));
                case ICONST_M1 -> push(block, new SsaConstant(-1));
                case ICONST_0 -> push(block, new SsaConstant(0));
                case ICONST_1 -> push(block, new SsaConstant(1));
                case ICONST_2 -> push(block, new SsaConstant(2));
                case ICONST_3 -> push(block, new SsaConstant(3));
                case ICONST_4 -> push(block, new SsaConstant(4));
                case ICONST_5 -> push(block, new SsaConstant(5));
                case BIPUSH, SIPUSH -> push(block, new SsaConstant(instr.operand1()));
                case LDC, LDC_W -> push(block, new SsaConstant(cp.resolveLdcConstant(instr.operand1())));

                case ILOAD, ALOAD -> push(block, readVariable(localSlot(instr.operand1()), block));
                case ILOAD_0, ALOAD_0 -> push(block, readVariable(localSlot(0), block));
                case ILOAD_1, ALOAD_1 -> push(block, readVariable(localSlot(1), block));
                case ILOAD_2, ALOAD_2 -> push(block, readVariable(localSlot(2), block));
                case ILOAD_3, ALOAD_3 -> push(block, readVariable(localSlot(3), block));

                case ISTORE, ASTORE -> storeLocal(instr.operand1(), block);
                case ISTORE_0, ASTORE_0 -> storeLocal(0, block);
                case ISTORE_1, ASTORE_1 -> storeLocal(1, block);
                case ISTORE_2, ASTORE_2 -> storeLocal(2, block);
                case ISTORE_3, ASTORE_3 -> storeLocal(3, block);

                case POP -> pop(block);
                case DUP -> {
                    SsaExpression top = readVariable(stackSlot(stackDepth - 1), block);
                    emitStackAssign(block, top);
                }

                case IADD -> emitBinary(block, Op.ADD);
                case ISUB -> emitBinary(block, Op.SUB);
                case IMUL -> emitBinary(block, Op.MUL);
                case IDIV -> emitBinary(block, Op.DIV);
                case IREM -> emitBinary(block, Op.MOD);
                case INEG -> {
                    SsaExpression val = pop(block);
                    emitStackAssign(block, new SsaUnaryExpr(SsaUnaryExpr.Op.NEG, val));
                }
                case IINC -> {
                    String slot = localSlot(instr.operand1());
                    SsaExpression prev = readVariable(slot, block);
                    SsaVariable target = newVariable(slot);
                    SsaExpression sum = new SsaBinaryExpr(prev, Op.ADD, new SsaConstant(instr.operand2()));
                    block.addStatement(new SsaAssignStatement(target, sum));
                    writeVariable(slot, block, target);
                }

                case IFEQ -> emitZeroBranch(raw, Op.EQ);
                case IFNE -> emitZeroBranch(raw, Op.NE);
                case IFLT -> emitZeroBranch(raw, Op.LT);
                case IFGE -> emitZeroBranch(raw, Op.GE);
                case IFGT -> emitZeroBranch(raw, Op.GT);
                case IFLE -> emitZeroBranch(raw, Op.LE);
                case IFNULL -> emitNullBranch(raw, Op.EQ);
                case IFNONNULL -> emitNullBranch(raw, Op.NE);

                case IF_ICMPEQ, IF_ACMPEQ -> emitCmpBranch(raw, Op.EQ);
                case IF_ICMPNE, IF_ACMPNE -> emitCmpBranch(raw, Op.NE);
                case IF_ICMPLT -> emitCmpBranch(raw, Op.LT);
                case IF_ICMPGE -> emitCmpBranch(raw, Op.GE);
                case IF_ICMPGT -> emitCmpBranch(raw, Op.GT);
                case IF_ICMPLE -> emitCmpBranch(raw, Op.LE);

                case GOTO, GOTO_W -> block.addStatement(new SsaJumpStatement(raw.fallthrough.ssaBlock));

                case RETURN -> block.addStatement(new SsaReturnStatement());
                case IRETURN, ARETURN -> block.addStatement(new SsaReturnStatement(pop(block)));

                case GETSTATIC -> {
                    MemberRef ref = cp.resolveMemberRef(instr.operand1());
                    emitStackAssign(block, new SsaFieldAccessExpr(null, ref.owner(), ref.name(), ref.descriptor()));
                }
                case GETFIELD -> {
                    MemberRef ref = cp.resolveMemberRef(instr.operand1());
                    SsaExpression receiver = pop(block);
                    emitStackAssign(block, new SsaFieldAccessExpr(receiver, ref.owner(), ref.name(), ref.descriptor()));
                }
                case PUTSTATIC -> {
                    MemberRef ref = cp.resolveMemberRef(instr.operand1());
                    SsaExpression value = pop(block);
                    block.addStatement(new SsaFieldStoreStatement(null, ref.owner(), ref.name(), ref.descriptor(), value));
                }
                case PUTFIELD -> {
                    MemberRef ref = cp.resolveMemberRef(instr.operand1());
                    SsaExpression value = pop(block);
                    SsaExpression receiver = pop(block);
                    block.addStatement(new SsaFieldStoreStatement(receiver, ref.owner(), ref.name(), ref.descriptor(), value));
                }
                case NEW -> {
                    String className = cp.getClassName(instr.operand1());
                    emitStackAssign(block, new SsaNewExpr(className));
                }
                case INVOKESTATIC -> emitInvoke(instr, block, InvokeKind.STATIC);
                case INVOKEVIRTUAL -> emitInvoke(instr, block, InvokeKind.VIRTUAL);
                case INVOKESPECIAL -> emitInvoke(instr, block, InvokeKind.SPECIAL);
            }
        }

        private void emitInvoke(BytecodeInstruction instr, SsaBasicBlock block, InvokeKind kind) {
            MemberRef ref = cp.resolveMemberRef(instr.operand1());
            DescriptorParser.MethodDescriptor desc = DescriptorParser.parseMethodDescriptor(ref.descriptor());
            int argCount = desc.parameterTypes().size();
            List<SsaExpression> args = new ArrayList<>(argCount);
            for (int i = 0; i < argCount; i++) {
                args.add(pop(block));
            }
            Collections.reverse(args);
            SsaExpression receiver = (kind == InvokeKind.STATIC) ? null : pop(block);
            SsaInvokeExpr invoke = new SsaInvokeExpr(kind, ref.owner(), ref.name(), ref.descriptor(), receiver, args);
            if ("V".equals(desc.returnType())) {
                block.addStatement(new SsaInvokeStatement(invoke));
            } else {
                emitStackAssign(block, invoke);
            }
        }

        private void storeLocal(int index, SsaBasicBlock block) {
            SsaExpression val = pop(block);
            String slot = localSlot(index);
            SsaVariable target = newVariable(slot);
            block.addStatement(new SsaAssignStatement(target, val));
            writeVariable(slot, block, target);
        }

        private void emitBinary(SsaBasicBlock block, Op op) {
            SsaExpression right = pop(block);
            SsaExpression left = pop(block);
            emitStackAssign(block, new SsaBinaryExpr(left, op, right));
        }

        private void emitZeroBranch(RawBlock raw, Op op) {
            SsaExpression val = pop(raw.ssaBlock);
            emitBranch(raw, new SsaBinaryExpr(val, op, new SsaConstant(0)));
        }

        private void emitNullBranch(RawBlock raw, Op op) {
            SsaExpression val = pop(raw.ssaBlock);
            emitBranch(raw, new SsaBinaryExpr(val, op, new SsaConstant(null)));
        }

        private void emitCmpBranch(RawBlock raw, Op op) {
            SsaExpression right = pop(raw.ssaBlock);
            SsaExpression left = pop(raw.ssaBlock);
            emitBranch(raw, new SsaBinaryExpr(left, op, right));
        }

        private void emitBranch(RawBlock raw, SsaExpression condition) {
            raw.ssaBlock.addStatement(new SsaBranchStatement(
                    condition, raw.trueTarget.ssaBlock, raw.falseTarget.ssaBlock));
        }

        private void emitStackAssign(SsaBasicBlock block, SsaExpression expr) {
            String slot = stackSlot(stackDepth);
            SsaVariable temp = newVariable(slot);
            block.addStatement(new SsaAssignStatement(temp, expr));
            push(block, temp);
        }

        private void push(SsaBasicBlock block, SsaExpression expr) {
            writeVariable(stackSlot(stackDepth), block, expr);
            stackDepth++;
        }

        private SsaExpression pop(SsaBasicBlock block) {
            stackDepth--;
            if (stackDepth < 0) {
                throw new IllegalStateException("Operand stack underflow in block #" + block.getId());
            }
            return readVariable(stackSlot(stackDepth), block);
        }

        private SsaExpression readVariable(String slot, SsaBasicBlock block) {
            SsaExpression def = currentDef.getOrDefault(block, Map.of()).get(slot);
            if (def != null) {
                return def;
            }
            return readVariableRecursive(slot, block);
        }

        private SsaExpression readVariableRecursive(String slot, SsaBasicBlock block) {
            SsaExpression val;
            if (!sealedBlocks.contains(block)) {
                PhiNode phi = new PhiNode(newVariable(slot));
                block.addPhi(phi);
                incompletePhis.computeIfAbsent(block, k -> new LinkedHashMap<>()).put(slot, phi);
                val = phi.getTarget();
            } else if (block.getPredecessors().size() == 1) {
                val = readVariable(slot, block.getPredecessors().get(0));
            } else if (block.getPredecessors().isEmpty()) {
                val = newVariable(slot);
            } else {
                PhiNode phi = new PhiNode(newVariable(slot));
                block.addPhi(phi);
                writeVariable(slot, block, phi.getTarget());
                addPhiOperands(slot, phi, block);
                val = phi.getTarget();
            }
            writeVariable(slot, block, val);
            return val;
        }

        private void writeVariable(String slot, SsaBasicBlock block, SsaExpression value) {
            currentDef.computeIfAbsent(block, k -> new HashMap<>()).put(slot, value);
        }

        private SsaVariable newVariable(String slot) {
            int version = nextVersion.getOrDefault(slot, 0);
            nextVersion.put(slot, version + 1);
            return new SsaVariable(slot, version);
        }

        private static String localSlot(int index) {
            return "loc" + index;
        }

        private static String stackSlot(int depth) {
            return "stk" + depth;
        }
    }
}
