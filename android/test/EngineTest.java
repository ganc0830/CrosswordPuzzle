package com.gc.crossword;

import com.gc.crossword.Engine.Board;
import com.gc.crossword.Engine.Game;
import com.gc.crossword.Engine.Word;

import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Standalone CLI regression suite. Supply the path to the original desktop puzzles.txt. */
public final class EngineTest {
    private static final Pattern NON_LETTER = Pattern.compile("[^A-Z]+");
    private static final Pattern ENGLISH = Pattern.compile("[ -~]+");
    private static final Map<String, Integer> first = new HashMap<>();
    private static final Set<String> puzzles = new HashSet<>();
    private static int level, cells, crossings, entries;

    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError("Level " + level + " | " + message);
    }

    private static int examine(Board b) {
        require(b.width <= 45 && b.height <= 22 && !b.title.isEmpty(), "board bounds and title");
        require(b.words.length == 8 && b.key.length == b.height * Engine.STRIDE, "grid size");
        String[] answers = new String[b.words.length];
        int[] across = new int[b.key.length];
        int[] down = new int[b.key.length];
        int[] start = new int[b.key.length];
        int count = 0, number = 0;
        for (int i = 0; i < b.words.length; i++) {
            Word w = b.words[i];
            answers[i] = w.answer;
            first.putIfAbsent(w.answer, b.index);
            entries++;
            require(ENGLISH.matcher(w.clue).matches(), "English clue");
            String[] tokens = NON_LETTER.split(w.clue.toUpperCase(Locale.ROOT));
            require(!Arrays.asList(tokens).contains(w.answer), "clue contains answer");
            int origin = w.cells[0];
            if (start[origin] == 0) start[origin] = ++number;
            require(w.number == start[origin], "shared starting number");
            int[] labels = w.down ? down : across;
            for (int j = 0; j < w.cells.length; j++) {
                int c = w.cells[j];
                require(c == origin + j * (w.down ? 64 : 1) && w.indexOf(c) == j, "word coordinates");
                require(c % 64 < b.width && b.key[c] == w.answer.charAt(j), "cell letters");
                require(labels[c] == 0, "overlapping words in one direction");
                labels[c] = i + 1;
            }
        }
        require(Arrays.equals(start, b.numbers), "board numbers");
        Arrays.sort(answers);
        require(puzzles.add(Arrays.toString(answers)), "repeated board");

        Game game = new Game(b, null);
        int connected = 1;
        for (int pass = 0; pass < b.words.length; pass++) {
            for (int i = 0; i < b.words.length; i++) {
                if ((connected & (1 << i)) == 0) continue;
                for (int c : b.words[i].cells) {
                    if (across[c] != 0) connected |= 1 << (across[c] - 1);
                    if (down[c] != 0) connected |= 1 << (down[c] - 1);
                }
            }
        }
        require(connected == (1 << b.words.length) - 1, "disconnected board");
        for (int c = 0; c < b.key.length; c++) {
            if (b.key[c] == 0) continue;
            count++;
            require(b.key[c] >= 'A' && b.key[c] <= 'Z', "alphabet");
            if (c + 1 < b.key.length && b.key[c + 1] != 0)
                require(across[c] != 0 && across[c] == across[c + 1], "unclued horizontal pair");
            if (c + 64 < b.key.length && b.key[c + 64] != 0)
                require(down[c] != 0 && down[c] == down[c + 64], "unclued vertical pair");
            game.pick(c);
            require(game.cursor() == c, "tap");
            int previous = game.selected;
            game.pick(c);
            if (across[c] != 0 && down[c] != 0) {
                crossings++;
                int other = previous == across[c] - 1 ? down[c] - 1 : across[c] - 1;
                require(game.selected == other && game.cursor() == c, "turn at a crossing");
                game.pick(c);
                require(game.selected == previous && game.cursor() == c, "turn back");
            } else {
                require(game.selected == previous && game.cursor() == c, "retap a single word");
            }
        }
        cells += count;
        return count;
    }

    private static Game reload(Game old) {
        String saved = old.save();
        Game loaded = new Game(old.board, saved);
        require(saved.equals(loaded.save()) && Arrays.equals(old.errors, loaded.errors)
                && Arrays.equals(old.ink, loaded.ink), "save/load mismatch");
        return loaded;
    }

    private static void play(Board b, int count) {
        Game game = new Game(b, "");
        String initial = game.save();
        require(game.best == -1 && !game.done() && game.count() == 0, "initial state");
        game.next(-1);
        require(game.selected == 7, "previous wrap");
        game.next(1);
        game.type('#');
        game.pick(-1);
        game.pick(b.key.length);
        game.select(b.words.length);
        require(game.save().equals(initial), "next wrap and invalid input");
        int start = game.cursor();
        char wrong = b.key[start] == 'Z' ? 'X' : 'Z';
        game.type(wrong);
        require(game.check() == 1 && game.errors[start] && game.cursor() == start, "check and focus");
        game = reload(game);
        game.erase();
        require(game.save().equals(initial), "erase marked error");
        game.type('a');
        require(game.ink[start] == 'A' && game.offset == 1, "lowercase input");
        game.erase();
        require(game.save().equals(initial), "backspace");
        for (int i = 0; i < count; i++) {
            require(game.hint() != null && game.hints == i + 1, "single-letter hint");
            if (i == count / 2) game = reload(game);
        }
        require(game.done() && game.best == count && game.count() == 8 && game.check() == 0,
                "completion using hints");
        game = reload(game);
        game.restart();
        require(!game.done() && game.hints == 0 && game.best == count, "restart retains best");
        game = reload(game);
        for (int i = 0; i < b.words.length; i++) {
            game.select(i);
            require(game.active() == b.words[i] && game.offset == 0, "clue jumps to first cell");
            for (char c : b.words[i].answer.toCharArray()) game.type(c);
            require(game.solved(b.words[i]), "full-word typing including crossings");
        }
        require(game.done() && game.count() == 8 && game.best == 0, "unassisted finish");
        game = reload(game);
        String solved = game.save();
        game.erase();
        game.type(wrong);
        require(game.hint() == null && solved.equals(game.save()), "solved board is locked");
        game.restart();
        game.hint();
        require(game.best == 0 && !game.done(), "retain zero-hint record");
    }

    private static void edgeCases(Engine engine) throws IOException {
        Board b = engine.board(0);
        require(b.difficulty == 50 && b.title.equals("早餐时间") && b.words[0].answer.equals("MILK")
                && b.words[0].down && b.words[0].cells[0] == 4, "first board metadata");
        require(engine.find("  Míl-k!  ") == 0 && engine.find("nÉw—yörk!") == first.get("NEWYORK"),
                "case, accents and punctuation");
        require(engine.find(null) == -1 && engine.find("--") == -1 && engine.find("XXZZYYQQ") == -1,
                "missing answer");
        Game g = new Game(b, null);
        String initial = g.save();
        g.hint();
        g.next(1);
        String saved = g.save();
        for (String broken : new String[] {saved.substring(1), saved + "A", saved.replace(":1:", ":88:"),
                saved.replace(":1:", ":oops:"), saved.substring(0, saved.length() - 1) + "?",
                new String(new char[10000])}) {
            require(new Game(b, broken).save().equals(initial), "broken save ignored");
        }
        Board other = engine.board(1);
        require(new Game(other, saved).save().equals(new Game(other, null).save()), "wrong board ignored");
        String sample = "\ufeff#100|0|例子\r\n0 0 0 ABC First clue\r\n#105|1|二\r\n0 0 1 DEF Last clue";
        Engine small = new Engine(new ByteArrayInputStream(sample.getBytes(StandardCharsets.UTF_8)));
        require(small.size() == 2 && small.board(0).title.equals("例子") && small.find("def") == 1,
                "BOM, CRLF and unterminated line");
    }

    public static void main(String[] args) throws IOException {
        Engine engine;
        try (FileInputStream input = new FileInputStream(args.length > 0 ? args[0] : "src/puzzles.txt")) {
            engine = new Engine(input);
        }
        require(engine.size() == 5000, "level count");
        int difficulty = -1;
        for (int i = 0; i < engine.size(); i++) {
            level = i + 1;
            Board b = engine.board(i);
            require(b.index == i && b.difficulty >= difficulty, "difficulty order");
            difficulty = b.difficulty;
            play(b, examine(b));
        }
        require(entries == 40000 && first.size() == 33956, "answer counts");
        require(cells == 281160 && crossings == 37320, "cell counts");
        for (Map.Entry<String, Integer> answer : first.entrySet()) {
            level = answer.getValue() + 1;
            require(engine.find(answer.getKey()) == level - 1, "earliest hit for " + answer.getKey());
        }
        level = 1;
        edgeCases(engine);
        System.out.printf(Locale.ROOT, "PASS %d distinct boards in difficulty order, %d entries, "
                + "%d unique answers, %d cells, %d crossings. Navigation, typing, hints, errors, "
                + "completion, restart, records, save/load, recovery and search.%n",
                puzzles.size(), entries, first.size(), cells, crossings);
    }
}
