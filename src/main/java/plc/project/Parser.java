package plc.project;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The parser for the PLC language. This version is updated to handle type
 * annotations in declarations according to the P4: Analyzer specification.
 */
public final class Parser {

    private final TokenStream tokens;

    public Parser(List<Token> tokens) {
        this.tokens = new TokenStream(tokens);
    }

    public Ast.Source parseSource() throws ParseException {
        List<Ast.Field> fields = new ArrayList<>();
        List<Ast.Method> methods = new ArrayList<>();
        while (peek("LET")) {
            fields.add(parseField());
        }
        while (peek("DEF")) {
            methods.add(parseMethod());
        }
        if (hasTokens()) {
            throw new ParseException("Unexpected token at top level. All fields must be declared before methods.", errorIndex());
        }
        return new Ast.Source(fields, methods);
    }

    public Ast.Field parseField() throws ParseException {
        match("LET");
        boolean isConstant = match("CONST");
        if (!peek(Token.Type.IDENTIFIER)) {
            throw new ParseException("Expected identifier for field name.", errorIndex());
        }
        String name = tokens.get(0).getLiteral();
        match(Token.Type.IDENTIFIER);
        if (!match(":")) {
            throw new ParseException("Expected ':' for type annotation in field declaration.", errorIndex());
        }
        if (!peek(Token.Type.IDENTIFIER)) {
            throw new ParseException("Expected type name for field.", errorIndex());
        }
        String typeName = tokens.get(0).getLiteral();
        match(Token.Type.IDENTIFIER);
        Optional<Ast.Expression> value = Optional.empty();
        if (match("=")) {
            value = Optional.of(parseExpression());
        }
        if (!match(";")) {
            throw new ParseException("Expected ';' after field declaration.", errorIndex());
        }
        return new Ast.Field(name, typeName, isConstant, value);
    }

    public Ast.Method parseMethod() throws ParseException {
        match("DEF");
        if (!peek(Token.Type.IDENTIFIER)) {
            throw new ParseException("Expected identifier for method name.", errorIndex());
        }
        String name = tokens.get(0).getLiteral();
        match(Token.Type.IDENTIFIER);
        if (!match("(")) {
            throw new ParseException("Expected '(' after method name.", errorIndex());
        }
        List<String> parameters = new ArrayList<>();
        List<String> parameterTypeNames = new ArrayList<>();
        if (!peek(")")) {
            do {
                if (!peek(Token.Type.IDENTIFIER)) throw new ParseException("Expected parameter name.", errorIndex());
                parameters.add(tokens.get(0).getLiteral());
                match(Token.Type.IDENTIFIER);
                if (!match(":")) throw new ParseException("Expected ':' for parameter type.", errorIndex());
                if (!peek(Token.Type.IDENTIFIER)) throw new ParseException("Expected parameter type name.", errorIndex());
                parameterTypeNames.add(tokens.get(0).getLiteral());
                match(Token.Type.IDENTIFIER);
            } while (match(","));
        }
        if (!match(")")) {
            throw new ParseException("Expected ')' after parameter list.", errorIndex());
        }
        Optional<String> returnTypeName = Optional.empty();
        if (match(":")) {
            if (!peek(Token.Type.IDENTIFIER)) {
                throw new ParseException("Expected return type name.", errorIndex());
            }
            returnTypeName = Optional.of(tokens.get(0).getLiteral());
            match(Token.Type.IDENTIFIER);
        }
        if (!match("DO")) {
            throw new ParseException("Expected 'DO' to begin method body.", errorIndex());
        }
        List<Ast.Statement> statements = new ArrayList<>();
        while (hasTokens() && !peek("END")) {
            statements.add(parseStatement());
        }
        if (!match("END")) {
            throw new ParseException("Expected 'END' to close method body.", errorIndex());
        }
        return new Ast.Method(name, parameters, parameterTypeNames, returnTypeName, statements);
    }

    public Ast.Statement parseStatement() throws ParseException {
        if (peek("LET")) {
            return parseDeclarationStatement();
        } else if (peek("IF")) {
            return parseIfStatement();
        } else if (peek("FOR")) {
            return parseForStatement();
        } else if (peek("WHILE")) {
            return parseWhileStatement();
        } else if (peek("RETURN")) {
            return parseReturnStatement();
        } else {
            Ast.Expression expression = parseExpression();
            if (match("=")) {
                Ast.Expression value = parseExpression();
                if (!match(";")) throw new ParseException("Expected ';' after assignment.", errorIndex());
                return new Ast.Statement.Assignment(expression, value);
            } else {
                if (!match(";")) throw new ParseException("Expected ';' after expression.", errorIndex());
                return new Ast.Statement.Expression(expression);
            }
        }
    }

    public Ast.Statement.Declaration parseDeclarationStatement() throws ParseException {
        match("LET");
        if (!peek(Token.Type.IDENTIFIER)) {
            throw new ParseException("Expected identifier in declaration.", errorIndex());
        }
        String name = tokens.get(0).getLiteral();
        match(Token.Type.IDENTIFIER);
        Optional<String> typeName = Optional.empty();
        if (match(":")) {
            if (!peek(Token.Type.IDENTIFIER)) throw new ParseException("Expected type name in declaration.", errorIndex());
            typeName = Optional.of(tokens.get(0).getLiteral());
            match(Token.Type.IDENTIFIER);
        }
        Optional<Ast.Expression> value = Optional.empty();
        if (match("=")) {
            value = Optional.of(parseExpression());
        }
        if (!match(";")) {
            throw new ParseException("Expected ';' after declaration.", errorIndex());
        }
        return new Ast.Statement.Declaration(name, typeName, value);
    }

    public Ast.Statement.If parseIfStatement() throws ParseException {
        match("IF");
        Ast.Expression condition = parseExpression();
        if (!match("DO")) throw new ParseException("Expected 'DO' after IF condition.", errorIndex());
        List<Ast.Statement> thenStatements = new ArrayList<>();
        while (hasTokens() && !peek("ELSE") && !peek("END")) {
            thenStatements.add(parseStatement());
        }
        List<Ast.Statement> elseStatements = new ArrayList<>();
        if (match("ELSE")) {
            while (hasTokens() && !peek("END")) {
                elseStatements.add(parseStatement());
            }
        }
        if (!match("END")) throw new ParseException("Expected 'END' to close IF statement.", errorIndex());
        return new Ast.Statement.If(condition, thenStatements, elseStatements);
    }

    public Ast.Statement.For parseForStatement() throws ParseException {
        match("FOR");
        if (!match("(")) throw new ParseException("Expected '(' after FOR.", errorIndex());
        Ast.Statement initialization = null;
        if (!peek(";")) {
            Ast.Expression receiver = parseExpression();
            if (!match("=")) throw new ParseException("Expected '=' in FOR loop initializer.", errorIndex());
            Ast.Expression value = parseExpression();
            initialization = new Ast.Statement.Assignment(receiver, value);
        }
        if (!match(";")) throw new ParseException("Expected ';' after FOR loop initializer.", errorIndex());
        Ast.Expression condition = parseExpression();
        if (!match(";")) throw new ParseException("Expected ';' after FOR loop condition.", errorIndex());
        Ast.Statement increment = null;
        if (!peek(")")) {
            Ast.Expression receiver = parseExpression();
            if (!match("=")) throw new ParseException("Expected '=' in FOR loop increment.", errorIndex());
            Ast.Expression value = parseExpression();
            increment = new Ast.Statement.Assignment(receiver, value);
        }
        if (!match(")")) throw new ParseException("Expected ')' after FOR loop clauses.", errorIndex());
        List<Ast.Statement> statements = new ArrayList<>();
        while (hasTokens() && !peek("END")) {
            statements.add(parseStatement());
        }
        if (!match("END")) throw new ParseException("Expected 'END' to close FOR loop.", errorIndex());
        return new Ast.Statement.For(initialization, condition, increment, statements);
    }

    public Ast.Statement.While parseWhileStatement() throws ParseException {
        match("WHILE");
        Ast.Expression condition = parseExpression();
        if (!match("DO")) throw new ParseException("Expected 'DO' after WHILE condition.", errorIndex());
        List<Ast.Statement> statements = new ArrayList<>();
        while (hasTokens() && !peek("END")) {
            statements.add(parseStatement());
        }
        if (!match("END")) throw new ParseException("Expected 'END' to close WHILE loop.", errorIndex());
        return new Ast.Statement.While(condition, statements);
    }

    public Ast.Statement.Return parseReturnStatement() throws ParseException {
        match("RETURN");
        Ast.Expression value = parseExpression();
        if (!match(";")) throw new ParseException("Expected ';' after return value.", errorIndex());
        return new Ast.Statement.Return(value);
    }

    public Ast.Expression parseExpression() throws ParseException { return parseLogicalExpression(); }
    public Ast.Expression parseLogicalExpression() throws ParseException {
        Ast.Expression left = parseComparisonExpression();
        while (peek("AND") || peek("OR")) {
            Token operator = tokens.get(0);
            match(operator.getLiteral());
            Ast.Expression right = parseComparisonExpression();
            left = new Ast.Expression.Binary(operator.getLiteral(), left, right);
        }
        return left;
    }
    public Ast.Expression parseComparisonExpression() throws ParseException {
        Ast.Expression left = parseAdditiveExpression();
        while (peek("<") || peek("<=") || peek(">") || peek(">=") || peek("==") || peek("!=")) {
            Token operator = tokens.get(0);
            match(operator.getLiteral());
            Ast.Expression right = parseAdditiveExpression();
            left = new Ast.Expression.Binary(operator.getLiteral(), left, right);
        }
        return left;
    }
    public Ast.Expression parseAdditiveExpression() throws ParseException {
        Ast.Expression left = parseMultiplicativeExpression();
        while (peek("+") || peek("-")) {
            Token operator = tokens.get(0);
            match(operator.getLiteral());
            Ast.Expression right = parseMultiplicativeExpression();
            left = new Ast.Expression.Binary(operator.getLiteral(), left, right);
        }
        return left;
    }
    public Ast.Expression parseMultiplicativeExpression() throws ParseException {
        Ast.Expression left = parseSecondaryExpression();
        while (peek("*") || peek("/")) {
            Token operator = tokens.get(0);
            match(operator.getLiteral());
            Ast.Expression right = parseSecondaryExpression();
            left = new Ast.Expression.Binary(operator.getLiteral(), left, right);
        }
        return left;
    }
    public Ast.Expression parseSecondaryExpression() throws ParseException {
        Ast.Expression receiver = parsePrimaryExpression();
        while (match(".")) {
            if (!peek(Token.Type.IDENTIFIER)) throw new ParseException("Expected identifier.", errorIndex());
            Token name = tokens.get(0);
            match(Token.Type.IDENTIFIER);
            if (match("(")) {
                List<Ast.Expression> args = new ArrayList<>();
                if (!peek(")")) {
                    do {
                        args.add(parseExpression());
                    } while (match(","));
                }
                if (!match(")")) throw new ParseException("Expected ')' after argument list.", errorIndex());
                receiver = new Ast.Expression.Function(Optional.of(receiver), name.getLiteral(), args);
            } else {
                receiver = new Ast.Expression.Access(Optional.of(receiver), name.getLiteral());
            }
        }
        return receiver;
    }
    public Ast.Expression parsePrimaryExpression() throws ParseException {
        if (match("NIL")) return new Ast.Expression.Literal(null);
        if (match("TRUE")) return new Ast.Expression.Literal(true);
        if (match("FALSE")) return new Ast.Expression.Literal(false);
        if (peek(Token.Type.INTEGER)) {
            Token t = tokens.get(0);
            match(Token.Type.INTEGER);
            return new Ast.Expression.Literal(new BigInteger(t.getLiteral()));
        }
        if (peek(Token.Type.DECIMAL)) {
            Token t = tokens.get(0);
            match(Token.Type.DECIMAL);
            return new Ast.Expression.Literal(new BigDecimal(t.getLiteral()));
        }
        if (peek(Token.Type.CHARACTER)) {
            Token t = tokens.get(0);
            match(Token.Type.CHARACTER);
            String literal = t.getLiteral().substring(1, t.getLiteral().length() - 1)
                    .replace("\\b", "\b").replace("\\n", "\n").replace("\\r", "\r")
                    .replace("\\t", "\t").replace("\\'", "'").replace("\\\"", "\"").replace("\\\\", "\\");
            return new Ast.Expression.Literal(literal.charAt(0));
        }
        if (peek(Token.Type.STRING)) {
            Token t = tokens.get(0);
            match(Token.Type.STRING);
            String literal = t.getLiteral().substring(1, t.getLiteral().length() - 1)
                    .replace("\\b", "\b").replace("\\n", "\n").replace("\\r", "\r")
                    .replace("\\t", "\t").replace("\\'", "'").replace("\\\"", "\"").replace("\\\\", "\\");
            return new Ast.Expression.Literal(literal);
        }
        if (peek(Token.Type.IDENTIFIER)) {
            Token name = tokens.get(0);
            match(Token.Type.IDENTIFIER);
            if (match("(")) {
                List<Ast.Expression> args = new ArrayList<>();
                if (!peek(")")) {
                    do {
                        args.add(parseExpression());
                    } while (match(","));
                }
                if (!match(")")) throw new ParseException("Expected ')' after argument list.", errorIndex());
                return new Ast.Expression.Function(Optional.empty(), name.getLiteral(), args);
            }
            return new Ast.Expression.Access(Optional.empty(), name.getLiteral());
        }
        if (match("(")) {
            Ast.Expression expression = parseExpression();
            if (!match(")")) throw new ParseException("Expected ')' after grouped expression.", errorIndex());
            return new Ast.Expression.Group(expression);
        }
        throw new ParseException("Invalid primary expression.", errorIndex());
    }

    public boolean hasTokens() { return tokens.has(0); }
    private boolean peek(Object... patterns) {
        for (int i = 0; i < patterns.length; i++) {
            if (!tokens.has(i)) return false;
            else if (patterns[i] instanceof Token.Type) {
                if (tokens.get(i).getType() != patterns[i]) return false;
            } else if (patterns[i] instanceof String) {
                if (!tokens.get(i).getLiteral().equals(patterns[i])) return false;
            } else throw new AssertionError("Invalid pattern: " + patterns[i].getClass());
        }
        return true;
    }
    private boolean match(Object... patterns) {
        boolean peek = peek(patterns);
        if (peek) for (Object pattern : patterns) tokens.advance();
        return peek;
    }
    private int errorIndex() {
        return hasTokens() ? tokens.get(0).getIndex() : tokens.get(-1).getIndex() + tokens.get(-1).getLiteral().length();
    }
    private static final class TokenStream {
        private final List<Token> tokens;
        private int index = 0;
        private TokenStream(List<Token> tokens) { this.tokens = tokens; }
        public boolean has(int offset) { return index + offset < tokens.size(); }
        public Token get(int offset) { return tokens.get(index + offset); }
        public void advance() { index++; }
    }
}