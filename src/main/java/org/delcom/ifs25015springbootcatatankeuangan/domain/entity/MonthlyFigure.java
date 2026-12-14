package org.delcom.ifs25015springbootcatatankeuangan.domain.entity;

/**
 * Income and expense of one calendar month.
 *
 * @param month   month number, 1-12
 * @param income  total income
 * @param expense total expense
 */
public record MonthlyFigure(int month, long income, long expense) {

    /**
     * Income minus expense.
     *
     * @return net amount of the month
     */
    public long net() {
        return income - expense;
    }
}
