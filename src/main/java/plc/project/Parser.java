package plc.project;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The parser takes the sequence of tokens emitted by the lexer and turns that
 * into a structured representation of the program, called the Abstract Syntax
 * Tree (AST).
 *
 * The parser has a similar architecture to the lexer, just with {@link Token}s
 * instead of characters. As before, {@link #peek(Object...)} and {@link
 * #match(Object...)} are helpers to make the implementation easier.
 *
 * This type of parser is called <em>recursive descent</em>. Each rule in our
 * grammar will have it's own function, and reference to other rules correspond
 * to calling those functions.
 */
public final class Parser {

    private final TokenStream tokens;

    public Parser(List<Token> tokens) {
        this.tokens = new TokenStream(tokens);
    }

    /**
     * Parses the {@code source} rule.
     */
    public Ast.Source parseSource() throws ParseException {
        throw new UnsupportedOperationException(); //TODO
    }

    /**
     * Parses the {@code field} rule. This method should only be called if the
     * next tokens start a field, aka {@code LET}.
     */
    public Ast.Field parseField() throws ParseException {
        throw new UnsupportedOperationException(); //TODO
    }

    /**
     * Parses the {@code method} rule. This method should only be called if the
     * next tokens start a method, aka {@code DEF}.
     */
    public Ast.Method parseMethod() throws ParseException {
        throw new UnsupportedOperationException(); //TODO
    }

    /**
     * Parses the {@code statement} rule and delegates to the necessary method.
     * If the next tokens do not start a declaration, if, for, while, or return
     * statement, then it is an expression/assignment statement.
     */
    public Ast.Statement parseStatement() throws ParseException {
        Ast.Expression expression = parseExpression();
        Ast.Statement statement;
        if (match("=")) {
            if (!tokens.has(0) || peek(";")) {
                int index = tokens.has(0) ? tokens.get(0).getIndex() :
                        tokens.get(-1).getIndex() + tokens.get(-1).getLiteral().length();
                throw new ParseException("Missing value in assignment.", index);
            }
            Ast.Expression value = parseExpression();
            if (!match(";")) {
                int index = tokens.has(0) ? tokens.get(0).getIndex() :
                        tokens.get(-1).getIndex() + tokens.get(-1).getLiteral().length();
                throw new ParseException("Expected ';' after assignment.", index);
            }
            statement = new Ast.Statement.Assignment(expression, value);
        } else {
            if (!match(";")) {
                int index = tokens.has(0) ? tokens.get(0).getIndex() :
                        tokens.get(-1).getIndex() + tokens.get(-1).getLiteral().length();
                throw new ParseException("Expected ';' after expression.", index);
            }
            statement = new Ast.Statement.Expression(expression);
        }
        if (hasTokens()) {
            throw new ParseException("Extraneous input after statement.",
                    tokens.get(0).getIndex());
        }
        return statement;
    }

    /**
     * Parses a declaration statement from the {@code statement} rule. This
     * method should only be called if the next tokens start a declaration
     * statement, aka {@code LET}.
     */
    public Ast.Statement.Declaration parseDeclarationStatement() throws ParseException {
        throw new UnsupportedOperationException(); //TODO
    }

    /**
     * Parses an if statement from the {@code statement} rule. This method
     * should only be called if the next tokens start an if statement, aka
     * {@code IF}.
     */
    public Ast.Statement.If parseIfStatement() throws ParseException {
        throw new UnsupportedOperationException(); //TODO
    }

    /**
     * Parses a for statement from the {@code statement} rule. This method
     * should only be called if the next tokens start a for statement, aka
     * {@code FOR}.
     */
    public Ast.Statement.For parseForStatement() throws ParseException {
        throw new UnsupportedOperationException(); //TODO
    }

    /**
     * Parses a while statement from the {@code statement} rule. This method
     * should only be called if the next tokens start a while statement, aka
     * {@code WHILE}.
     */
    public Ast.Statement.While parseWhileStatement() throws ParseException {
        throw new UnsupportedOperationException(); //TODO
    }

    /**
     * Parses a return statement from the {@code statement} rule. This method
     * should only be called if the next tokens start a return statement, aka
     * {@code RETURN}.
     */
    public Ast.Statement.Return parseReturnStatement() throws ParseException {
        throw new UnsupportedOperationException(); //TODO
    }

    /**
     * Parses the {@code expression} rule.
     */
    public Ast.Expression parseExpression() throws ParseException {
        return parseLogicalExpression();
    }

    /**
     * Parses the {@code logical-expression} rule.
     */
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

    /**
     * Parses the {@code comparison-expression} rule. (Renamed from equality)
     */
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

    /**
     * Parses the {@code additive-expression} rule.
     */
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

    /**
     * Parses the {@code multiplicative-expression} rule.
     */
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

    /**
     * Parses the {@code secondary-expression} rule.
     */
    public Ast.Expression parseSecondaryExpression() throws ParseException {
        Ast.Expression receiver = parsePrimaryExpression();
        while (match(".")) {
            if (!peek(Token.Type.IDENTIFIER)) {
                int index = tokens.has(0) ? tokens.get(0).getIndex() :
                        tokens.get(-1).getIndex() + tokens.get(-1).getLiteral().length();
                throw new ParseException("Expected identifier for field or method name.", index);
            }
            Token name = tokens.get(0);
            match(Token.Type.IDENTIFIER);
            if (match("(")) {
                List<Ast.Expression> args = new ArrayList<>();
                if (!match(")")) {
                    do {
                        args.add(parseExpression());
                    } while (match(","));
                    if (!match(")")) {
                        int index = tokens.has(0) ? tokens.get(0).getIndex() :
                                tokens.get(-1).getIndex() + tokens.get(-1).getLiteral().length();
                        throw new ParseException("Expected ')' or ',' in argument list.", index);
                    }
                }
                receiver = new Ast.Expression.Function(Optional.of(receiver), name.getLiteral(), args);
            } else {
                receiver = new Ast.Expression.Access(Optional.of(receiver), name.getLiteral());
            }
        }
        return receiver;
    }

    /**
     * Parses the {@code primary-expression} rule.
     */
    public Ast.Expression parsePrimaryExpression() throws ParseException {
        if (match("NIL")) {
            return new Ast.Expression.Literal(null);
        }
        if (match("TRUE")) {
            return new Ast.Expression.Literal(Boolean.TRUE);
        }
        if (match("FALSE")) {
            return new Ast.Expression.Literal(Boolean.FALSE);
        }
        if (peek(Token.Type.INTEGER)) {
            Token token = tokens.get(0);
            match(Token.Type.INTEGER);
            return new Ast.Expression.Literal(new BigInteger(token.getLiteral()));
        }
        if (peek(Token.Type.DECIMAL)) {
            Token token = tokens.get(0);
            match(Token.Type.DECIMAL);
            return new Ast.Expression.Literal(new BigDecimal(token.getLiteral()));
        }
        if (peek(Token.Type.CHARACTER)) {
            Token token = tokens.get(0);
            match(Token.Type.CHARACTER);
            String literal = token.getLiteral();
            literal = literal.substring(1, literal.length() - 1);
            literal = literal.replace("\\b", "\b").replace("\\n", "\n")
                    .replace("\\r", "\r").replace("\\t", "\t").replace("\\'", "'")
                    .replace("\\\"", "\"").replace("\\\\", "\\");
            return new Ast.Expression.Literal(literal.charAt(0));
        }
        if (peek(Token.Type.STRING)) {
            Token token = tokens.get(0);
            match(Token.Type.STRING);
            String literal = token.getLiteral();
            literal = literal.substring(1, literal.length() - 1);
            literal = literal.replace("\\b", "\b").replace("\\n", "\n")
                    .replace("\\r", "\r").replace("\\t", "\t").replace("\\'", "'")
                    .replace("\\\"", "\"").replace("\\\\", "\\");
            return new Ast.Expression.Literal(literal);
        }
        if (peek(Token.Type.IDENTIFIER)) {
            Token name = tokens.get(0);
            match(Token.Type.IDENTIFIER);
            if (match("(")) {
                List<Ast.Expression> args = new ArrayList<>();
                if (!match(")")) {
                    do {
                        args.add(parseExpression());
                    } while (match(","));
                    if (!match(")")) {
                        int index = tokens.has(0) ? tokens.get(0).getIndex() :
                                tokens.get(-1).getIndex() + tokens.get(-1).getLiteral().length();
                        throw new ParseException("Expected ')' or ',' in argument list.", index);
                    }
                }
                return new Ast.Expression.Function(Optional.empty(), name.getLiteral(), args);
            }
            return new Ast.Expression.Access(Optional.empty(), name.getLiteral());
        }
        if (match("(")) {
            Ast.Expression expression = parseExpression();
            if (!match(")")) {
                int index = tokens.has(0) ? tokens.get(0).getIndex() :
                        tokens.get(-1).getIndex() + tokens.get(-1).getLiteral().length();
                throw new ParseException("Expected ')' after grouped expression.", index);
            }
            return new Ast.Expression.Group(expression);
        }
        int index = tokens.has(0) ? tokens.get(0).getIndex()
                : (tokens.index > 0 ? tokens.get(-1).getIndex() + tokens.get(-1).getLiteral().length() : 0);
        throw new ParseException("Invalid primary expression.", index);
    }

    /**
     * Returns true if the parser has more tokens to consume.
     */
    public boolean hasTokens() {
        return tokens.has(0);
    }

    /**
     * As in the lexer, returns {@code true} if the current sequence of tokens
     * matches the given patterns.
     */
    private boolean peek(Object... patterns) {
        for (int i = 0; i < patterns.length; i++) {
            if (!tokens.has(i)) {
                return false;
            } else if (patterns[i] instanceof Token.Type) {
                if (tokens.get(i).getType() != patterns[i]) {
                    return false;
                }
            } else if (patterns[i] instanceof String) {
                if (!tokens.get(i).getLiteral().equals(patterns[i])) {
                    return false;
                }
            } else {
                throw new AssertionError("Invalid pattern object: " + patterns[i].getClass());
            }
        }
        return true;
    }

    /**
     * As in the lexer, returns {@code true} if {@link #peek(Object...)} is true
     * and advances the token stream.
     */
    private boolean match(Object... patterns) {
        boolean peek = peek(patterns);
        if (peek) {
            for (int i = 0; i < patterns.length; i++) {
                tokens.advance();
            }
        }
        return peek;
    }

    private static final class TokenStream {
        private final List<Token> tokens;
        private int index = 0;

        private TokenStream(List<Token> tokens) {
            this.tokens = tokens;
        }

        /**
         * Returns true if there is a token at index + offset.
         */
        public boolean has(int offset) {
            return index + offset < tokens.size();
        }

        /**
         * Gets the token at index + offset.
         */
        public Token get(int offset) {
            return tokens.get(index + offset);
        }

        /**
         * Advances to the next token, incrementing the index.
         */
        public void advance() {
            index++;
        }
    }
}
