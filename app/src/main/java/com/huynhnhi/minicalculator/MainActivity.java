package com.huynhnhi.minicalculator;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.nguyenhuynhyennhi.calculatorapp.R;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private TextView tvExpression;
    private TextView tvResultPreview;
    private HorizontalScrollView scrollExpression;
    private final ArrayList<String> historyList = new ArrayList<>();
    private boolean isResultDisplayed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Adjust for EdgeToEdge insets
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize UI components
        tvExpression = findViewById(R.id.tv_expression);
        tvResultPreview = findViewById(R.id.tv_result_preview);
        scrollExpression = findViewById(R.id.scroll_expression);
        ImageButton btnCopy = findViewById(R.id.btn_copy);
        ImageButton btnHistory = findViewById(R.id.btn_history);

        // Numeric Buttons click listeners
        int[] numberIds = {
                R.id.btn_0, R.id.btn_1, R.id.btn_2, R.id.btn_3, R.id.btn_4,
                R.id.btn_5, R.id.btn_6, R.id.btn_7, R.id.btn_8, R.id.btn_9
        };
        for (int id : numberIds) {
            TextView btn = findViewById(id);
            btn.setOnClickListener(v -> {
                animateButtonClick(v);
                onDigitClicked(btn.getText().toString());
            });
        }

        // Operator click listeners
        findViewById(R.id.btn_plus).setOnClickListener(v -> { animateButtonClick(v); onOperatorClicked("+"); });
        findViewById(R.id.btn_minus).setOnClickListener(v -> { animateButtonClick(v); onOperatorClicked("-"); });
        findViewById(R.id.btn_multiply).setOnClickListener(v -> { animateButtonClick(v); onOperatorClicked("×"); });
        findViewById(R.id.btn_divide).setOnClickListener(v -> { animateButtonClick(v); onOperatorClicked("÷"); });

        // Functions & Special Buttons click listeners
        findViewById(R.id.btn_ac).setOnClickListener(v -> { animateButtonClick(v); clearAll(); });
        findViewById(R.id.btn_parens).setOnClickListener(v -> { animateButtonClick(v); onParensClicked(); });
        findViewById(R.id.btn_percent).setOnClickListener(v -> { animateButtonClick(v); onPercentClicked(); });
        findViewById(R.id.btn_toggle_sign).setOnClickListener(v -> { animateButtonClick(v); toggleSign(); });
        findViewById(R.id.btn_dot).setOnClickListener(v -> { animateButtonClick(v); onDotClicked(); });
        findViewById(R.id.btn_square).setOnClickListener(v -> { animateButtonClick(v); onSquareClicked(); });
        findViewById(R.id.btn_root).setOnClickListener(v -> { animateButtonClick(v); onRootClicked(); });
        findViewById(R.id.btn_power).setOnClickListener(v -> { animateButtonClick(v); onPowerClicked(); });
        findViewById(R.id.btn_backspace).setOnClickListener(v -> { animateButtonClick(v); onDeleteClicked(); });
        findViewById(R.id.btn_equal).setOnClickListener(v -> { animateButtonClick(v); onEqualClicked(); });

        btnCopy.setOnClickListener(v -> {
            animateButtonClick(v);
            copyResult();
        });

        btnHistory.setOnClickListener(v -> {
            animateButtonClick(v);
            showHistoryBottomSheet();
        });

        // Set up real-time expression viewer watcher
        tvExpression.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                evaluateRealTime(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
                // Auto scroll expression to end when it overflows
                scrollExpression.post(() -> scrollExpression.fullScroll(HorizontalScrollView.FOCUS_RIGHT));
            }
        });
    }

    private void animateButtonClick(View view) {
        view.setScaleX(0.92f);
        view.setScaleY(0.92f);
        view.animate()
                .scaleX(1.0f)
                .scaleY(1.0f)
                .setDuration(80)
                .start();
    }

    private void onDigitClicked(String digit) {
        if (isResultDisplayed) {
            tvExpression.setText("");
            isResultDisplayed = false;
        }
        appendExpression(digit);
    }

    private void onOperatorClicked(String op) {
        isResultDisplayed = false;
        String expr = tvExpression.getText().toString();
        if (expr.isEmpty()) {
            if (op.equals("-")) {
                appendExpression("-");
            }
            return;
        }

        char lastChar = expr.charAt(expr.length() - 1);
        if (isOperator(lastChar)) {
            // Replace the last operator with the new one
            tvExpression.setText(expr.substring(0, expr.length() - 1) + op);
        } else {
            appendExpression(op);
        }
    }

    private void onDotClicked() {
        if (isResultDisplayed) {
            tvExpression.setText("0.");
            isResultDisplayed = false;
            return;
        }
        String expr = tvExpression.getText().toString();
        if (expr.isEmpty()) {
            tvExpression.setText("0.");
            return;
        }

        char lastChar = expr.charAt(expr.length() - 1);
        if (isOperator(lastChar) || lastChar == '(') {
            appendExpression("0.");
            return;
        }
        if (lastChar == ')' || lastChar == '%') {
            appendExpression("×0.");
            return;
        }

        // Walk back to find the starting index of the current numerical token
        int lastNumStart = expr.length() - 1;
        while (lastNumStart >= 0) {
            char c = expr.charAt(lastNumStart);
            if (isOperator(c) || c == '(' || c == ')') {
                break;
            }
            lastNumStart--;
        }

        String lastNum = expr.substring(lastNumStart + 1);
        if (!lastNum.contains(".")) {
            appendExpression(".");
        }
    }

    private void onPercentClicked() {
        if (isResultDisplayed) {
            isResultDisplayed = false;
        }
        String expr = tvExpression.getText().toString();
        if (expr.isEmpty()) return;

        char lastChar = expr.charAt(expr.length() - 1);
        if (Character.isDigit(lastChar) || lastChar == ')') {
            appendExpression("%");
        }
    }

    private void onSquareClicked() {
        if (isResultDisplayed) {
            isResultDisplayed = false;
        }
        String expr = tvExpression.getText().toString();
        if (expr.isEmpty()) return;

        char lastChar = expr.charAt(expr.length() - 1);
        if (Character.isDigit(lastChar) || lastChar == ')' || lastChar == '%') {
            appendExpression("^2");
        }
    }

    private void onRootClicked() {
        if (isResultDisplayed) {
            tvExpression.setText("");
            isResultDisplayed = false;
        }
        String expr = tvExpression.getText().toString();
        if (expr.isEmpty()) {
            appendExpression("√(");
            return;
        }
        char lastChar = expr.charAt(expr.length() - 1);
        if (Character.isDigit(lastChar) || lastChar == ')' || lastChar == '%') {
            appendExpression("×√(");
        } else {
            appendExpression("√(");
        }
    }

    private void onPowerClicked() {
        if (isResultDisplayed) {
            isResultDisplayed = false;
        }
        String expr = tvExpression.getText().toString();
        if (expr.isEmpty()) return;

        char lastChar = expr.charAt(expr.length() - 1);
        if (Character.isDigit(lastChar) || lastChar == ')' || lastChar == '%') {
            appendExpression("^");
        }
    }

    private void onParensClicked() {
        if (isResultDisplayed) {
            tvExpression.setText("");
            isResultDisplayed = false;
        }
        String expr = tvExpression.getText().toString();
        if (expr.isEmpty()) {
            appendExpression("(");
            return;
        }

        int openCount = 0;
        int closeCount = 0;
        for (int i = 0; i < expr.length(); i++) {
            if (expr.charAt(i) == '(') openCount++;
            else if (expr.charAt(i) == ')') closeCount++;
        }

        char lastChar = expr.charAt(expr.length() - 1);
        if (openCount > closeCount) {
            if (Character.isDigit(lastChar) || lastChar == ')' || lastChar == '%') {
                appendExpression(")");
            } else {
                appendExpression("(");
            }
        } else {
            if (Character.isDigit(lastChar) || lastChar == ')' || lastChar == '%') {
                appendExpression("×(");
            } else {
                appendExpression("(");
            }
        }
    }

    private void onDeleteClicked() {
        if (isResultDisplayed) {
            clearAll();
            return;
        }
        String expr = tvExpression.getText().toString();
        if (!expr.isEmpty()) {
            tvExpression.setText(expr.substring(0, expr.length() - 1));
        }
    }

    private void clearAll() {
        tvExpression.setText("");
        tvResultPreview.setText("");
        isResultDisplayed = false;
    }

    private void toggleSign() {
        if (isResultDisplayed) {
            isResultDisplayed = false;
        }
        String currentText = tvExpression.getText().toString();
        if (currentText.isEmpty()) {
            tvExpression.setText("-");
            return;
        }

        if (currentText.equals("-")) {
            tvExpression.setText("");
            return;
        }

        int lastOperatorIndex = -1;
        for (int i = currentText.length() - 1; i >= 0; i--) {
            char c = currentText.charAt(i);
            if (c == '+' || c == '-' || c == '×' || c == '÷' || c == '(' || c == ')') {
                if (c == '-') {
                    if (i == 0 || isOperator(currentText.charAt(i - 1))) {
                        lastOperatorIndex = i;
                        break;
                    }
                }
                lastOperatorIndex = i;
                break;
            }
        }

        if (lastOperatorIndex == -1) {
            tvExpression.setText("-" + currentText);
        } else if (currentText.charAt(lastOperatorIndex) == '-') {
            if (lastOperatorIndex == 0) {
                tvExpression.setText(currentText.substring(1));
            } else {
                char prev = currentText.charAt(lastOperatorIndex - 1);
                if (isOperator(prev) || prev == '(') {
                    tvExpression.setText(currentText.substring(0, lastOperatorIndex) + currentText.substring(lastOperatorIndex + 1));
                } else {
                    tvExpression.setText(currentText.substring(0, lastOperatorIndex) + " + -" + currentText.substring(lastOperatorIndex + 1));
                }
            }
        } else if (currentText.charAt(lastOperatorIndex) == '+') {
            tvExpression.setText(currentText.substring(0, lastOperatorIndex) + "-" + currentText.substring(lastOperatorIndex + 1));
        } else {
            String before = currentText.substring(0, lastOperatorIndex + 1);
            String after = currentText.substring(lastOperatorIndex + 1);
            tvExpression.setText(before + "-" + after);
        }
    }

    private void onEqualClicked() {
        String expr = tvExpression.getText().toString();
        if (expr.isEmpty()) return;

        try {
            double resultVal = CalculatorEngine.evaluate(expr);
            String formattedResult = CalculatorEngine.formatResult(resultVal);

            // Record into history
            historyList.add(expr + " = " + formattedResult);

            tvExpression.setText(formattedResult);
            tvResultPreview.setText("");
            isResultDisplayed = true;
        } catch (ArithmeticException e) {
            tvExpression.setText(e.getMessage() != null ? e.getMessage() : "Error");
            tvResultPreview.setText("");
            isResultDisplayed = true;
        } catch (Exception e) {
            tvExpression.setText("Error");
            tvResultPreview.setText("");
            isResultDisplayed = true;
        }
    }

    private void evaluateRealTime(String expr) {
        if (expr.isEmpty()) {
            tvResultPreview.setText("");
            return;
        }

        String testExpr = expr;
        // Strip trailing operator characters
        while (!testExpr.isEmpty() && isOperator(testExpr.charAt(testExpr.length() - 1))) {
            testExpr = testExpr.substring(0, testExpr.length() - 1);
        }
        // Strip trailing dots
        if (testExpr.endsWith(".")) {
            testExpr = testExpr.substring(0, testExpr.length() - 1);
        }

        // Auto close open parentheses
        int openCount = 0;
        int closeCount = 0;
        for (int i = 0; i < testExpr.length(); i++) {
            if (testExpr.charAt(i) == '(') openCount++;
            else if (testExpr.charAt(i) == ')') closeCount++;
        }
        if (openCount > closeCount) {
            StringBuilder sb = new StringBuilder(testExpr);
            for (int i = 0; i < (openCount - closeCount); i++) {
                sb.append(")");
            }
            testExpr = sb.toString();
        }

        if (testExpr.trim().isEmpty()) {
            tvResultPreview.setText("");
            return;
        }

        try {
            double resultVal = CalculatorEngine.evaluate(testExpr);
            tvResultPreview.setText(CalculatorEngine.formatResult(resultVal));
        } catch (Exception e) {
            tvResultPreview.setText("");
        }
    }

    private void copyResult() {
        String textToCopy = tvExpression.getText().toString();
        String preview = tvResultPreview.getText().toString();
        if (!preview.isEmpty()) {
            textToCopy = preview;
        }

        if (textToCopy.isEmpty() || textToCopy.equals("Error")) {
            return;
        }

        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText("Calculator Result", textToCopy);
        if (clipboard != null) {
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show();
        }
    }

    private void showHistoryBottomSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dpToPx(24), dpToPx(24), dpToPx(24), dpToPx(24));
        root.setBackgroundColor(ContextCompat.getColor(this, R.color.number_btn_bg));

        // Header Row Layout
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams headerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headerParams.bottomMargin = dpToPx(16);
        header.setLayoutParams(headerParams);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(R.string.history_title);
        tvTitle.setTextSize(20);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(ContextCompat.getColor(this, R.color.text_expression));
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
        tvTitle.setLayoutParams(titleParams);

        TextView btnClear = new TextView(this);
        btnClear.setText(R.string.clear_history);
        btnClear.setTextSize(14);
        btnClear.setTextColor(ContextCompat.getColor(this, R.color.operator_btn_text));
        btnClear.setPadding(dpToPx(8), dpToPx(8), dpToPx(8), dpToPx(8));
        btnClear.setClickable(true);
        btnClear.setFocusable(true);
        
        // Add ripple background to Clear button
        int[] attrs = new int[]{android.R.attr.selectableItemBackground};
        TypedArray ta = obtainStyledAttributes(attrs);
        btnClear.setBackground(ta.getDrawable(0));
        ta.recycle();

        btnClear.setOnClickListener(v -> {
            historyList.clear();
            dialog.dismiss();
            Toast.makeText(this, "History cleared", Toast.LENGTH_SHORT).show();
        });

        header.addView(tvTitle);
        header.addView(btnClear);
        root.addView(header);

        // Divider
        View headDivider = new View(this);
        LinearLayout.LayoutParams headDivParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(1));
        headDivider.setLayoutParams(headDivParams);
        headDivider.setBackgroundColor(Color.parseColor("#E2E8F0"));
        root.addView(headDivider);

        // Scrollable area
        ScrollView scrollView = new ScrollView(this);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(300));
        scrollView.setLayoutParams(scrollParams);
        scrollView.setPadding(0, dpToPx(8), 0, 0);

        LinearLayout itemsContainer = new LinearLayout(this);
        itemsContainer.setOrientation(LinearLayout.VERTICAL);

        if (historyList.isEmpty()) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText(R.string.no_history);
            tvEmpty.setTextSize(16);
            tvEmpty.setGravity(Gravity.CENTER);
            tvEmpty.setPadding(0, dpToPx(32), 0, dpToPx(32));
            tvEmpty.setTextColor(ContextCompat.getColor(this, R.color.text_result_preview));
            itemsContainer.addView(tvEmpty);
        } else {
            for (int i = historyList.size() - 1; i >= 0; i--) {
                final String record = historyList.get(i);

                TextView tvRecord = new TextView(this);
                tvRecord.setText(record);
                tvRecord.setTextSize(16);
                tvRecord.setPadding(dpToPx(8), dpToPx(16), dpToPx(8), dpToPx(16));
                tvRecord.setTextColor(ContextCompat.getColor(this, R.color.text_expression));
                tvRecord.setClickable(true);
                tvRecord.setFocusable(true);

                // Add item click ripple
                TypedArray itemTa = obtainStyledAttributes(attrs);
                tvRecord.setBackground(itemTa.getDrawable(0));
                itemTa.recycle();

                tvRecord.setOnClickListener(v -> {
                    String[] parts = record.split(" = ");
                    if (parts.length > 0) {
                        tvExpression.setText(parts[0]);
                        isResultDisplayed = false;
                    }
                    dialog.dismiss();
                });

                itemsContainer.addView(tvRecord);

                View itemDivider = new View(this);
                LinearLayout.LayoutParams itemDivParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(1));
                itemDivider.setLayoutParams(itemDivParams);
                itemDivider.setBackgroundColor(Color.parseColor("#F1F5F9"));
                itemsContainer.addView(itemDivider);
            }
        }

        scrollView.addView(itemsContainer);
        root.addView(scrollView);

        dialog.setContentView(root);
        dialog.show();
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    private boolean isOperator(char c) {
        return c == '+' || c == '-' || c == '×' || c == '÷' || c == '^';
    }

    private void appendExpression(String str) {
        tvExpression.append(str);
    }
}
