package plc.project;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public final class Analyzer implements Ast.Visitor<Void> {

    public Scope scope;
    private Ast.Method method;

    public Analyzer(Scope parent) {
        scope = new Scope(parent);
        scope.defineFunction("print", "System.out.println", Arrays.asList(Environment.Type.ANY), Environment.Type.NIL, args -> Environment.NIL);
    }

    public Scope getScope() {
        return scope;
    }

    @Override
    public Void visit(Ast.Source ast) {
        ast.getFields().forEach(this::visit);
        ast.getMethods().forEach(this::visit);

        Environment.Function main = scope.lookupFunction("main", 0);
        requireAssignable(Environment.Type.INTEGER, main.getReturnType());
        return null;
    }

    @Override
    public Void visit(Ast.Field ast) {
        if (ast.getValue().isPresent()) {
            visit(ast.getValue().get());
            requireAssignable(Environment.getType(ast.getTypeName()), ast.getValue().get().getType());
        } else if (ast.getConstant()) {
            throw new RuntimeException("Constant field '" + ast.getName() + "' must be initialized.");
        }
        ast.setVariable(scope.defineVariable(ast.getName(), ast.getName(), Environment.getType(ast.getTypeName()), ast.getConstant(), Environment.NIL));
        return null;
    }

    @Override
    public Void visit(Ast.Method ast) {
        List<Environment.Type> parameterTypes = ast.getParameterTypeNames().stream()
                .map(Environment::getType)
                .collect(Collectors.toList());
        Environment.Type returnType = ast.getReturnTypeName().map(Environment::getType).orElse(Environment.Type.NIL);
        ast.setFunction(scope.defineFunction(ast.getName(), ast.getName(), parameterTypes, returnType, args -> Environment.NIL));


        this.method = ast;
        try {
            scope = new Scope(scope);

            for (int i = 0; i < ast.getParameters().size(); i++) {
                scope.defineVariable(ast.getParameters().get(i), ast.getParameters().get(i), parameterTypes.get(i), false, Environment.NIL);
            }
            ast.getStatements().forEach(this::visit);
        } finally {
            scope = scope.getParent();
        }
        this.method = null;
        return null;
    }

    @Override
    public Void visit(Ast.Statement.Expression ast) {
        if (!(ast.getExpression() instanceof Ast.Expression.Function)) {
            throw new RuntimeException("Expression statements must be function calls.");
        }
        visit(ast.getExpression());
        return null;
    }

    @Override
    public Void visit(Ast.Statement.Declaration ast) {
        Environment.Type type;

        if (ast.getTypeName().isPresent()) {
            type = Environment.getType(ast.getTypeName().get());
        } else if (ast.getValue().isPresent()) {
            visit(ast.getValue().get());
            type = ast.getValue().get().getType();
        } else {
            throw new RuntimeException("Declaration for '" + ast.getName() + "' requires a type or an initial value.");
        }

        if (ast.getValue().isPresent()) {
            visit(ast.getValue().get());
            requireAssignable(type, ast.getValue().get().getType());
        }
        ast.setVariable(scope.defineVariable(ast.getName(), ast.getName(), type, false, Environment.NIL));
        return null;
    }

    @Override
    public Void visit(Ast.Statement.Assignment ast) {
        if (!(ast.getReceiver() instanceof Ast.Expression.Access)) {
            throw new RuntimeException("Invalid receiver for assignment. Must be an access expression.");
        }
        visit(ast.getReceiver());
        visit(ast.getValue());
        Ast.Expression.Access receiver = (Ast.Expression.Access) ast.getReceiver();
        if (receiver.getVariable().getConstant()) {
            throw new RuntimeException("Cannot assign to a constant variable '" + receiver.getName() + "'.");
        }
        requireAssignable(receiver.getVariable().getType(), ast.getValue().getType());
        return null;
    }

    @Override
    public Void visit(Ast.Statement.If ast) {
        visit(ast.getCondition());
        requireAssignable(Environment.Type.BOOLEAN, ast.getCondition().getType());
        if (ast.getThenStatements().isEmpty()) {
            throw new RuntimeException("THEN block in IF statement cannot be empty.");
        }
        try {
            scope = new Scope(scope);
            ast.getThenStatements().forEach(this::visit);
        } finally {
            scope = scope.getParent();
        }
        try {
            scope = new Scope(scope);
            ast.getElseStatements().forEach(this::visit);
        } finally {
            scope = scope.getParent();
        }
        return null;
    }

    @Override
    public Void visit(Ast.Statement.For ast) {
        if (ast.getStatements().isEmpty()) {
            throw new RuntimeException("FOR loop body cannot be empty.");
        }
        try {
            scope = new Scope(scope);
            if (ast.getInitialization() != null) {
                visit(ast.getInitialization());
            }
            visit(ast.getCondition());
            requireAssignable(Environment.Type.BOOLEAN, ast.getCondition().getType());
            if (ast.getIncrement() != null) {
                visit(ast.getIncrement());
            }
            ast.getStatements().forEach(this::visit);
        } finally {
            scope = scope.getParent();
        }
        return null;
    }

    @Override
    public Void visit(Ast.Statement.While ast) {
        visit(ast.getCondition());
        requireAssignable(Environment.Type.BOOLEAN, ast.getCondition().getType());
        try {
            scope = new Scope(scope);
            ast.getStatements().forEach(this::visit);
        } finally {
            scope = scope.getParent();
        }
        return null;
    }

    @Override
    public Void visit(Ast.Statement.Return ast) {
        visit(ast.getValue());
        Environment.Type returnType = method.getFunction().getReturnType();
        requireAssignable(returnType, ast.getValue().getType());
        return null;
    }

    @Override
    public Void visit(Ast.Expression.Literal ast) {
        Object literal = ast.getLiteral();
        if (literal == null) {
            ast.setType(Environment.Type.NIL);
        } else if (literal instanceof Boolean) {
            ast.setType(Environment.Type.BOOLEAN);
        } else if (literal instanceof Character) {
            ast.setType(Environment.Type.CHARACTER);
        } else if (literal instanceof String) {
            ast.setType(Environment.Type.STRING);
        } else if (literal instanceof BigInteger) {
            BigInteger value = (BigInteger) literal;
            if (value.bitLength() > 31) {
                throw new RuntimeException("Integer literal " + value + " out of 32-bit signed range.");
            }
            ast.setType(Environment.Type.INTEGER);
        } else if (literal instanceof BigDecimal) {
            BigDecimal value = (BigDecimal) literal;
            if (value.doubleValue() == Double.POSITIVE_INFINITY || value.doubleValue() == Double.NEGATIVE_INFINITY) {
                throw new RuntimeException("Decimal literal " + value + " out of 64-bit float range.");
            }
            ast.setType(Environment.Type.DECIMAL);
        } else {
            throw new AssertionError("Unsupported literal type: " + literal.getClass().getName());
        }
        return null;
    }

    @Override
    public Void visit(Ast.Expression.Group ast) {
        if (!(ast.getExpression() instanceof Ast.Expression.Binary)) {
            throw new RuntimeException("Group expression must contain a binary expression.");
        }
        visit(ast.getExpression());
        ast.setType(ast.getExpression().getType());
        return null;
    }

    @Override
    public Void visit(Ast.Expression.Binary ast) {
        visit(ast.getLeft());
        visit(ast.getRight());
        Environment.Type leftType = ast.getLeft().getType();
        Environment.Type rightType = ast.getRight().getType();
        String op = ast.getOperator();

        switch (op) {
            case "AND": case "OR":
                requireAssignable(Environment.Type.BOOLEAN, leftType);
                requireAssignable(Environment.Type.BOOLEAN, rightType);
                ast.setType(Environment.Type.BOOLEAN);
                break;
            case "<": case "<=": case ">": case ">=": case "==": case "!=":
                requireAssignable(Environment.Type.COMPARABLE, leftType);
                requireAssignable(leftType, rightType);
                ast.setType(Environment.Type.BOOLEAN);
                break;
            case "+":
                if (leftType == Environment.Type.STRING || rightType == Environment.Type.STRING) {
                    ast.setType(Environment.Type.STRING);
                } else if (leftType == Environment.Type.INTEGER || leftType == Environment.Type.DECIMAL) {
                    requireAssignable(leftType, rightType);
                    ast.setType(leftType);
                } else {
                    throw new RuntimeException("Invalid types for addition: " + leftType.getName() + " and " + rightType.getName());
                }
                break;
            case "-": case "*": case "/":
                if (leftType == Environment.Type.INTEGER || leftType == Environment.Type.DECIMAL) {
                    requireAssignable(leftType, rightType);
                    ast.setType(leftType);
                } else {
                    throw new RuntimeException("Invalid types for arithmetic on '" + op + "': " + leftType.getName() + " and " + rightType.getName());
                }
                break;
            default:
                throw new AssertionError("Unsupported binary operator: " + op);
        }
        return null;
    }

    @Override
    public Void visit(Ast.Expression.Access ast) {
        if (ast.getReceiver().isPresent()) {
            visit(ast.getReceiver().get());
            Environment.Type receiverType = ast.getReceiver().get().getType();
            ast.setVariable(receiverType.getField(ast.getName()));
        } else {
            ast.setVariable(scope.lookupVariable(ast.getName()));
        }
        return null;
    }

    @Override
    public Void visit(Ast.Expression.Function ast) {
        ast.getArguments().forEach(this::visit);
        Environment.Function function;
        int argOffset = 0;
        if (ast.getReceiver().isPresent()) {
            visit(ast.getReceiver().get());
            Environment.Type receiverType = ast.getReceiver().get().getType();
            function = receiverType.getFunction(ast.getName(), ast.getArguments().size());
            argOffset = 1;
        } else {
            function = scope.lookupFunction(ast.getName(), ast.getArguments().size());
        }
        if (ast.getArguments().size() != function.getParameterTypes().size() - argOffset) {
            throw new RuntimeException("Mismatched arity for function call '" + ast.getName() + "'.");
        }
        for (int i = 0; i < ast.getArguments().size(); i++) {
            requireAssignable(function.getParameterTypes().get(i + argOffset), ast.getArguments().get(i).getType());
        }
        ast.setFunction(function);
        return null;
    }

    public static void requireAssignable(Environment.Type target, Environment.Type type) {
        if (type.equals(target) || target.equals(Environment.Type.ANY)) {
            return;
        }
        if (target.equals(Environment.Type.COMPARABLE) && (
                type.equals(Environment.Type.INTEGER) || type.equals(Environment.Type.DECIMAL) ||
                        type.equals(Environment.Type.CHARACTER) || type.equals(Environment.Type.STRING))) {
            return;
        }
        throw new RuntimeException("Type mismatch: Cannot assign type " + type.getName() + " to target " + target.getName() + ".");
    }
}