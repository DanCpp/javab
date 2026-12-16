package org.javab.ast;

import org.javab.ast.blck.AstBlock;
import org.javab.ast.expr.*;
import org.javab.ast.stmt.*;
import org.javab.ssa.SsaBasicBlock;
import org.javab.ssa.SsaGraph;
import org.javab.ssa.expr.*;
import org.javab.ssa.stmt.*;

import java.util.*;

public class SsaToAst {

    private final SsaGraph graph;
    private Map<SsaBasicBlock, Set<SsaBasicBlock>> loops;

    public SsaToAst(SsaGraph graph) {
        this.graph = Objects.requireNonNull(graph, "graph");
    }

    public AstBlock convert() {
        outOfSsa();
        this.loops = new LinkedHashMap<>(graph.findLoops());
        List<AstStatement> statements = new ArrayList<>();
        convertBlock(graph.getEntryBlock(), null, statements);
        return new AstBlock(statements);
    }

    private void outOfSsa() {
        for (SsaBasicBlock block : graph.getBlocks()) {
            List<PhiNode> phis = new ArrayList<>(block.getPhis());
            for (PhiNode phi : phis) {
                for (Map.Entry<SsaBasicBlock, SsaExpression> entry : phi.getOperands().entrySet()) {
                    SsaBasicBlock pred = entry.getKey();
                    SsaExpression val = entry.getValue();
                    pred.insertBeforeTerminator(new SsaAssignStatement(phi.getTarget(), val));
                }
                block.removePhi(phi);
            }
        }
    }

    private void convertBlock(SsaBasicBlock current, SsaBaдsicBlock stopAt, List<AstStatement> out) {
        if (current == null || current.equals(stopAt)) {
            return;
        }

        if (loops.containsKey(current)) {
            convertWhileLoop(current, stopAt, out);
            return;
        }

        emitNonTerminators(current, out);

        Optional<SsaStatement> termOpt = current.getTerminator();
        if (termOpt.isEmpty()) {
            return;
        }
        SsaStatement term = termOpt.get();

        if (term instanceof SsaReturnStatement ret) {
            AstExpression expr = ret.getValue().map(this::convertExpr).orElse(null);
            out.add(new AstReturnStatement(expr));
        } else if (term instanceof SsaJumpStatement jump) {
            convertBlock(jump.getTarget(), stopAt, out);
        } else if (term instanceof SsaBranchStatement branch) {
            AstExpression condition = convertExpr(branch.getCondition());

            List<AstStatement> thenStmts = new ArrayList<>();
            convertBlock(branch.getTrueTarget(), stopAt, thenStmts);

            List<AstStatement> elseStmts = new ArrayList<>();
            convertBlock(branch.getFalseTarget(), stopAt, elseStmts);

            AstBlock thenBlock = new AstBlock(thenStmts);
            AstBlock elseBlock = elseStmts.isEmpty() ? null : new AstBlock(elseStmts);

            out.add(new AstIfStatement(condition, thenBlock, elseBlock));
        }
    }

    private void convertWhileLoop(SsaBasicBlock header, SsaBasicBlock stopAt, List<AstStatement> out) {
        Set<SsaBasicBlock> loopBody = loops.remove(header);

        emitNonTerminators(header, out);

        Optional<SsaStatement> termOpt = header.getTerminator();
        if (termOpt.isEmpty() || !(termOpt.get() instanceof SsaBranchStatement branch)) {
            List<AstStatement> bodyStmts = new ArrayList<>();
            if (!header.getSuccessors().isEmpty()) {
                convertBlock(header.getSuccessors().get(0), header, bodyStmts);
            }
            out.add(new AstWhileStatement(new AstLiteralExpression(true), new AstBlock(bodyStmts)));
            return;
        }

        SsaBasicBlock trueTarget = branch.getTrueTarget();
        SsaBasicBlock falseTarget = branch.getFalseTarget();

        SsaExpression ssaCondition = branch.getCondition();
        SsaBasicBlock bodyStart;
        SsaBasicBlock exitBlock;

        if (loopBody.contains(trueTarget) && !loopBody.contains(falseTarget)) {
            bodyStart = trueTarget;
            exitBlock = falseTarget;
        } else {
            ssaCondition = invertCondition(ssaCondition);
            bodyStart = falseTarget;
            exitBlock = trueTarget;
        }

        List<AstStatement> bodyStmts = new ArrayList<>();
        convertBlock(bodyStart, header, bodyStmts);

        out.add(new AstWhileStatement(convertExpr(ssaCondition), new AstBlock(bodyStmts)));

        convertBlock(exitBlock, stopAt, out);
    }

    private void emitNonTerminators(SsaBasicBlock block, List<AstStatement> out) {
        for (SsaStatement stmt : block.getStatements()) {
            if (stmt.isTerminator()) {
                continue;
            }
            if (stmt instanceof SsaAssignStatement assign) {
                AstVariableExpression target = new AstVariableExpression(assign.getTarget().getName());
                AstExpression value = convertExpr(assign.getValue());

                if (value instanceof AstVariableExpression varExpr
                        && varExpr.getName().equals(target.getName())) {
                    continue;
                }

                AstAssignmentExpression assignExpr = new AstAssignmentExpression(
                        target,
                        AstAssignmentExpression.Operator.ASSIGN,
                        value
                );
                out.add(new AstExpressionStatement(assignExpr));
            }
        }
    }

    private AstExpression convertExpr(SsaExpression expr) {
        if (expr instanceof SsaVariable var) {
            return new AstVariableExpression(var.getName());
        }
        if (expr instanceof SsaConstant constant) {
            return new AstLiteralExpression(constant.getValue());
        }
        if (expr instanceof SsaBinaryExpr bin) {
            return new AstBinaryExpression(
                    convertExpr(bin.getLeft()),
                    convertBinaryOp(bin.getOp()),
                    convertExpr(bin.getRight())
            );
        }
        if (expr instanceof SsaUnaryExpr un) {
            return new AstUnaryExpression(
                    convertUnaryOp(un.getOp()),
                    convertExpr(un.getOperand())
            );
        }
        throw new UnsupportedOperationException("Unsupported SSA expression: " + expr.getClass().getName());
    }

    private AstBinaryExpression.Operator convertBinaryOp(SsaBinaryExpr.Op op) {
        return switch (op) {
            case ADD -> AstBinaryExpression.Operator.ADD;
            case SUB -> AstBinaryExpression.Operator.SUBTRACT;
            case MUL -> AstBinaryExpression.Operator.MULTIPLY;
            case DIV -> AstBinaryExpression.Operator.DIVIDE;
            case MOD -> AstBinaryExpression.Operator.REMAINDER;
            case EQ -> AstBinaryExpression.Operator.EQUAL;
            case NE -> AstBinaryExpression.Operator.NOT_EQUAL;
            case LT -> AstBinaryExpression.Operator.LESS_THAN;
            case LE -> AstBinaryExpression.Operator.LESS_THAN_OR_EQUAL;
            case GT -> AstBinaryExpression.Operator.GREATER_THAN;
            case GE -> AstBinaryExpression.Operator.GREATER_THAN_OR_EQUAL;
            case AND -> AstBinaryExpression.Operator.AND;
            case OR -> AstBinaryExpression.Operator.OR;
        };
    }

    private AstUnaryExpression.Operator convertUnaryOp(SsaUnaryExpr.Op op) {
        return switch (op) {
            case NEG -> AstUnaryExpression.Operator.NEGATE;
            case NOT -> AstUnaryExpression.Operator.NOT;
            case BIT_NOT -> throw new UnsupportedOperationException("BIT_NOT is not supported in AstUnaryExpression");
        };
    }

    private SsaExpression invertCondition(SsaExpression expr) {
        if (expr instanceof SsaBinaryExpr bin) {
            return switch (bin.getOp()) {
                case EQ, NE, LT, LE, GT, GE ->
                        new SsaBinaryExpr(bin.getLeft(), bin.getOp().invert(), bin.getRight());
                default -> new SsaUnaryExpr(SsaUnaryExpr.Op.NOT, expr);
            };
        }
        if (expr instanceof SsaUnaryExpr un && un.getOp() == SsaUnaryExpr.Op.NOT) {
            return un.getOperand();
        }
        return new SsaUnaryExpr(SsaUnaryExpr.Op.NOT, expr);
    }
}
