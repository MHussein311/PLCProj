package plc.project;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;


public class Interpreter implements Ast.Visitor<Environment.PlcObject> {

    private Scope scope = new Scope(null);

    public Interpreter(Scope parent) {
        scope = new Scope(parent);
        scope.defineFunction("print", 1, args -> {
            System.out.println(args.get(0).getValue());
            return Environment.NIL;
        });
    }

    public Scope getScope() {
        return scope;
    }


    @Override
    public Environment.PlcObject visit(Ast.Source ast) {
        ast.getFields().forEach(this::visit);
        ast.getMethods().forEach(this::visit);
        Environment.Function main = scope.lookupFunction("main", 0);
        return main.invoke(new ArrayList<>());
    }

    @Override
    public Environment.PlcObject visit(Ast.Field ast) {
        Environment.PlcObject value = ast.getValue().isPresent() ?
                visit(ast.getValue().get()) : Environment.NIL;
        scope.defineVariable(ast.getName(), ast.getConstant(), value);
        return Environment.NIL;
    }

    @Override
    public Environment.PlcObject visit(Ast.Method ast) {
        scope.defineFunction(ast.getName(), ast.getParameters().size(), args -> {
            Scope originalScope = scope;
            try {
                scope = new Scope(originalScope);
                for (int i = 0; i < ast.getParameters().size(); i++) {
                    scope.defineVariable(ast.getParameters().get(i), false, args.get(i));
                }
                for (Ast.Statement stmt : ast.getStatements()) {
                    visit(stmt);
                }
            } catch (Return r) {
                return r.value;
            } finally {
                scope = originalScope;
            }
            return Environment.NIL;
        });
        return Environment.NIL;
    }

    @Override
    public Environment.PlcObject visit(Ast.Statement.Expression ast) {
        visit(ast.getExpression());
        return Environment.NIL;
    }

    @Override
    public Environment.PlcObject visit(Ast.Statement.Declaration ast) {
        Environment.PlcObject value = ast.getValue().isPresent() ?
                visit(ast.getValue().get()) : Environment.NIL;
        scope.defineVariable(ast.getName(), false, value);
        return Environment.NIL;
    }

    @Override
    public Environment.PlcObject visit(Ast.Statement.Assignment ast) {
        if (!(ast.getReceiver() instanceof Ast.Expression.Access)) {
            throw new RuntimeException("Invalid receiver for assignment.");
        }
        Ast.Expression.Access receiver = (Ast.Expression.Access) ast.getReceiver();
        Environment.PlcObject value = visit(ast.getValue());
        if (receiver.getReceiver().isPresent()) {
            Environment.PlcObject obj = visit(receiver.getReceiver().get());
            obj.setField(receiver.getName(), value);
        } else {
            scope.lookupVariable(receiver.getName()).setValue(value);
        }
        return Environment.NIL;
    }

    @Override
    public Environment.PlcObject visit(Ast.Statement.If ast) {
        if (requireType(Boolean.class, visit(ast.getCondition()))) {
            try {
                scope = new Scope(scope);
                for (Ast.Statement stmt : ast.getThenStatements()) {
                    visit(stmt);
                }
            } finally {
                scope = scope.getParent();
            }
        } else {
            try {
                scope = new Scope(scope);
                for (Ast.Statement stmt : ast.getElseStatements()) {
                    visit(stmt);
                }
            } finally {
                scope = scope.getParent();
            }
        }
        return Environment.NIL;
    }

    @Override
    public Environment.PlcObject visit(Ast.Statement.For ast) {
        try {
            scope = new Scope(scope);
            if (ast.getInitialization() != null) {
                visit(ast.getInitialization());
            }
            while (requireType(Boolean.class, visit(ast.getCondition()))) {
                for (Ast.Statement stmt : ast.getStatements()) {
                    visit(stmt);
                }
                if (ast.getIncrement() != null) {
                    visit(ast.getIncrement());
                }
            }
        } finally {
            scope = scope.getParent();
        }
        return Environment.NIL;
    }

    @Override
    public Environment.PlcObject visit(Ast.Statement.While ast) {
        while (requireType(Boolean.class, visit(ast.getCondition()))) {
            try {
                scope = new Scope(scope);
                for (Ast.Statement stmt : ast.getStatements()) {
                    visit(stmt);
                }
            } finally {
                scope = scope.getParent();
            }
        }
        return Environment.NIL;
    }

    @Override
    public Environment.PlcObject visit(Ast.Statement.Return ast) {
        throw new Return(visit(ast.getValue()));
    }

    @Override
    public Environment.PlcObject visit(Ast.Expression.Literal ast) {
        if (ast.getLiteral() == null) {
            return Environment.NIL;
        }
        return Environment.create(ast.getLiteral());
    }

    @Override
    public Environment.PlcObject visit(Ast.Expression.Group ast) {
        return visit(ast.getExpression());
    }

    @Override
    public Environment.PlcObject visit(Ast.Expression.Binary ast) {
        switch (ast.getOperator()) {
            case "AND": {
                Environment.PlcObject left = visit(ast.getLeft());
                if (requireType(Boolean.class, left).equals(Boolean.FALSE)) {
                    return Environment.create(false);
                }
                return Environment.create(requireType(Boolean.class, visit(ast.getRight())));
            }
            case "OR": {
                Environment.PlcObject left = visit(ast.getLeft());
                if (requireType(Boolean.class, left).equals(Boolean.TRUE)) {
                    return Environment.create(true);
                }
                return Environment.create(requireType(Boolean.class, visit(ast.getRight())));
            }
            case "<":
            case "<=":
            case ">":
            case ">=": {
                Comparable<Object> left = requireType(Comparable.class, visit(ast.getLeft()));
                Environment.PlcObject rightObj = visit(ast.getRight());
                if (left.getClass() != rightObj.getValue().getClass()) {
                    throw new RuntimeException("Mismatched types for comparison operator " + ast.getOperator());
                }
                int result = left.compareTo(rightObj.getValue());
                switch (ast.getOperator()) {
                    case "<":  return Environment.create(result < 0);
                    case "<=": return Environment.create(result <= 0);
                    case ">":  return Environment.create(result > 0);
                    case ">=": return Environment.create(result >= 0);
                }
            }
            case "==":
            case "!=": {
                Environment.PlcObject left = visit(ast.getLeft());
                Environment.PlcObject right = visit(ast.getRight());
                boolean equals = Objects.equals(left.getValue(), right.getValue());
                return Environment.create(ast.getOperator().equals("==") ? equals : !equals);
            }
            case "+": {
                Environment.PlcObject left = visit(ast.getLeft());
                Environment.PlcObject right = visit(ast.getRight());
                if (left.getValue() instanceof String || right.getValue() instanceof String) {
                    return Environment.create(left.getValue().toString() + right.getValue().toString());
                }
                if (left.getValue() instanceof BigInteger) {
                    return Environment.create(((BigInteger) left.getValue()).add(requireType(BigInteger.class, right)));
                }
                if (left.getValue() instanceof BigDecimal) {
                    return Environment.create(((BigDecimal) left.getValue()).add(requireType(BigDecimal.class, right)));
                }
                throw new RuntimeException("Invalid types for addition.");
            }
            case "-": {
                Environment.PlcObject left = visit(ast.getLeft());
                Environment.PlcObject right = visit(ast.getRight());
                if (left.getValue() instanceof BigInteger) {
                    return Environment.create(((BigInteger) left.getValue()).subtract(requireType(BigInteger.class, right)));
                }
                if (left.getValue() instanceof BigDecimal) {
                    return Environment.create(((BigDecimal) left.getValue()).subtract(requireType(BigDecimal.class, right)));
                }
                throw new RuntimeException("Invalid types for subtraction.");
            }
            case "*": {
                Environment.PlcObject left = visit(ast.getLeft());
                Environment.PlcObject right = visit(ast.getRight());
                if (left.getValue() instanceof BigInteger) {
                    return Environment.create(((BigInteger) left.getValue()).multiply(requireType(BigInteger.class, right)));
                }
                if (left.getValue() instanceof BigDecimal) {
                    return Environment.create(((BigDecimal) left.getValue()).multiply(requireType(BigDecimal.class, right)));
                }
                throw new RuntimeException("Invalid types for multiplication.");
            }
            case "/": {
                Environment.PlcObject left = visit(ast.getLeft());
                Environment.PlcObject right = visit(ast.getRight());
                if (left.getValue() instanceof BigInteger) {
                    BigInteger rightVal = requireType(BigInteger.class, right);
                    if (rightVal.equals(BigInteger.ZERO)) throw new RuntimeException("Division by zero.");
                    return Environment.create(((BigInteger) left.getValue()).divide(rightVal));
                }
                if (left.getValue() instanceof BigDecimal) {
                    BigDecimal rightVal = requireType(BigDecimal.class, right);
                    if (rightVal.compareTo(BigDecimal.ZERO) == 0) throw new RuntimeException("Division by zero.");
                    return Environment.create(((BigDecimal) left.getValue()).divide(rightVal, RoundingMode.HALF_EVEN));
                }
                throw new RuntimeException("Invalid types for division.");
            }
            default:
                throw new RuntimeException("Unsupported binary operator: " + ast.getOperator());
        }
    }

    @Override
    public Environment.PlcObject visit(Ast.Expression.Access ast) {
        if (ast.getReceiver().isPresent()) {
            Environment.PlcObject receiver = visit(ast.getReceiver().get());
            return receiver.getField(ast.getName()).getValue();
        } else {
            return scope.lookupVariable(ast.getName()).getValue();
        }
    }

    @Override
    public Environment.PlcObject visit(Ast.Expression.Function ast) {
        List<Environment.PlcObject> arguments = ast.getArguments().stream()
                .map(this::visit)
                .collect(Collectors.toList());
        if (ast.getReceiver().isPresent()) {
            Environment.PlcObject receiver = visit(ast.getReceiver().get());
            return receiver.callMethod(ast.getName(), arguments);
        } else {
            Environment.Function function = scope.lookupFunction(ast.getName(), ast.getArguments().size());
            return function.invoke(arguments);
        }
    }

    private static <T> T requireType(Class<T> type, Environment.PlcObject object) {
        if (type.isInstance(object.getValue())) {
            return type.cast(object.getValue());
        } else {
            throw new RuntimeException("Expected type " + type.getName() + ", received " + object.getValue().getClass().getName() + ".");
        }
    }

    private static class Return extends RuntimeException {
        private final Environment.PlcObject value;
        private Return(Environment.PlcObject value) { this.value = value; }
    }
}