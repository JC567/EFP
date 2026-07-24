package com.platform.engine.parser;

import com.platform.engine.ast.*;
import java.util.ArrayList;
import java.util.List;

public class Parser {
    private List<Token> tokens;
    private int pos;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
        this.pos = 0;
    }

    public Expression parse() {
        Expression expr = parseOrExpr();
        if (peek().getType() != TokenType.EOF) {
            throw new RuntimeException("Unexpected token: " + peek().getValue() + " at position " + peek().getPosition());
        }
        return expr;
    }

    private Token peek() { return tokens.get(pos); }
    private Token advance() { return tokens.get(pos++); }
    private boolean match(TokenType type) {
        if (peek().getType() == type) { advance(); return true; }
        return false;
    }
    private Token expect(TokenType type) {
        if (peek().getType() == type) return advance();
        throw new RuntimeException("Expected " + type + " but got " + peek().getType() + "='" + peek().getValue() + "'");
    }

    // or_expr = and_expr ('OR' and_expr)*
    private Expression parseOrExpr() {
        Expression expr = parseAndExpr();
        while (peek().getType() == TokenType.OR) {
            advance();
            Expression right = parseAndExpr();
            expr = new BinaryExpr(expr, BinaryExpr.Op.OR, right);
        }
        return expr;
    }

    // and_expr = comparison ('AND' comparison)*
    private Expression parseAndExpr() {
        Expression expr = parseComparison();
        while (peek().getType() == TokenType.AND) {
            advance();
            Expression right = parseComparison();
            expr = new BinaryExpr(expr, BinaryExpr.Op.AND, right);
        }
        return expr;
    }

    // comparison = sum (('='|'!='|'>'|'<'|'>='|'<='|'LIKE') sum)?
    private Expression parseComparison() {
        Expression expr = parseSum();
        if (peek().getType() == TokenType.EQ) { advance(); return new BinaryExpr(expr, BinaryExpr.Op.EQ, parseSum()); }
        if (peek().getType() == TokenType.NEQ) { advance(); return new BinaryExpr(expr, BinaryExpr.Op.NEQ, parseSum()); }
        if (peek().getType() == TokenType.GT) { advance(); return new BinaryExpr(expr, BinaryExpr.Op.GT, parseSum()); }
        if (peek().getType() == TokenType.LT) { advance(); return new BinaryExpr(expr, BinaryExpr.Op.LT, parseSum()); }
        if (peek().getType() == TokenType.GTE) { advance(); return new BinaryExpr(expr, BinaryExpr.Op.GTE, parseSum()); }
        if (peek().getType() == TokenType.LTE) { advance(); return new BinaryExpr(expr, BinaryExpr.Op.LTE, parseSum()); }
        if (peek().getType() == TokenType.LIKE) { advance(); return new BinaryExpr(expr, BinaryExpr.Op.LIKE, parseSum()); }
        return expr;
    }

    // sum = product (('+'|'-') product)*
    private Expression parseSum() {
        Expression expr = parseProduct();
        while (peek().getType() == TokenType.PLUS || peek().getType() == TokenType.MINUS) {
            Token op = advance();
            Expression right = parseProduct();
            expr = new BinaryExpr(expr, op.getType() == TokenType.PLUS ? BinaryExpr.Op.PLUS : BinaryExpr.Op.MINUS, right);
        }
        return expr;
    }

    // product = unary (('*'|'/') unary)*
    private Expression parseProduct() {
        Expression expr = parseUnary();
        while (peek().getType() == TokenType.STAR || peek().getType() == TokenType.SLASH) {
            Token op = advance();
            Expression right = parseUnary();
            expr = new BinaryExpr(expr, op.getType() == TokenType.STAR ? BinaryExpr.Op.STAR : BinaryExpr.Op.SLASH, right);
        }
        return expr;
    }

    // unary = '-'? primary
    private Expression parseUnary() {
        if (peek().getType() == TokenType.MINUS) {
            advance();
            Expression expr = parsePrimary();
            return new BinaryExpr(new LiteralExpr(0d), BinaryExpr.Op.MINUS, expr);
        }
        return parsePrimary();
    }

    // primary = function_call | field_ref | literal | '(' expression ')'
    private Expression parsePrimary() {
        Token token = peek();

        if (token.getType() == TokenType.LPAREN) {
            advance();
            Expression expr = parseOrExpr();
            expect(TokenType.RPAREN);
            return expr;
        }

        if (token.getType() == TokenType.NUMBER) {
            advance();
            try {
                return new LiteralExpr(Integer.parseInt(token.getValue()));
            } catch (NumberFormatException e) {
                return new LiteralExpr(Double.parseDouble(token.getValue()));
            }
        }

        if (token.getType() == TokenType.STRING) {
            advance();
            return new LiteralExpr(token.getValue());
        }

        if (token.getType() == TokenType.BOOLEAN) {
            advance();
            return new LiteralExpr(Boolean.parseBoolean(token.getValue()));
        }

        if (token.getType() == TokenType.IDENTIFIER) {
            String name = token.getValue();
            advance();

            // function_call: IDENTIFIER '(' arg_list ')'
            if (peek().getType() == TokenType.LPAREN) {
                advance(); // consume '('
                List<Expression> args = new ArrayList<>();
                if (peek().getType() != TokenType.RPAREN) {
                    args.add(parseOrExpr());
                    while (peek().getType() == TokenType.COMMA) {
                        advance();
                        args.add(parseOrExpr());
                    }
                }
                expect(TokenType.RPAREN);
                return new FunctionExpr(name, args);
            }

            // field_ref: IDENTIFIER '.' IDENTIFIER
            if (peek().getType() == TokenType.DOT) {
                advance();
                String fieldName = expect(TokenType.IDENTIFIER).getValue();
                return new FieldRefExpr(name, fieldName);
            }

            // standalone identifier - treat as field reference with null table
            return new FieldRefExpr(null, name);
        }

        throw new RuntimeException("Unexpected token: " + token.getValue() + " at position " + token.getPosition());
    }
}
