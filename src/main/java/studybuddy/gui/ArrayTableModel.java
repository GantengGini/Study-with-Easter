package studybuddy.gui;

import javax.swing.table.AbstractTableModel;

/**
 * Table model backed by a plain 2-D Object array (no Vector/ArrayList), so the
 * GUI tables follow the same "plain arrays only" rule as the backend.
 */
public class ArrayTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;

    private final String[] columns;
    private Object[][] rows = new Object[0][0];
    private int editableColumn = -1;

    /**
     * @param columns column headings
     */
    public ArrayTableModel(String... columns) {
        this.columns = columns;
    }

    /**
     * Replaces all rows and refreshes the table.
     *
     * @param rows new data, one inner array per row
     */
    public void setRows(Object[][] rows) {
        this.rows = rows;
        fireTableDataChanged();
    }

    /** Allows one column (e.g. a checkbox) to be edited by the user. */
    public void setEditableColumn(int column) {
        this.editableColumn = column;
    }

    @Override
    public int getRowCount() {
        return rows.length;
    }

    @Override
    public int getColumnCount() {
        return columns.length;
    }

    @Override
    public String getColumnName(int column) {
        return columns[column];
    }

    @Override
    public Object getValueAt(int row, int column) {
        return rows[row][column];
    }

    @Override
    public Class<?> getColumnClass(int column) {
        if (rows.length > 0 && rows[0][column] != null) {
            return rows[0][column].getClass();
        }
        return Object.class;
    }

    @Override
    public boolean isCellEditable(int row, int column) {
        return column == editableColumn;
    }

    @Override
    public void setValueAt(Object value, int row, int column) {
        rows[row][column] = value;
        fireTableCellUpdated(row, column);
    }
}
