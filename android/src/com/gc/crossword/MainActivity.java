package com.gc.crossword;

import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.io.InputStream;
import java.util.*;

public final class MainActivity extends Screen {
    static final String[] TIERS = {"初学者","大学四级","大学六级","雅思","托福"};
    enum Page { BOARD, LEVELS, CLUES, REVIEW, ABC, OPTIONS, RESTART }
    Page current;
    Engine engine;
    Engine.Game game;
    SharedPreferences profile, mistakes;
    StringBuilder passed;
    BoardView board;
    TextView counter, progress, direction, clue, zoom, feedback, entry;
    ScrollView clueScroll;
    LinearLayout toolRow, lower;
    boolean completed;
    int alphabet, reviewPos;
    ArrayList<String> queue;
    String typed = "", note = "";

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        install();
        try (InputStream data = getAssets().open("puzzles.txt")) {
            engine = new Engine(data);
        } catch (Exception badData) {
            put(page(), label("未能读取离线题库，请重新安装完整版本。", 16, TEXT, false), FILL, WRAP, 0);
            return;
        }
        profile = getSharedPreferences("profile", MODE_PRIVATE);
        mistakes = getSharedPreferences("review", MODE_PRIVATE);
        passed = new StringBuilder(profile.getString("passed", ""));
        while (passed.length() < engine.size()) passed.append('0');
        open(profile.getInt("last", 0));
    }

    SharedPreferences chunk(int index) {
        return getSharedPreferences("levels-" + index / 100, MODE_PRIVATE);
    }

    void open(int index) {
        if (index < 0 || index >= engine.size()) index = 0;
        game = new Engine.Game(engine.board(index), chunk(index).getString("b" + index, ""));
        profile.edit().putInt("last", index).apply();
        show(Page.BOARD);
    }

    void save() {
        int i = game.board.index;
        chunk(i).edit().putString("b" + i, game.save()).apply();
        if (game.best >= 0 && passed.charAt(i) != '1') {
            passed.setCharAt(i, '1');
            profile.edit().putString("passed", passed.toString()).apply();
        }
    }

    int total(int start, int end) {
        int n = 0;
        for (int i = start; i < end; i++) if (passed.charAt(i) == '1') n++;
        return n;
    }

    void show(Page p) {
        current = p;
        LinearLayout body = page();
        if (p == Page.BOARD) {
            play(body);
            return;
        }
        String[] titles = {"","选择关卡","全部线索","错词本","字母练习","玩法与设置","重练本关"};
        LinearLayout header = put(body, box(false), FILL, 48, 0);
        put(header, label(titles[p.ordinal()], 24, TEXT, true), 0, FILL, 1);
        put(header, button("返回字格", WHITE, this::back), 96, 40, 0);
        space(body, 8);
        switch (p) {
            case LEVELS: levels(scroll(body)); break;
            case CLUES: clues(scroll(body)); break;
            case REVIEW: case ABC: practice(body); break;
            case OPTIONS: case RESTART: options(scroll(body)); break;
            default: break;
        }
    }

    void back() { show(Page.BOARD); }

    @Override public void onBackPressed() {
        if (current != null && current != Page.BOARD) back();
        else super.onBackPressed();
    }

    @Override public void onConfigurationChanged(Configuration config) {
        super.onConfigurationChanged(config);
        if (current != null) show(current);
    }

    void play(LinearLayout body) {
        LinearLayout header = put(body, box(false), FILL, compact ? 45 : 56, 0);
        ImageView brand = put(header, new ImageView(this), compact ? 30 : 36, compact ? 30 : 36, 0);
        if (getApplicationInfo().icon != 0) brand.setImageResource(getApplicationInfo().icon);
        space(header, 8);
        LinearLayout name = put(header, box(true), 0, FILL, 1);
        put(name, label("纵横词格", tiny ? 17 : 20, TEXT, true), FILL, WRAP, 0);
        progress = put(name, label("", 11, DIM, false), FILL, WRAP, 0);
        put(header, button("关卡", WHITE, () -> show(Page.LEVELS)), tiny ? 50 : 62, 38, 0);
        space(header, 5);
        put(header, button("错词本", WHITE, this::review), tiny ? 60 : 75, 38, 0);
        space(header, 5);
        put(header, button("···", WHITE, () -> show(Page.OPTIONS)), 38, 38, 0)
                .setContentDescription("更多玩法和设置");
        space(body, compact ? 4 : 10);
        LinearLayout area = put(body, box(!wide), FILL, 0, 1);
        LinearLayout paper = put(area, box(true), wide ? 0 : FILL, wide ? FILL : 0, 1);
        card(paper, compact ? 5 : 10);
        LinearLayout top = put(paper, box(false), FILL, compact ? 31 : 41, 0);
        top.setPadding(dp(5),0,dp(5),0);
        int n = game.board.index;
        TextView title = put(top, label(game.board.title, compact ? 16 : 19, TEXT, true), 0, FILL, 1);
        title.setSingleLine();
        title.setEllipsize(TextUtils.TruncateAt.END);
        put(top, label(TIERS[n/1000] + "  ·  第 " + (n+1) + " 关", tiny ? 11 : 13, DIM, false), WRAP, FILL, 0);
        space(top, 8);
        counter = put(top, label("", 13, LINK, true), WRAP, FILL, 0);
        board = put(paper, new BoardView(this, game), FILL, 0, 1);
        space(paper, 3);
        toolRow = put(paper, box(false), FILL, compact ? 36 : 42, 0);
        space(area, compact ? 6 : 10);
        LinearLayout panel = put(area, box(true), wide ? 0 : FILL, wide ? FILL : WRAP, wide ? 1.06f : 0);
        LinearLayout nav = put(panel, box(false), FILL, wide ? 0 : tiny ? 83 : compact ? 95 : 113, wide ? .7f : 0);
        card(nav, 4);
        TextView previous = put(nav, button("‹", WHITE, () -> next(-1)), 36, FILL, 0);
        previous.setTextSize(29);
        previous.setContentDescription("上一条线索");
        LinearLayout desc = put(nav, box(true), 0, FILL, 1);
        desc.setPadding(0,dp(3),0,dp(3));
        direction = put(desc, label("", 12, LINK, true), FILL, WRAP, 0);
        direction.setGravity(Gravity.CENTER);
        direction.setSingleLine();
        clueScroll = put(desc, new ScrollView(this), FILL, 0, 1);
        clueScroll.setFillViewport(true);
        clue = label("", compact ? 16 : 18, TEXT, true);
        clue.setGravity(Gravity.CENTER);
        clueScroll.addView(clue, FILL, WRAP);
        feedback = put(desc, label("", 11, DIM, false), FILL, WRAP, 0);
        feedback.setGravity(Gravity.CENTER);
        feedback.setSingleLine();
        TextView following = put(nav, button("›", WHITE, () -> next(1)), 36, FILL, 0);
        following.setTextSize(29);
        following.setContentDescription("下一条线索");
        space(panel, compact ? 3 : 7);
        lower = put(panel, box(true), FILL, wide ? 0 : WRAP, wide ? 1 : 0);
        tools();
        refresh("");
    }

    void tools() {
        completed = game.done();
        toolRow.removeAllViews();
        lower.removeAllViews();
        if (completed) {
            LinearLayout recap = put(lower, box(true), FILL, wide ? FILL : tiny ? 126 : compact ? 144 : 171, 0);
            card(recap, 6);
            for (int r = 0; r < 4; r++) {
                LinearLayout pair = put(recap, box(false), FILL, 0, 1);
                for (int j = 0; j < 2; j++) {
                    int i = r * 2 + j;
                    Engine.Word w = game.board.words[i];
                    TextView answer = action(pair, w.number + "   " + w.answer, WHITE, () -> {
                        game.select(i);
                        refresh("");
                    });
                    answer.setTextSize(13);
                    answer.setEllipsize(TextUtils.TruncateAt.END);
                    answer.setContentDescription(w.answer + ", " + w.clue);
                }
            }
        } else keys(lower);
        zoom = action(toolRow, "放大", BG, () -> board.toggleZoom());
        space(toolRow, 5);
        action(toolRow, "线索", BG, () -> show(Page.CLUES));
        space(toolRow, 5);
        if (completed) {
            action(toolRow, "重练", BG, () -> show(Page.RESTART));
            space(toolRow, 5);
            int n = game.board.index + 1;
            action(toolRow, n == engine.size() ? "选关" : "下一关", BLUE, () -> {
                if (n < engine.size()) open(n); else show(Page.LEVELS);
            });
        } else {
            action(toolRow, "提示", PALE, this::hint);
            space(toolRow, 5);
            action(toolRow, "检查", BLUE, this::check);
        }
        zoomLabel();
    }

    void zoomLabel() { zoom.setText(board.unit > board.fit + .5f ? "全图" : "放大"); }

    String info(Engine.Word w) {
        return w.number + (w.down ? "  纵向" : "  横向") + "   ·   " + w.cells.length + " 个字母";
    }

    void refresh(String message) {
        save();
        Engine.Word w = game.active();
        if (completed != game.done()) tools();
        progress.setText("已通关 " + total(0, engine.size()) + " / " + engine.size());
        counter.setText(game.count() + " / " + game.board.words.length);
        direction.setText(completed ? "已通关   ·   最少提示 " + game.best + " 次" : info(w));
        String text = completed ? w.answer + " — " + w.clue : w.clue;
        if (!text.contentEquals(clue.getText())) {
            clue.setText(text);
            clueScroll.scrollTo(0,0);
        }
        feedback.setText(completed ? "点击下方单词，回顾本关线索" : !message.isEmpty() ? message
                : "第 " + (game.offset+1) + " 格   ·   已用提示 " + game.hints + " 次");
        board.follow();
        board.invalidate();
    }

    void hint() {
        Engine.Word w = game.hint();
        if (w != null) {
            mistakes.edit().putString(w.answer, w.clue).apply();
            refresh("已补入一个字母，单词已加入错词本");
        }
    }

    void check() {
        int errors = game.check();
        SharedPreferences.Editor editor = mistakes.edit();
        for (Engine.Word w : game.board.words) {
            for (int c : w.cells) if (game.errors[c]) {
                editor.putString(w.answer, w.clue);
                break;
            }
        }
        editor.apply();
        refresh(errors == 0 ? "已填字母均正确" : errors + " 格有误，相关单词已加入错词本");
    }

    void next(int step) {
        game.next(step);
        refresh("");
    }

    void clues(LinearLayout list) {
        for (int i = 0; i < game.board.words.length; i++) {
            final int index = i;
            Engine.Word w = game.board.words[i];
            LinearLayout row = put(list, box(true), FILL, WRAP, 0);
            click(row, game.selected == i ? PALE : WHITE, 18, () -> {
                game.select(index);
                back();
            });
            row.setPadding(dp(16),dp(13),dp(16),dp(13));
            put(row, label(info(w) + (game.solved(w) ? "    已填对" : ""), 13, LINK, true), FILL, WRAP, 0);
            space(row, 5);
            put(row, label((game.done() ? w.answer + "  ·  " : "") + w.clue, 16, TEXT, false), FILL, WRAP, 0);
            space(list, 8);
        }
    }

    void levels(LinearLayout list) {
        LinearLayout search = put(list, box(false), FILL, 46, 0);
        EditText q = put(search, new EditText(this), 0, FILL, 1);
        q.setSingleLine();
        q.setTextSize(15);
        q.setHint("关号 1–5000 或英文单词");
        q.setHintTextColor(DIM);
        q.setTextColor(TEXT);
        q.setBackground(rounded(WHITE, 12));
        q.setPadding(dp(12),0,dp(10),0);
        q.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        q.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        q.setOnFocusChangeListener((v,f) -> {
            android.graphics.drawable.GradientDrawable bg = rounded(WHITE,12);
            if (f) bg.setStroke(dp(2), 0x550071e3);
            v.setBackground(bg);
        });
        space(search, 8);
        TextView result = put(list, label("可用完整拼写定位单词首次出现的关卡", 12, DIM, false), FILL, 33, 0);
        Runnable locate = () -> {
            String s = q.getText().toString().trim();
            int index = -1;
            boolean number = s.matches("[0-9]+");
            if (number) {
                try { index = Integer.parseInt(s) - 1; } catch (NumberFormatException ignored) {}
            } else index = engine.find(s);
            if (index < 0 || index >= engine.size()) {
                result.setText("未找到，请输入 1–5000 或完整英文单词");
                result.setTextColor(0xffc23228);
                return;
            }
            open(index);
            if (!number) {
                String key = Engine.normalize(s);
                for (int i = 0; i < game.board.words.length; i++)
                    if (game.board.words[i].answer.equals(key)) game.select(i);
                refresh("");
            }
        };
        put(search, button("前往", BLUE, locate), 76, FILL, 0);
        q.setOnEditorActionListener((v,id,e) -> { locate.run(); return true; });
        int n = game.board.index;
        LinearLayout jumps = put(list, box(false), FILL, 42, 0);
        TextView prev = action(jumps, "上一关", WHITE, () -> open(n-1));
        prev.setEnabled(n > 0);
        if (!prev.isEnabled()) prev.setAlpha(.45f);
        space(jumps, 6);
        put(jumps, button("下个未通关", PALE, () -> {
            for (int i = 1; i <= engine.size(); i++) {
                int next = (n + i) % engine.size();
                if (passed.charAt(next) != '1') { open(next); return; }
            }
            result.setText("已完成所有关卡，可以任选一关重练");
        }), 110, FILL, 0);
        space(jumps, 6);
        TextView next = action(jumps, "下一关", WHITE, () -> open(n+1));
        next.setEnabled(n < engine.size()-1);
        if (!next.isEnabled()) next.setAlpha(.45f);
        put(list, label("难度由易到难", 18, TEXT, true), FILL, 49, 0);
        for (int i = 0; i < TIERS.length; i++) {
            int start = 1000*i, end = start + 1000;
            LinearLayout row = put(list, box(false), FILL, 63, 0);
            click(row, n / 1000 == i ? PALE : WHITE, 18, () -> open(start));
            row.setPadding(dp(14),0,dp(14),0);
            LinearLayout words = put(row, box(true), 0, FILL, 1);
            put(words, label(TIERS[i], 17, n / 1000 == i ? LINK : TEXT, true), FILL, WRAP, 0);
            space(words, 3);
            put(words, label("第 " + (start+1) + " – " + end + " 关", 12, DIM, false), FILL, WRAP, 0);
            put(row, label("完成 " + total(start,end) + " / 1000", 13, DIM, false), WRAP, FILL, 0);
            space(row, 12);
            put(row, label("›", 24, LINK, false), WRAP, FILL, 0);
            space(list, 8);
        }
        put(list, label("点按难度从该档首关开始。各关自动保存，重练保留通关记录。", 13, DIM, false), FILL, WRAP, 0);
    }

    void options(LinearLayout list) {
        if (current == Page.RESTART) {
            TextView prompt = label("将清空第 " + (game.board.index+1) + " 关的字母和本次提示计数。已通关记录、最佳成绩及错词本都会保留。", 16, TEXT, false);
            card(prompt, 18);
            put(list, prompt, FILL, WRAP, 0);
            space(list, 16);
            put(list, button("确认重练", BLUE, () -> { game.restart(); back(); }), FILL, 46, 0);
            space(list, 10);
            put(list, button("取消", WHITE, this::back), FILL, 46, 0);
            return;
        }
        put(list, button("字母练习  A–Z", BLUE, () -> { note = ""; show(Page.ABC); }), FILL, 46, 0);
        space(list, 10);
        put(list, button("重练本关", WHITE, () -> show(Page.RESTART)), FILL, 46, 0);
        space(list, 16);
        for (String s : new String[]{
                "读英文线索，点格子后用下方键盘输入。浅蓝是当前词，深蓝是光标。再点交点切换横竖方向，点左右箭头切换线索。",
                "只输入 A–Z，忽略空格和标点。括号里的数字表示各段长度。Unscramble 表示将字母重新排序。长线索可以上下滑动。",
                "点放大或双指缩放，拖动查看其他区域。输入时字格会跟随光标。线索列表可以直接选词。",
                "检查会标红错误字母。相关单词和使用过提示的单词会进入错词本，独立拼对后移出。每关全部填对即可通关。",
                "5,000 关按估算难度排列，分级仅供练习。进度保存在本机，卸载后会清除。\n\n纵横词格  1.1.0  ·  Android"}) {
            TextView text = label(s, 15, TEXT, false);
            text.setLineSpacing(dp(4),1);
            card(text, 15);
            put(list, text, FILL, WRAP, 0);
            space(list, 9);
        }
    }

    void review() {
        queue = new ArrayList<>(mistakes.getAll().keySet());
        Collections.sort(queue);
        reviewPos = 0;
        typed = note = "";
        show(Page.REVIEW);
    }

    void practice(LinearLayout body) {
        boolean abc = current == Page.ABC;
        if (!abc && queue.isEmpty()) {
            TextView empty = label(note.isEmpty() ? "还没有错词。检查时拼错或用过提示的单词会出现在这里。"
                    : "全部拼对了，错词本已清空。", 17, TEXT, true);
            card(empty, 20);
            put(body, empty, FILL, WRAP, 0);
            return;
        }
        LinearLayout area = put(body, box(!wide), FILL, 0, 1);
        LinearLayout pane = put(area, box(true), wide ? 0 : FILL, wide ? FILL : 0, 1);
        card(pane, compact ? 8 : 16);
        String answer = abc ? "" : queue.get(reviewPos);
        String title = abc ? "请按下对应字母   ·   " + (alphabet + 1) + " / 26"
                : "还剩 " + queue.size() + " 词   ·   " + answer.length() + " 个字母";
        put(pane, label(title, 14, LINK, true), FILL, 27, 0);
        LinearLayout sheet = scroll(pane);
        TextView prompt = label(abc ? "" + (char)('A'+alphabet) + "   " + (char)('a'+alphabet)
                : mistakes.getString(answer, ""), abc ? 52 : 20, TEXT, true);
        put(sheet, prompt, FILL, WRAP, 0);
        space(sheet, 10);
        entry = put(sheet, label("", 19, LINK, true), FILL, WRAP, 0);
        entry.setTypeface(android.graphics.Typeface.MONOSPACE);
        feedback = put(sheet, label(note, 14, DIM, false), FILL, WRAP, 0);
        if (!abc) {
            paintEntry();
            LinearLayout actions = put(pane, box(false), FILL, 42, 0);
            action(actions, "看答案", BG, () -> {
                typed = "";
                paintEntry();
                feedback.setText("答案  " + answer);
            });
            space(actions, 4);
            action(actions, "换一词", BG, () -> {
                reviewPos = (reviewPos + 1) % queue.size();
                typed = note = "";
                show(Page.REVIEW);
            });
            space(actions, 4);
            action(actions, "提交", BLUE, this::submit);
        }
        space(area, compact ? 5 : 10);
        keys(area);
    }

    void paintEntry() {
        String answer = queue.get(reviewPos);
        StringBuilder result = new StringBuilder();
        for (int i=0; i<answer.length(); i++) {
            if (i > 0 && i % 10 == 0) result.append('\n');
            result.append(i < typed.length() ? typed.charAt(i) : '_').append(' ');
        }
        entry.setText(result);
    }

    void submit() {
        if (queue.isEmpty()) return;
        if (!typed.equals(queue.get(reviewPos))) {
            feedback.setText("还差一点，检查拼写后再试");
            return;
        }
        mistakes.edit().remove(queue.remove(reviewPos)).apply();
        if (reviewPos >= queue.size()) reviewPos = 0;
        typed = "";
        note = "拼对了，上一词已移出错词本";
        show(Page.REVIEW);
    }

    @Override void input(char letter) {
        if (current == Page.BOARD) {
            if (!game.done()) {
                game.type(letter);
                refresh("");
            }
        } else if (current == Page.ABC) {
            if (letter == 'A' + alphabet) {
                alphabet = (alphabet+1) % 26;
                note = alphabet == 0 ? "已练完全部 26 个字母！" : "正确，继续练习";
                show(Page.ABC);
            } else feedback.setText("再试一次，找到对应的字母");
        } else if (current == Page.REVIEW && !queue.isEmpty()) {
            if (typed.length() < queue.get(reviewPos).length()) typed += letter;
            feedback.setText("");
            paintEntry();
        }
    }

    @Override void erase() {
        if (current == Page.BOARD) {
            if (game.done()) return;
            game.erase();
            refresh("");
        } else if (current == Page.REVIEW && !typed.isEmpty()) {
            typed = typed.substring(0, typed.length()-1);
            paintEntry();
        }
    }

    @Override public boolean onKeyDown(int code, KeyEvent e) {
        if (current != Page.BOARD && current != Page.ABC && current != Page.REVIEW)
            return super.onKeyDown(code,e);
        if (code >= KeyEvent.KEYCODE_A && code <= KeyEvent.KEYCODE_Z) {
            input((char) ('A' + code - KeyEvent.KEYCODE_A));
        } else if (code == KeyEvent.KEYCODE_DEL) erase();
        else if (code == KeyEvent.KEYCODE_ENTER && current == Page.REVIEW) submit();
        else if (current == Page.BOARD && code == KeyEvent.KEYCODE_ENTER) {
            if (!game.done()) check();
            else if (game.board.index+1 < engine.size()) open(game.board.index+1);
            else show(Page.LEVELS);
        } else if (current == Page.BOARD && code == KeyEvent.KEYCODE_SPACE) {
            game.pick(game.cursor());
            refresh("");
        } else if (current == Page.BOARD && code == KeyEvent.KEYCODE_TAB) next(e.isShiftPressed() ? -1 : 1);
        else return super.onKeyDown(code, e);
        return true;
    }
}
