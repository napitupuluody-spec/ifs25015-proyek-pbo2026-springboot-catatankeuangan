package org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Formatting and chart-scale helpers for the boarding-house dashboard and reports.
 */
public class KosPresenter {

    private static final String[] MONTH_SHORT = {
            "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    };
    private static final String[] MONTH_LONG = {
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    };
    private static final Locale ID = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy", ID);
    private static final int AXIS_INTERVALS = 4;
    private static final long EMPTY_CHART_CEILING = 1_000_000L;

    /**
     * Short Indonesian month name.
     *
     * @param month month number, 1-12
     * @return e.g. {@code "Des"}
     */
    public String monthShort(int month) {
        return MONTH_SHORT[month - 1];
    }

    /**
     * Month and year such as {@code "Desember 2026"}.
     *
     * @param month year and month
     * @return formatted label
     */
    public String monthYear(YearMonth month) {
        return MONTH_LONG[month.getMonthValue() - 1] + " " + month.getYear();
    }

    /**
     * Month and year of a date such as {@code "Desember 2026"}.
     *
     * @param date any date in the month
     * @return formatted label
     */
    public String monthYear(LocalDate date) {
        return monthYear(YearMonth.from(date));
    }

    /**
     * Formats an amount in Indonesian style, e.g. {@code Rp 3.000.000}.
     *
     * @param amount amount in Rupiah
     * @return formatted Rupiah text
     */
    public String formatRupiah(long amount) {
        return "Rp " + NumberFormat.getIntegerInstance(ID).format(amount);
    }

    /**
     * Formats a date such as {@code 15 Des 2026}.
     *
     * @param date date to format
     * @return formatted date
     */
    public String formatDate(LocalDate date) {
        return DATE_FORMATTER.format(date);
    }

    /**
     * Formats a year-over-year change.
     *
     * @param percent percent change, or {@code null} when there is no previous data
     * @return {@code "-"} for null, otherwise e.g. {@code "↑ 212%"}, {@code "↓ 12%"} or {@code "0%"}
     */
    public String formatChange(Double percent) {
        if (percent == null) {
            return "-";
        }
        long rounded = Math.round(percent);
        if (rounded > 0) {
            return "↑ " + rounded + "%";
        }
        return rounded < 0 ? "↓ " + (-rounded) + "%" : "0%";
    }

    /**
     * Picks a "nice" upper bound for a chart axis that has four equal intervals.
     *
     * @param maxValue largest value that must fit
     * @return a ceiling that is at least {@code maxValue} (1,000,000 for an empty chart)
     */
    public long chartCeiling(long maxValue) {
        if (maxValue <= 0) {
            return EMPTY_CHART_CEILING;
        }
        double rawStep = maxValue / (double) AXIS_INTERVALS;
        double magnitude = Math.pow(10, Math.floor(Math.log10(rawStep)));
        double residual = rawStep / magnitude;
        double niceStep;
        if (residual <= 1) {
            niceStep = 1;
        } else if (residual <= 2) {
            niceStep = 2;
        } else if (residual <= 2.5) {
            niceStep = 2.5;
        } else if (residual <= 5) {
            niceStep = 5;
        } else {
            niceStep = 10;
        }
        return Math.round(niceStep * magnitude * AXIS_INTERVALS);
    }

    /**
     * Axis tick values from the top of the chart to zero.
     *
     * @param ceiling chart ceiling
     * @return five values, highest first
     */
    public List<Long> axisTicks(long ceiling) {
        List<Long> ticks = new ArrayList<>();
        for (int i = AXIS_INTERVALS; i >= 0; i--) {
            ticks.add(ceiling * i / AXIS_INTERVALS);
        }
        return ticks;
    }

    /**
     * Bar height as a percentage of the chart ceiling.
     *
     * @param value   bar value
     * @param ceiling chart ceiling
     * @return value between 0 and 100
     */
    public double barPercent(long value, long ceiling) {
        if (ceiling <= 0) {
            return 0;
        }
        return Math.min(100.0, value * 100.0 / ceiling);
    }

    /**
     * Compact Rupiah text for axis labels: {@code 500 rb}, {@code 1 jt}, {@code 2,5 jt}.
     *
     * @param amount amount in Rupiah
     * @return compact text
     */
    public String formatCompact(long amount) {
        if (amount >= 1_000_000L) {
            return trimDecimal(amount / 1_000_000.0) + " jt";
        }
        if (amount >= 1_000L) {
            return trimDecimal(amount / 1_000.0) + " rb";
        }
        return String.valueOf(amount);
    }

    private static String trimDecimal(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }
        return String.format(ID, "%.1f", value);
    }
}
