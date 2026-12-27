package com.example.rentease;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

public class RentalCalculatorActivity extends AppCompatActivity {

    // Input fields
    private EditText etMonthlyRent;
    private EditText etSecurityDeposit;
    private EditText etUtilityDeposit;
    private EditText etOtherFees;
    private EditText etMonthlyUtilities;
    private EditText etHousemates;
    private EditText etMonthlyBudget;

    // Layouts
    private NestedScrollView scrollView;
    private LinearLayout layoutResults;
    private LinearLayout layoutBudgetAnalysis;

    // Calculation results
    private TextView tvMonthlyPerPerson;
    private TextView tvSharingInfo;
    private TextView tvRentResult;
    private TextView tvSecurityResult;
    private TextView tvUtilityDepositResult;
    private TextView tvOtherFeesResult;
    private TextView tvTotalMoveIn;
    private TextView tvMoveInPerPerson;
    private TextView tvRentPerPerson;
    private TextView tvUtilitiesPerPerson;

    // Budget results
    private TextView tvBudgetStatus;
    private TextView tvBudgetPercentage;
    private TextView tvBudgetAmount;
    private TextView tvBalanceLabel;
    private TextView tvRemainingBudget;
    private TextView tvBudgetAdvice;

    private ProgressBar budgetProgressBar;

    private boolean calculationCompleted = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_rental_calculator);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                });

        initializeViews();

        setupButtons();

        setupInputListeners();
    }

    // ==========================================
    // INITIALIZE VIEWS
    // ==========================================

    private void initializeViews() {

        scrollView =
                findViewById(R.id.main);

        etMonthlyRent =
                findViewById(R.id.etMonthlyRent);

        etSecurityDeposit =
                findViewById(R.id.etSecurityDeposit);

        etUtilityDeposit =
                findViewById(R.id.etUtilityDeposit);

        etOtherFees =
                findViewById(R.id.etOtherFees);

        etMonthlyUtilities =
                findViewById(R.id.etMonthlyUtilities);

        etHousemates =
                findViewById(R.id.etHousemates);

        etMonthlyBudget =
                findViewById(R.id.etMonthlyBudget);

        layoutResults =
                findViewById(R.id.layoutResults);

        layoutBudgetAnalysis =
                findViewById(R.id.layoutBudgetAnalysis);

        tvMonthlyPerPerson =
                findViewById(R.id.tvMonthlyPerPerson);

        tvSharingInfo =
                findViewById(R.id.tvSharingInfo);

        tvRentResult =
                findViewById(R.id.tvRentResult);

        tvSecurityResult =
                findViewById(R.id.tvSecurityResult);

        tvUtilityDepositResult =
                findViewById(R.id.tvUtilityDepositResult);

        tvOtherFeesResult =
                findViewById(R.id.tvOtherFeesResult);

        tvTotalMoveIn =
                findViewById(R.id.tvTotalMoveIn);

        tvMoveInPerPerson =
                findViewById(R.id.tvMoveInPerPerson);

        tvRentPerPerson =
                findViewById(R.id.tvRentPerPerson);

        tvUtilitiesPerPerson =
                findViewById(R.id.tvUtilitiesPerPerson);

        tvBudgetStatus =
                findViewById(R.id.tvBudgetStatus);

        tvBudgetPercentage =
                findViewById(R.id.tvBudgetPercentage);

        tvBudgetAmount =
                findViewById(R.id.tvBudgetAmount);

        tvBalanceLabel =
                findViewById(R.id.tvBalanceLabel);

        tvRemainingBudget =
                findViewById(R.id.tvRemainingBudget);

        tvBudgetAdvice =
                findViewById(R.id.tvBudgetAdvice);

        budgetProgressBar =
                findViewById(R.id.budgetProgressBar);

        // Hide results initially
        layoutResults.setVisibility(View.GONE);
    }

    // ==========================================
    // SETUP BUTTONS
    // ==========================================

    private void setupButtons() {

        // Back button
        findViewById(R.id.btnBack)
                .setOnClickListener(v -> finish());

        // Calculate button
        findViewById(R.id.btnCalculate)
                .setOnClickListener(v -> {

                    hideKeyboard();

                    calculateRentalCost(true);
                });

        // Reset button
        findViewById(R.id.btnReset)
                .setOnClickListener(v -> resetCalculator());
    }

    // ==========================================
    // CLEAR OLD RESULTS WHEN INPUT CHANGES
    // ==========================================

    private void setupInputListeners() {

        android.text.TextWatcher watcher =
                new android.text.TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count) {

                        calculationCompleted = false;

                        layoutResults.setVisibility(View.GONE);
                    }

                    @Override
                    public void afterTextChanged(
                            android.text.Editable s) {
                    }
                };

        etMonthlyRent.addTextChangedListener(watcher);
        etSecurityDeposit.addTextChangedListener(watcher);
        etUtilityDeposit.addTextChangedListener(watcher);
        etOtherFees.addTextChangedListener(watcher);
        etMonthlyUtilities.addTextChangedListener(watcher);
        etHousemates.addTextChangedListener(watcher);
        etMonthlyBudget.addTextChangedListener(watcher);
    }

    // ==========================================
    // CALCULATE RENTAL COST
    // ==========================================

    private void calculateRentalCost(boolean scrollToResults) {

        String rentInput = getInput(etMonthlyRent);

        String securityInput =
                getInput(etSecurityDeposit);

        String utilityDepositInput =
                getInput(etUtilityDeposit);

        String otherFeesInput =
                getInput(etOtherFees);

        String monthlyUtilitiesInput =
                getInput(etMonthlyUtilities);

        String housematesInput =
                getInput(etHousemates);

        String budgetInput =
                getInput(etMonthlyBudget);

        // ======================================
        // INPUT VALIDATION
        // ======================================

        if (rentInput.isEmpty()) {

            showError(
                    etMonthlyRent,
                    "Monthly rental is required"
            );

            return;
        }

        if (!isValidAmount(rentInput)) {

            showError(
                    etMonthlyRent,
                    "Enter a valid rental amount"
            );

            return;
        }

        BigDecimal monthlyRent =
                new BigDecimal(rentInput);

        if (monthlyRent.compareTo(BigDecimal.ZERO) <= 0) {

            showError(
                    etMonthlyRent,
                    "Monthly rental must be greater than RM0"
            );

            return;
        }

        if (!securityInput.isEmpty() &&
                !isValidAmount(securityInput)) {

            showError(
                    etSecurityDeposit,
                    "Enter a valid security deposit"
            );

            return;
        }

        if (!utilityDepositInput.isEmpty() &&
                !isValidAmount(utilityDepositInput)) {

            showError(
                    etUtilityDeposit,
                    "Enter a valid utility deposit"
            );

            return;
        }

        if (!otherFeesInput.isEmpty() &&
                !isValidAmount(otherFeesInput)) {

            showError(
                    etOtherFees,
                    "Enter a valid fee amount"
            );

            return;
        }

        if (!monthlyUtilitiesInput.isEmpty() &&
                !isValidAmount(monthlyUtilitiesInput)) {

            showError(
                    etMonthlyUtilities,
                    "Enter valid monthly utilities"
            );

            return;
        }

        if (!housematesInput.matches("[0-9]{1,2}")) {

            showError(
                    etHousemates,
                    "Enter the number of tenants"
            );

            return;
        }

        int numberOfTenants =
                Integer.parseInt(housematesInput);

        if (numberOfTenants < 1) {

            showError(
                    etHousemates,
                    "At least one tenant is required"
            );

            return;
        }

        if (!budgetInput.isEmpty()) {

            if (!isValidAmount(budgetInput)) {

                showError(
                        etMonthlyBudget,
                        "Enter a valid monthly budget"
                );

                return;
            }

            if (new BigDecimal(budgetInput)
                    .compareTo(BigDecimal.ZERO) <= 0) {

                showError(
                        etMonthlyBudget,
                        "Budget must be greater than RM0"
                );

                return;
            }
        }

        // ======================================
        // CONVERT OPTIONAL INPUTS
        // ======================================

        BigDecimal securityDeposit =
                getOptionalAmount(securityInput);

        BigDecimal utilityDeposit =
                getOptionalAmount(utilityDepositInput);

        BigDecimal otherFees =
                getOptionalAmount(otherFeesInput);

        BigDecimal monthlyUtilities =
                getOptionalAmount(monthlyUtilitiesInput);

        BigDecimal tenants =
                BigDecimal.valueOf(numberOfTenants);

        // ======================================
        // MOVE-IN COST CALCULATION
        // ======================================

        BigDecimal totalMoveIn = monthlyRent
                .add(securityDeposit)
                .add(utilityDeposit)
                .add(otherFees);

        BigDecimal moveInPerPerson =
                totalMoveIn.divide(
                        tenants,
                        2,
                        RoundingMode.HALF_UP
                );

        // ======================================
        // MONTHLY EXPENSE CALCULATION
        // ======================================

        BigDecimal rentPerPerson =
                monthlyRent.divide(
                        tenants,
                        2,
                        RoundingMode.HALF_UP
                );

        BigDecimal monthlyTotal =
                monthlyRent.add(monthlyUtilities);

        BigDecimal monthlyPerPerson =
                monthlyTotal.divide(
                        tenants,
                        2,
                        RoundingMode.HALF_UP
                );

        // Keep displayed breakdown consistent
        // with the rounded monthly total
        BigDecimal utilitiesPerPerson =
                monthlyPerPerson.subtract(rentPerPerson);

        // ======================================
        // DISPLAY CALCULATION RESULTS
        // ======================================

        tvMonthlyPerPerson.setText(
                formatMoney(monthlyPerPerson)
        );

        if (numberOfTenants == 1) {

            tvSharingInfo.setText(
                    "Individual rental expenses"
            );

        } else {

            tvSharingInfo.setText(
                    "Shared equally among " +
                            numberOfTenants +
                            " tenants"
            );
        }

        tvRentResult.setText(
                formatMoney(monthlyRent)
        );

        tvSecurityResult.setText(
                formatMoney(securityDeposit)
        );

        tvUtilityDepositResult.setText(
                formatMoney(utilityDeposit)
        );

        tvOtherFeesResult.setText(
                formatMoney(otherFees)
        );

        tvTotalMoveIn.setText(
                formatMoney(totalMoveIn)
        );

        tvMoveInPerPerson.setText(
                formatMoney(moveInPerPerson)
        );

        tvRentPerPerson.setText(
                formatMoney(rentPerPerson)
        );

        tvUtilitiesPerPerson.setText(
                formatMoney(utilitiesPerPerson)
        );

        // ======================================
        // OPTIONAL BUDGET ANALYSIS
        // ======================================

        if (!budgetInput.isEmpty()) {

            BigDecimal monthlyBudget =
                    new BigDecimal(budgetInput);

            calculateBudget(
                    monthlyPerPerson,
                    monthlyBudget
            );

            layoutBudgetAnalysis.setVisibility(
                    View.VISIBLE
            );

        } else {

            layoutBudgetAnalysis.setVisibility(
                    View.GONE
            );
        }

        // Display result section
        layoutResults.setVisibility(View.VISIBLE);

        calculationCompleted = true;

        if (scrollToResults) {

            scrollToCalculationResults();

            Toast.makeText(
                    this,
                    "Rental cost calculated successfully",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // ==========================================
    // BUDGET ANALYSIS
    // ==========================================

    private void calculateBudget(
            BigDecimal monthlyPayment,
            BigDecimal budget) {

        BigDecimal remainingBudget =
                budget.subtract(monthlyPayment);

        BigDecimal percentage =
                monthlyPayment
                        .multiply(BigDecimal.valueOf(100))
                        .divide(
                                budget,
                                2,
                                RoundingMode.HALF_UP
                        );

        // Keep progress bar between 0 and 100
        int progress = percentage
                .min(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .intValue();

        budgetProgressBar.setMax(100);

        budgetProgressBar.setProgress(progress);

        tvBudgetAmount.setText(
                formatMoney(budget)
        );

        tvBudgetPercentage.setText(
                percentage.stripTrailingZeros()
                        .toPlainString()
                        + "% of monthly budget used"
        );

        int comparison =
                monthlyPayment.compareTo(budget);

        // ======================================
        // WITHIN BUDGET
        // ======================================

        if (comparison < 0) {

            tvBudgetStatus.setText("Within Budget");

            tvBudgetStatus.setBackgroundResource(
                    R.drawable.bg_status_available
            );

            tvBudgetStatus.setBackgroundTintList(
                    ColorStateList.valueOf(
                            Color.parseColor("#D1FAE5")
                    )
            );

            tvBudgetStatus.setTextColor(
                    Color.parseColor("#064E3B")
            );

            tvBalanceLabel.setText(
                    "Remaining Budget"
            );

            tvRemainingBudget.setText(
                    formatMoney(remainingBudget)
            );

            tvRemainingBudget.setTextColor(
                    Color.parseColor("#059669")
            );

            budgetProgressBar.setProgressTintList(
                    ColorStateList.valueOf(
                            Color.parseColor("#059669")
                    )
            );

            tvBudgetAdvice.setText(
                    "Your estimated monthly rental expenses " +
                            "are within your personal budget. " +
                            "You have " +
                            formatMoney(remainingBudget) +
                            " remaining each month."
            );
        }

        // ======================================
        // EXACTLY ON BUDGET
        // ======================================

        else if (comparison == 0) {

            tvBudgetStatus.setText(
                    "Budget Fully Used"
            );

            tvBudgetStatus.setBackgroundResource(
                    R.drawable.bg_status_available
            );

            tvBudgetStatus.setBackgroundTintList(
                    ColorStateList.valueOf(
                            Color.parseColor("#FEF3C7")
                    )
            );

            tvBudgetStatus.setTextColor(
                    Color.parseColor("#92400E")
            );

            tvBalanceLabel.setText(
                    "Remaining Budget"
            );

            tvRemainingBudget.setText("RM 0.00");

            tvRemainingBudget.setTextColor(
                    Color.parseColor("#B45309")
            );

            budgetProgressBar.setProgressTintList(
                    ColorStateList.valueOf(
                            Color.parseColor("#F59E0B")
                    )
            );

            tvBudgetAdvice.setText(
                    "Your estimated rental expenses use " +
                            "your entire monthly budget. " +
                            "Consider allowing additional funds " +
                            "for unexpected expenses."
            );
        }

        // ======================================
        // OVER BUDGET
        // ======================================

        else {

            BigDecimal exceededAmount =
                    remainingBudget.abs();

            tvBudgetStatus.setText("Over Budget");

            tvBudgetStatus.setBackgroundResource(
                    R.drawable.bg_status_rented
            );

            tvBudgetStatus.setBackgroundTintList(
                    ColorStateList.valueOf(
                            Color.parseColor("#FEE2E2")
                    )
            );

            tvBudgetStatus.setTextColor(
                    Color.parseColor("#B91C1C")
            );

            tvBalanceLabel.setText(
                    "Budget Exceeded By"
            );

            tvRemainingBudget.setText(
                    formatMoney(exceededAmount)
            );

            tvRemainingBudget.setTextColor(
                    Color.parseColor("#DC2626")
            );

            budgetProgressBar.setProgressTintList(
                    ColorStateList.valueOf(
                            Color.parseColor("#DC2626")
                    )
            );

            tvBudgetAdvice.setText(
                    "Your estimated monthly expenses exceed " +
                            "your budget by " +
                            formatMoney(exceededAmount) +
                            ". Consider a lower rental price or " +
                            "sharing expenses with more housemates."
            );
        }
    }

    // ==========================================
    // RESET CALCULATOR
    // ==========================================

    private void resetCalculator() {

        hideKeyboard();

        etMonthlyRent.setText("");
        etSecurityDeposit.setText("");
        etUtilityDeposit.setText("");
        etOtherFees.setText("");
        etMonthlyUtilities.setText("");
        etHousemates.setText("1");
        etMonthlyBudget.setText("");

        // Clear previous errors
        etMonthlyRent.setError(null);
        etSecurityDeposit.setError(null);
        etUtilityDeposit.setError(null);
        etOtherFees.setError(null);
        etMonthlyUtilities.setError(null);
        etHousemates.setError(null);
        etMonthlyBudget.setError(null);

        layoutResults.setVisibility(View.GONE);

        layoutBudgetAnalysis.setVisibility(View.GONE);

        budgetProgressBar.setProgress(0);

        calculationCompleted = false;

        if (getCurrentFocus() != null) {

            getCurrentFocus().clearFocus();
        }

        scrollView.post(() ->
                scrollView.smoothScrollTo(0, 0)
        );

        Toast.makeText(
                this,
                "Calculator reset successfully",
                Toast.LENGTH_SHORT
        ).show();
    }

    // ==========================================
    // AUTOMATIC SCROLLING
    // ==========================================

    private void scrollToCalculationResults() {

        layoutResults.post(() -> {

            int[] resultLocation = new int[2];

            int[] scrollLocation = new int[2];

            layoutResults.getLocationInWindow(
                    resultLocation
            );

            scrollView.getLocationInWindow(
                    scrollLocation
            );

            int margin = (int) (
                    16 * getResources()
                            .getDisplayMetrics()
                            .density
            );

            int targetPosition =
                    scrollView.getScrollY()
                            + resultLocation[1]
                            - scrollLocation[1]
                            - margin;

            scrollView.smoothScrollTo(
                    0,
                    Math.max(0, targetPosition)
            );
        });
    }

    // ==========================================
    // SAVE CALCULATION STATE
    // ==========================================

    @Override
    protected void onSaveInstanceState(Bundle outState) {

        outState.putBoolean(
                "calculationCompleted",
                calculationCompleted
        );

        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onRestoreInstanceState(
            Bundle savedInstanceState) {

        super.onRestoreInstanceState(savedInstanceState);

        if (savedInstanceState.getBoolean(
                "calculationCompleted",
                false
        )) {

            calculateRentalCost(false);
        }
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private String getInput(EditText field) {

        return field.getText()
                .toString()
                .trim();
    }

    private boolean isValidAmount(String value) {

        return value.matches(
                "[0-9]+(\\.[0-9]{1,2})?"
        );
    }

    private BigDecimal getOptionalAmount(
            String value) {

        if (value.isEmpty()) {

            return BigDecimal.ZERO;
        }

        return new BigDecimal(value);
    }

    private String formatMoney(BigDecimal amount) {

        NumberFormat formatter =
                NumberFormat.getNumberInstance(Locale.US);

        formatter.setMinimumFractionDigits(2);

        formatter.setMaximumFractionDigits(2);

        return "RM " + formatter.format(amount);
    }

    private void showError(
            EditText field,
            String message) {

        field.setError(message);

        field.requestFocus();

        layoutResults.setVisibility(View.GONE);

        calculationCompleted = false;
    }

    private void hideKeyboard() {

        View currentView = getCurrentFocus();

        if (currentView != null) {

            InputMethodManager keyboard =
                    (InputMethodManager)
                            getSystemService(
                                    INPUT_METHOD_SERVICE
                            );

            if (keyboard != null) {

                keyboard.hideSoftInputFromWindow(
                        currentView.getWindowToken(),
                        0
                );
            }

            currentView.clearFocus();
        }
    }
}