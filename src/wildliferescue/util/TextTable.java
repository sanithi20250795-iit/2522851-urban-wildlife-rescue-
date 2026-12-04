package wildliferescue.util;

import java.util.List;

/** Draws a simple aligned text table (borders and padded columns) for the console. */
public final class TextTable {
    private TextTable() { }

    public static String render(List<String> headers, List<List<String>> rows) {
        int cols = headers.size();
        int[] width = new int[cols];
        for (int c = 0; c < cols; c++) width[c] = headers.get(c).length();
        for (List<String> row : rows) {
            for (int c = 0; c < cols; c++) width[c] = Math.max(width[c], row.get(c).length());
        }
        StringBuilder sb = new StringBuilder();
        String line = border(width);
        sb.append(line).append('\n').append(row(headers, width)).append('\n').append(line).append('\n');
        for (List<String> r : rows) sb.append(row(r, width)).append('\n');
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

    private static String row(List<String> cells, int[] width) {
        StringBuilder sb = new StringBuilder("|");
        for (int c = 0; c < width.length; c++) {
            sb.append(' ').append(cells.get(c));
            for (int i = cells.get(c).length(); i < width[c]; i++) sb.append(' ');
            sb.append(" |");
        }
        return sb.toString();
    }
}
