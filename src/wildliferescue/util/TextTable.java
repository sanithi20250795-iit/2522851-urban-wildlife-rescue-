package wildliferescue.util;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws a simple aligned text table (borders and padded columns) for the console.
 * A cell may contain line breaks (\n) to show a list one item per line; when any cell does,
 * a border line is drawn between rows so each row stays easy to tell apart.
 */
public final class TextTable {
    private TextTable() { }

    public static String render(List<String> headers, List<List<String>> rows) {
        int cols = headers.size();
        int[] width = new int[cols];
        boolean multiLine = false;
        for (int c = 0; c < cols; c++) width[c] = headers.get(c).length();
        for (List<String> row : rows) {
            for (int c = 0; c < cols; c++) {
                for (String part : row.get(c).split("\n", -1)) width[c] = Math.max(width[c], part.length());
                if (row.get(c).contains("\n")) multiLine = true;
            }
        }
        StringBuilder sb = new StringBuilder();
        String line = border(width);
        sb.append(line).append('\n');
        appendRow(sb, headers, width);
        sb.append(line).append('\n');
        for (int r = 0; r < rows.size(); r++) {
            appendRow(sb, rows.get(r), width);
            if (multiLine && r < rows.size() - 1) sb.append(line).append('\n');
        }
        sb.append(line);
        return sb.toString();
    }

    private static String border(int[] width) {
        StringBuilder sb = new StringBuilder("+");
        for (int w : width) {
            for (int i = 0; i < w + 2; i++) sb.append('-');
            sb.append('+');
        }
        return sb.toString();
    }

    /** Appends one table row, which is several text lines tall if a cell has line breaks. */
    private static void appendRow(StringBuilder sb, List<String> cells, int[] width) {
        List<String[]> parts = new ArrayList<>();
        int height = 1;
        for (String cell : cells) {
            String[] p = cell.split("\n", -1);
            parts.add(p);
            height = Math.max(height, p.length);
        }
        for (int h = 0; h < height; h++) {
            sb.append('|');
            for (int c = 0; c < width.length; c++) {
                String text = h < parts.get(c).length ? parts.get(c)[h] : "";
                sb.append(' ').append(text);
                for (int i = text.length(); i < width[c]; i++) sb.append(' ');
                sb.append(" |");
            }
            sb.append('\n');
        }
    }
}
