package com.gc.crossword;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;

/** Offline puzzle data and play rules, independent of the Android view and save location. */
public final class Engine {
    public static final int STRIDE = 64;
    private final byte[] source;
    private final int[] starts;
    // Each entry holds the Java string hash of an answer and the board index.
    // Sorting also orders repeated answers by their first appearance.
    private final long[] lookup;

    /** The caller owns the stream. The index retains no Word or Board instances. */
    public Engine(InputStream utf8) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(3 * 1024 * 1024);
        byte[] buffer = new byte[16384];
        for (int n; (n = utf8.read(buffer)) != -1;) bytes.write(buffer, 0, n);
        source = bytes.toByteArray();
        int[] headers = new int[5001];
        long[] answers = new long[40000];
        int count = 0, entries = 0;
        int pos = source.length >= 3 && source[0] == (byte) 0xef &&
                source[1] == (byte) 0xbb && source[2] == (byte) 0xbf ? 3 : 0;
        while (pos < source.length) {
            int start = pos;
            while (pos < source.length && source[pos] != '\n') pos++;
            int end = pos++;
            if (end > start && source[end - 1] == '\r') end--;
            if (start == end) continue;
            if (source[start] == '#') {
                if (count + 1 == headers.length) headers = Arrays.copyOf(headers, headers.length * 2);
                headers[count++] = start;
            } else {
                // Only read column four. Answers are ASCII A-Z; the title and clue may be UTF-8.
                int i = start, spaces = 0;
                while (i < end && spaces < 3) if (source[i++] == ' ') spaces++;
                if (count == 0 || spaces != 3 || i >= end || source[i] == ' ')
                    throw new IOException("Invalid puzzle row at byte " + start);
                int hash = 0;
                while (i < end && source[i] != ' ') {
                    int ch = source[i++];
                    if (ch < 'A' || ch > 'Z') throw new IOException("Invalid answer on board " + count);
                    hash = 31 * hash + ch;
                }
                if (i + 1 >= end) throw new IOException("Missing clue on board " + count);
                if (entries == answers.length) answers = Arrays.copyOf(answers, entries * 2);
                answers[entries++] = ((long) hash << 32) | (count - 1);
            }
        }
        if (count == 0 || entries == 0) throw new IOException("Missing puzzle data");
        headers[count] = source.length;
        starts = Arrays.copyOf(headers, count + 1);
        lookup = entries == answers.length ? answers : Arrays.copyOf(answers, entries);
        Arrays.sort(lookup);
    }

    public int size() { return starts.length - 1; }

    public Board board(int index) {
        if (index < 0 || index >= size()) throw new IndexOutOfBoundsException("Board " + index);
        String raw = new String(source, starts[index], starts[index + 1] - starts[index],
                StandardCharsets.UTF_8);
        return new Board(index, raw);
    }

    public static String normalize(String text) {
        if (text == null) return "";
        String raw = Normalizer.normalize(text, Normalizer.Form.NFKD).toUpperCase(Locale.ROOT);
        StringBuilder answer = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c >= 'A' && c <= 'Z') answer.append(c);
        }
        return answer.toString();
    }

    /** Return the first board containing the exact normalized spelling, or -1 if absent. */
    public int find(String query) {
        String key = normalize(query);
        if (key.isEmpty() || key.length() > STRIDE) return -1;
        int hash = key.hashCode();
        int lo = 0, hi = lookup.length;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if ((int) (lookup[mid] >> 32) < hash) lo = mid + 1;
            else hi = mid;
        }
        // A hash match is only a candidate. Compare the spelling to handle collisions.
        for (int i = lo; i < lookup.length && (int) (lookup[i] >> 32) == hash; i++) {
            int id = (int) lookup[i];
            for (Word w : board(id).words) if (w.answer.equals(key)) return id;
        }
        return -1;
    }

    public static final class Word {
        public final int number;
        public final boolean down;
        public final String answer, clue;
        public final int[] cells;

        private Word(int number, boolean down, int first, String answer, String clue) {
            this.number = number;
            this.down = down;
            this.answer = answer;
            this.clue = clue;
            this.cells = new int[answer.length()];
            for (int i = 0; i < cells.length; i++) cells[i] = first + i * (down ? STRIDE : 1);
        }

        public int indexOf(int cell) {
            int delta = cell - cells[0];
            if (delta < 0 || (down && delta % STRIDE != 0)) return -1;
            int index = down ? delta / STRIDE : delta;
            return index < cells.length ? index : -1;
        }
    }

    public static final class Board {
        public final String title;
        public final int difficulty, width, height, index;
        public final Word[] words;
        public final char[] key;
        public final int[] numbers;
        private final int[] occupied;
        private final String stamp;

        private Board(int index, String raw) {
            this.index = index;
            String[] lines = raw.trim().split("[\\r\\n]+");
            String[] meta = lines[0].substring(1).split("[|]", 3);
            if (meta.length != 3 || lines.length < 2) throw new IllegalArgumentException("Header " + index);
            difficulty = Integer.parseInt(meta[0]);
            title = meta[2];
            words = new Word[lines.length - 1];
            int maxX = 0, maxY = 0, number = 0;
            for (int i = 0; i < words.length; i++) {
                String[] fields = lines[i + 1].split(" ", 5);
                int x = Integer.parseInt(fields[0]), y = Integer.parseInt(fields[1]);
                boolean down = fields[2].equals("1");
                int length = fields[3].length();
                if (x < 0 || y < 0 || x >= STRIDE || y >= STRIDE || length < 1 ||
                        (down ? y : x) + length > STRIDE || (!down && !fields[2].equals("0")))
                    throw new IllegalArgumentException("Coordinates on board " + index);
                maxX = Math.max(maxX, x + (down ? 1 : length));
                maxY = Math.max(maxY, y + (down ? length : 1));
                int first = y * STRIDE + x, label = 0;
                for (int j = 0; j < i; j++)
                    if (words[j].cells[0] == first) label = words[j].number;
                words[i] = new Word(label == 0 ? ++number : label, down, first, fields[3], fields[4]);
            }
            width = maxX;
            height = maxY;
            key = new char[height * STRIDE];
            numbers = new int[key.length];
            int used = 0;
            for (Word w : words) {
                numbers[w.cells[0]] = w.number;
                for (int i = 0; i < w.cells.length; i++) {
                    int cell = w.cells[i];
                    char c = w.answer.charAt(i);
                    if (key[cell] == 0) used++;
                    else if (key[cell] != c) throw new IllegalArgumentException("Crossing on board " + index);
                    key[cell] = c;
                }
            }
            occupied = new int[used];
            int pos = 0;
            for (int i = 0; i < key.length; i++) if (key[i] != 0) occupied[pos++] = i;
            stamp = "v1/" + index + "/" + Integer.toHexString(Arrays.hashCode(key));
        }
    }

    public static final class Game {
        public final Board board;
        public final char[] ink;
        public final boolean[] errors;
        public int selected, offset, hints, best = -1;

        public Game(Board board, String save) {
            this.board = board;
            ink = new char[board.key.length];
            errors = new boolean[ink.length];
            if (save != null && !save.isEmpty()) restore(save);
        }

        public Word active() { return board.words[selected]; }
        public int cursor() { return active().cells[offset]; }
        public boolean solved(Word w) {
            for (int cell : w.cells) if (ink[cell] != board.key[cell]) return false;
            return true;
        }
        public int count() {
            int n = 0;
            for (Word w : board.words) if (solved(w)) n++;
            return n;
        }
        public boolean done() {
            for (Word w : board.words) if (!solved(w)) return false;
            return true;
        }

        public void select(int wordIndex) {
            if (wordIndex < 0 || wordIndex >= board.words.length) return;
            selected = wordIndex;
            offset = 0;
        }

        /** A tap inside the active word keeps its direction. Retap a crossing to turn. */
        public void pick(int cell) {
            if (cell < 0 || cell >= ink.length || board.key[cell] == 0) return;
            int at = active().indexOf(cell);
            if (at >= 0 && at != offset) {
                offset = at;
                return;
            }
            for (int i = 0; i < board.words.length; i++) {
                if (i == selected) continue;
                int pos = board.words[i].indexOf(cell);
                if (pos >= 0) {
                    selected = i;
                    offset = pos;
                    return;
                }
            }
        }

        public void next(int step) {
            int n = board.words.length;
            select((selected + step % n + n) % n);
        }

        private void nextUnsolved() {
            for (int i = 1; i < board.words.length; i++) {
                int j = (selected + i) % board.words.length;
                if (!solved(board.words[j])) {
                    select(j);
                    return;
                }
            }
        }

        public void type(char c) {
            if (c >= 'a' && c <= 'z') c -= 'a' - 'A';
            if (c < 'A' || c > 'Z' || done()) return;
            int cell = cursor();
            ink[cell] = c;
            errors[cell] = false;
            if (offset + 1 < active().cells.length) offset++;
            else if (solved(active())) nextUnsolved();
            if (done() && (best < 0 || hints < best)) best = hints;
        }

        public void erase() {
            if (done()) return;
            if (ink[cursor()] == 0 && offset > 0) offset--;
            int cell = cursor();
            ink[cell] = 0;
            errors[cell] = false;
        }

        public Word hint() {
            if (done()) return null;
            if (solved(active())) nextUnsolved();
            Word w = active();
            for (int i = 0; i < w.cells.length; i++) {
                int target = (offset + i) % w.cells.length;
                int cell = w.cells[target];
                if (ink[cell] == board.key[cell]) continue;
                offset = target;
                if (hints < Integer.MAX_VALUE) hints++;
                type(board.key[cell]);
                if (active() == w && solved(w)) nextUnsolved();
                return w;
            }
            return null;
        }

        public int check() {
            int n = 0;
            for (int cell : board.occupied) {
                errors[cell] = ink[cell] != 0 && ink[cell] != board.key[cell];
                if (errors[cell] && ++n == 1 && cursor() != cell) pick(cell);
            }
            return n;
        }

        public void restart() {
            selected = offset = hints = 0;
            Arrays.fill(ink, (char) 0);
            Arrays.fill(errors, false);
        }

        /** Serialize only occupied cells, in row order. Lowercase denotes a marked error. */
        public String save() {
            StringBuilder s = new StringBuilder(board.stamp);
            s.append(':').append(selected).append(':').append(offset).append(':')
                    .append(hints).append(':').append(best).append(':');
            for (int cell : board.occupied) {
                char c = ink[cell];
                s.append(c == 0 ? '.' : errors[cell] ? Character.toLowerCase(c) : c);
            }
            return s.toString();
        }

        private void restore(String save) {
            if (save.length() > board.occupied.length + 80) return;
            String[] fields = save.split(":", -1);
            if (fields.length != 6 || !fields[0].equals(board.stamp) ||
                    fields[5].length() != board.occupied.length) return;
            int word, letter, used, record;
            try {
                word = Integer.parseInt(fields[1]);
                letter = Integer.parseInt(fields[2]);
                used = Integer.parseInt(fields[3]);
                record = Integer.parseInt(fields[4]);
            } catch (NumberFormatException badSave) {
                return;
            }
            if (word < 0 || word >= board.words.length || letter < 0 ||
                    letter >= board.words[word].cells.length || used < 0 || record < -1) return;
            for (int i = 0; i < board.occupied.length; i++) {
                char c = fields[5].charAt(i);
                if (c != '.' && !(c >= 'A' && c <= 'Z') && !(c >= 'a' && c <= 'z')) return;
            }
            selected = word;
            offset = letter;
            hints = used;
            best = record;
            for (int i = 0; i < board.occupied.length; i++) {
                int cell = board.occupied[i];
                char c = fields[5].charAt(i);
                if (c == '.') continue;
                ink[cell] = Character.toUpperCase(c);
                errors[cell] = c != ink[cell] && ink[cell] != board.key[cell];
            }
            if (done() && (best < 0 || hints < best)) best = hints;
        }
    }
}
