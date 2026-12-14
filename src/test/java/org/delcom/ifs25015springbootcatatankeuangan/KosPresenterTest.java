package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter.KosPresenter;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KosPresenterTest {

    private final KosPresenter presenter = new KosPresenter();

    @Test
    void formatsMonthNames() {
        assertEquals("Jan", presenter.monthShort(1));
        assertEquals("Mei", presenter.monthShort(5));
        assertEquals("Des", presenter.monthShort(12));
        assertEquals("Desember 2026", presenter.monthYear(YearMonth.of(2026, 12)));
        assertEquals("Maret 2027", presenter.monthYear(LocalDate.of(2027, 3, 15)));
    }

    @Test
    void formatsYearOverYearChange() {
        assertEquals("-", presenter.formatChange(null));
        assertEquals("↑ 212%", presenter.formatChange(212.4));
        assertEquals("↓ 12%", presenter.formatChange(-11.6));
        assertEquals("0%", presenter.formatChange(0.0));
        assertEquals("0%", presenter.formatChange(0.4));
    }

    @Test
    void picksANiceChartCeilingThatAlwaysFitsTheData() {
        assertEquals(1_000_000L, presenter.chartCeiling(0));
        assertEquals(1_000_000L, presenter.chartCeiling(-5));
        assertEquals(4_000_000L, presenter.chartCeiling(4_000_000L));
        assertEquals(4_000_000L, presenter.chartCeiling(3_000_000L));
        assertEquals(4_000_000L, presenter.chartCeiling(2_350_000L));
        assertEquals(8_000_000L, presenter.chartCeiling(5_000_000L));
        assertEquals(10_000_000L, presenter.chartCeiling(9_600_000L));
        assertEquals(20_000_000L, presenter.chartCeiling(16_000_000L));
        assertEquals(1L, presenter.chartCeiling(1));
    }

    @Test
    void buildsAxisTicksAndBarHeights() {
        assertEquals(List.of(4_000_000L, 3_000_000L, 2_000_000L, 1_000_000L, 0L), presenter.axisTicks(4_000_000L));
        assertEquals(0.0, presenter.barPercent(500, 0));
        assertEquals(50.0, presenter.barPercent(2_000_000L, 4_000_000L));
        assertEquals(100.0, presenter.barPercent(9_000_000L, 4_000_000L));
    }

    @Test
    void formatsCompactRupiah() {
        assertEquals("0", presenter.formatCompact(0));
        assertEquals("500", presenter.formatCompact(500));
        assertEquals("1,5 rb", presenter.formatCompact(1_500));
        assertEquals("250 rb", presenter.formatCompact(250_000));
        assertEquals("1 jt", presenter.formatCompact(1_000_000));
        assertEquals("2,5 jt", presenter.formatCompact(2_500_000));
    }

    @Test
    void formatsRupiahAndDatesInIndonesianStyle() {
        assertEquals("Rp 3.000.000", presenter.formatRupiah(3_000_000L));
        assertEquals("Rp 0", presenter.formatRupiah(0));
        assertEquals("Rp 950", presenter.formatRupiah(950));
        String date = presenter.formatDate(LocalDate.of(2026, 12, 15));
        assertEquals(true, date.startsWith("15 ") && date.endsWith(" 2026"), date);
    }
}
