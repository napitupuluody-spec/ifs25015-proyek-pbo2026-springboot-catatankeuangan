package org.delcom.ifs25015springbootcatatankeuangan.framework.view;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;

/**
 * Applies consistent Catatan Keuangan styling to Vaadin {@link Grid} instances.
 */
public final class GridStyles {

    private GridStyles() {
    }

    /**
     * Applies full-size responsive borders and row striping to a grid.
     *
     * @param grid target grid
     * @param <T>  row item type
     */
    public static <T> void apply(Grid<T> grid) {
        grid.addClassName("cashflow-grid");
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_NO_BORDER);
        grid.setWidthFull();
    }
}
