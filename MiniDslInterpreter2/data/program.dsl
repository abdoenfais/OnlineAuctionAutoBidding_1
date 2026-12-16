# ======================================================================
# Mini DSL demo program - finance and engineering calculations
# One statement per line. LET assigns, PRINT shows. '#' starts a comment.
# ======================================================================

# --- 1. Compound interest -------------------------------------------
LET principal = 10000
LET rate = 0.05
LET years = 10
LET amount = principal * (1 + rate) ^ years
PRINT "Final amount after", years, "years:", ROUND(amount, 2)

# --- 2. Conditional tax (IF is an expression) -----------------------
LET taxRate = IF amount > 15000 THEN 0.10 ELSE 0.05
LET tax = ROUND(amount * taxRate, 2)
PRINT "Tax rate:", taxRate, "| Tax due:", tax

# --- 3. Loan monthly payment ----------------------------------------
LET loan = 250000
LET monthlyRate = 0.06 / 12
LET months = 240
LET payment = loan * monthlyRate / (1 - (1 + monthlyRate) ^ -months)
PRINT "Monthly payment:", ROUND(payment, 2)

# --- 4. Engineering with built-in functions -------------------------
LET a = 3
LET b = 4
LET hypotenuse = SQRT(a ^ 2 + b ^ 2)
PRINT "Hypotenuse:", hypotenuse
PRINT "Max / Min / Average:", MAX(a, b, 10), MIN(a, b, 10), AVG(a, b, 10)

# --- 5. Short-circuit: the unused branch is never evaluated ---------
LET divisor = 0
LET safeRatio = IF divisor == 0 THEN 0 ELSE 100 / divisor
PRINT "Safe ratio:", safeRatio

# --- 6. Deliberate errors: the interpreter must survive all of them -
LET crash = 10 / divisor
PRINT "Total with discount:", total * 0.9
LET = 5
PRINT "Unclosed", (1 + 2
PRINT SQRT(-9)
PRINT undefinedFunction(3)
LET value = 12abc
LET ratio = 1.2.3

# --- 7. Execution continues after the errors ------------------------
LET grandTotal = amount + payment * 12 + tax
PRINT "Grand total:", ROUND(grandTotal, 2)
