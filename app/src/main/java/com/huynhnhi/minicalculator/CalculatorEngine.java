package com.huynhnhi.minicalculator;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class CalculatorEngine {
    private final String str;
    private int pos = -1;
    private int ch;

    public static double evaluate(String expression) throws Exception {
        // Preprocess custom characters
        String cleanExpr = expression
                .replace("×", "*")
                .replace("÷", "/");
        
        if (cleanExpr.trim().isEmpty()) {
            return 0;
        }
        
        return new CalculatorEngine(cleanExpr).parse();
    }

    private CalculatorEngine(String str) {
        this.str = str;
    }

    private void nextChar() {
        ch = (++pos < str.length()) ? str.charAt(pos) : -1;
    }

    private boolean eat(int charToEat) {
        while (ch == ' ') nextChar();
        if (ch == charToEat) {
            nextChar();
            return true;
        }
        return false;
    }

    private double parse() throws Exception {
        nextChar();
        double x = parseExpression();
        while (ch == ' ') nextChar();
        if (pos < str.length()) {
            throw new Exception("Syntax error");
        }
        return x;
    }

    // Expression = Term ( ('+' | '-') Term )*
    private double parseExpression() throws Exception {
        double x = parseTerm();
        for (;;) {
            if      (eat('+')) x += parseTerm(); // addition
            else if (eat('-')) x -= parseTerm(); // subtraction
            else return x;
        }
    }

    // Term = Factor ( ('*' | '/') Factor )*
    private double parseTerm() throws Exception {
        double x = parseFactor();
        for (;;) {
            if      (eat('*')) x *= parseFactor();
            else if (eat('/')) {
                double divisor = parseFactor();
                if (divisor == 0) {
                    throw new ArithmeticException("Divide by zero");
                }
                x /= divisor;
            }
            else return x;
        }
    }

    // Factor = Unary ( '^' Unary )*
    private double parseFactor() throws Exception {
        double x = parseUnary();
        for (;;) {
            if (eat('^')) {
                x = Math.pow(x, parseUnary());
            } else {
                return x;
            }
        }
    }

    // Unary = '+' Unary | '-' Unary | '√' Unary | Primary
    private double parseUnary() throws Exception {
        if (eat('+')) return parseUnary();
        if (eat('-')) return -parseUnary();
        if (eat('√')) {
            double val = parseUnary();
            if (val < 0) {
                throw new ArithmeticException("Invalid input");
            }
            return Math.sqrt(val);
        }
        return parsePrimary();
    }

    // Primary = ( Number | '(' Expression ')' ) [ '%' ]
    private double parsePrimary() throws Exception {
        double x;
        int startPos = this.pos;
        if (eat('(')) { // parentheses
            x = parseExpression();
            if (!eat(')')) throw new Exception("Missing ')'");
        } else if ((ch >= '0' && ch <= '9') || ch == '.') { // numbers
            while ((ch >= '0' && ch <= '9') || ch == '.') {
                nextChar();
            }
            try {
                x = Double.parseDouble(str.substring(startPos, this.pos));
            } catch (NumberFormatException e) {
                throw new Exception("Invalid number");
            }
        } else {
            throw new Exception("Syntax error");
        }

        // Handle percentage as postfix operator
        while (eat('%')) {
            x = x / 100.0;
        }

        return x;
    }

    public static String formatResult(double value) {
        if (Double.isInfinite(value)) {
            return "Error";
        }
        if (Double.isNaN(value)) {
            return "Error";
        }
        if (value == (long) value) {
            return String.valueOf((long) value);
        }
        
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        DecimalFormat df = new DecimalFormat("#.##########", symbols);
        if (Math.abs(value) >= 1e12 || (Math.abs(value) < 1e-4 && value != 0)) {
            df = new DecimalFormat("0.######E0", symbols);
        }
        return df.format(value);
    }
}
