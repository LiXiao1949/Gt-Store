package app.sumi.store;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.BackgroundColorSpan;
import android.text.style.ClickableSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Renders the subset of Markdown/HTML that README files and release notes actually use. */
public final class Markdown {

    private Markdown() {
    }

    public interface LinkHandler {
        void onLink(String url);
    }

    public static void render(Context c, String source, String rawBase, LinearLayout out,
                              final LinkHandler links) {
        Theme t = Theme.get(c);
        if (source == null) return;
        String md = preprocess(source);
        String[] lines = md.split("\n", -1);
        int i = 0;
        boolean first = true;
        while (i < lines.length) {
            String line = lines[i];
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                i++;
                continue;
            }
            // fenced code
            if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
                String fence = trimmed.substring(0, 3);
                StringBuilder code = new StringBuilder();
                i++;
                while (i < lines.length && !lines[i].trim().startsWith(fence)) {
                    code.append(lines[i]).append('\n');
                    i++;
                }
                i++;
                TextView tv = new TextView(c);
                tv.setText(code.toString().trim());
                tv.setTextSize(12.5f);
                tv.setTypeface(Typeface.MONOSPACE);
                tv.setTextColor(t.onSurface);
                tv.setBackground(Core.roundRect(t.surfaceContainerHigh, 10, c));
                tv.setPadding(Core.dpi(c, 12), Core.dpi(c, 10), Core.dpi(c, 12), Core.dpi(c, 10));
                tv.setHorizontallyScrolling(true);
                tv.setLineSpacing(0, 1.25f);
                HorizontalScrollView hs = new HorizontalScrollView(c);
                hs.setHorizontalScrollBarEnabled(false);
                hs.addView(tv);
                addBlock(out, hs);
                i++;
                continue;
            }
            // table
            if (trimmed.startsWith("|") && i + 1 < lines.length && lines[i + 1].trim().matches("\\|?[\\s:\\-|]+\\|?")) {
                List<String[]> rows = new ArrayList<>();
                String[] header = splitRow(trimmed);
                i += 2;
                while (i < lines.length && lines[i].trim().startsWith("|")) {
                    rows.add(splitRow(lines[i].trim()));
                    i++;
                }
                addBlock(out, table(c, header, rows, links));
                continue;
            }
            // heading
            if (trimmed.startsWith("#")) {
                int level = 0;
                while (level < trimmed.length() && trimmed.charAt(level) == '#') level++;
                String text = trimmed.substring(level).trim();
                if (!text.isEmpty()) {
                    Theme.T style = level <= 1 ? Theme.T.headlineSmall : level == 2 ? Theme.T.titleLarge : Theme.T.titleMedium;
                    TextView tv = M3.text(c, inline(c, text, links), style, t.onSurface);
                    tv.setTypeface(Core.medium());
                    tv.setLineSpacing(0, 1.2f);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    lp.topMargin = Core.dpi(c, first ? 4 : 14);
                    lp.bottomMargin = Core.dpi(c, 4);
                    out.addView(tv, lp);
                    first = false;
                }
                i++;
                continue;
            }
            // horizontal rule
            if (trimmed.matches("-{3,}|\\*{3,}|_{3,}")) {
                View hr = new View(c);
                hr.setBackgroundColor(Core.alpha(t.outlineVariant, 0.6f));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, Core.dpi(c, 0.8f)));
                lp.topMargin = Core.dpi(c, 12);
                lp.bottomMargin = Core.dpi(c, 12);
                out.addView(hr, lp);
                i++;
                continue;
            }
            // blockquote / alert
            if (trimmed.startsWith(">")) {
                StringBuilder quote = new StringBuilder();
                while (i < lines.length && lines[i].trim().startsWith(">")) {
                    String q = lines[i].trim().substring(1).trim();
                    if (!q.isEmpty()) quote.append(q).append('\n');
                    i++;
                }
                String text = quote.toString().trim();
                boolean alert = text.startsWith("[!");
                if (alert) {
                    int close = text.indexOf(']');
                    if (close > 0) text = text.substring(close + 1).trim();
                }
                LinearLayout box = M3.column(c);
                box.setBackground(Core.roundRect(t.surfaceContainerHigh, 12, c));
                box.setPadding(Core.dpi(c, 12), Core.dpi(c, 10), Core.dpi(c, 12), Core.dpi(c, 10));
                TextView tv = M3.text(c, inline(c, text, links), Theme.T.bodyMedium, t.onSurfaceVariant);
                tv.setLineSpacing(0, 1.35f);
                box.addView(tv);
                addBlock(out, box);
                continue;
            }
            // list items
            if (trimmed.matches("[-*+]\\s+.*") || trimmed.matches("\\d+[.)]\\s+.*")) {
                LinearLayout list = M3.column(c);
                while (i < lines.length) {
                    String l = lines[i].trim();
                    if (l.isEmpty()) {
                        i++;
                        if (i < lines.length && (lines[i].trim().matches("[-*+]\\s+.*")
                                || lines[i].trim().matches("\\d+[.)]\\s+.*"))) continue;
                        break;
                    }
                    if (l.matches("[-*+]\\s+.*")) {
                        addBullet(c, list, "•", l.substring(l.indexOf(' ') + 1), t, links);
                    } else if (l.matches("\\d+[.)]\\s+.*")) {
                        int dot = l.indexOf(' ') + 1;
                        addBullet(c, list, l.substring(0, dot).trim(), l.substring(dot), t, links);
                    } else {
                        break;
                    }
                    i++;
                }
                addBlock(out, list);
                continue;
            }
            // standalone image line
            String imageUrl = singleImage(trimmed);
            if (imageUrl != null) {
                addImage(c, out, imageUrl, rawBase, t);
                i++;
                continue;
            }
            // paragraph (merge consecutive lines)
            StringBuilder para = new StringBuilder(trimmed);
            i++;
            while (i < lines.length) {
                String next = lines[i].trim();
                if (next.isEmpty() || next.startsWith("#") || next.startsWith("```")
                        || next.startsWith("|") || next.matches("[-*+]\\s+.*")
                        || next.matches("\\d+[.)]\\s+.*") || next.startsWith(">")) break;
                para.append('\n').append(next);
                i++;
            }
            TextView tv = M3.text(c, inline(c, para.toString(), links), Theme.T.bodyMedium, t.onSurfaceVariant);
            tv.setLineSpacing(0, 1.45f);
            tv.setMovementMethod(LinkMovementMethod.getInstance());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Core.dpi(c, 6);
            lp.bottomMargin = Core.dpi(c, 6);
            out.addView(tv, lp);
            first = false;
        }
    }

    private static void addBlock(LinearLayout out, View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Core.dpi(v.getContext(), 6);
        lp.bottomMargin = Core.dpi(v.getContext(), 6);
        out.addView(v, lp);
    }

    private static void addBullet(Context c, LinearLayout list, String marker, String text,
                                  Theme t, LinkHandler links) {
        LinearLayout row = M3.row(c);
        row.setGravity(Gravity.TOP);
        TextView m = M3.text(c, marker, Theme.T.bodyMedium, t.primary);
        m.setPadding(0, 0, Core.dpi(c, 8), 0);
        m.setMinWidth(Core.dpi(c, 16));
        TextView tv = M3.text(c, inline(c, text, links), Theme.T.bodyMedium, t.onSurfaceVariant);
        tv.setLineSpacing(0, 1.4f);
        tv.setMovementMethod(LinkMovementMethod.getInstance());
        row.addView(m);
        row.addView(tv, M3.weight(1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Core.dpi(c, 4);
        lp.topMargin = Core.dpi(c, 2);
        list.addView(row, lp);
    }

    private static View table(Context c, String[] header, List<String[]> rows, final LinkHandler links) {
        Theme t = Theme.get(c);
        LinearLayout box = M3.column(c);
        box.setBackground(Core.roundedStroke(t.surface, Core.alpha(t.outlineVariant, 0.8f), 12, 1, c));
        for (int r = -1; r < rows.size(); r++) {
            String[] cells = r < 0 ? header : rows.get(r);
            LinearLayout row = M3.row(c);
            row.setPadding(Core.dpi(c, 10), Core.dpi(c, 6), Core.dpi(c, 10), Core.dpi(c, 6));
            if (r < 0) row.setBackgroundColor(Core.alpha(t.surfaceContainerHigh, 0.7f));
            for (String cell : cells) {
                String clean = cell.trim();
                TextView tv = M3.text(c, inline(c, clean, links),
                        r < 0 ? Theme.T.labelMedium : Theme.T.bodySmall,
                        r < 0 ? t.onSurface : t.onSurfaceVariant);
                tv.setLineSpacing(0, 1.3f);
                tv.setPadding(Core.dpi(c, 6), Core.dpi(c, 2), Core.dpi(c, 6), Core.dpi(c, 2));
                row.addView(tv, M3.weight(1));
            }
            box.addView(row);
            if (r < rows.size() - 1) {
                View d = new View(c);
                d.setBackgroundColor(Core.alpha(t.outlineVariant, 0.5f));
                box.addView(d, M3.lp(LinearLayout.LayoutParams.MATCH_PARENT, 1));
            }
        }
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(box);
        return hs;
    }

    private static void addImage(Context c, LinearLayout out, String url, String rawBase, Theme t) {
        final Images.AsyncImage iv = new Images.AsyncImage(c);
        iv.setAdjustViewBounds(true);
        iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        iv.setBackground(Core.roundRect(t.surfaceContainerHigh, 12, c));
        iv.setMinimumHeight(Core.dpi(c, 120));
        int w = Core.screenWidth(c) - Core.dpi(c, 56);
        iv.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        iv.setMaxHeight(Core.dpi(c, 360));
        iv.load(resolve(rawBase, url), Math.max(240, w));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Core.dpi(c, 8);
        lp.bottomMargin = Core.dpi(c, 8);
        out.addView(iv, lp);
    }

    private static String singleImage(String line) {
        if (!line.startsWith("![") || !line.endsWith(")")) return null;
        int idx = line.indexOf("](");
        if (idx < 0) return null;
        String url = line.substring(idx + 2, line.length() - 1).trim();
        if (url.contains(" ")) url = url.split("\\s+")[0];
        return url;
    }

    private static String[] splitRow(String line) {
        String s = line.trim();
        if (s.startsWith("|")) s = s.substring(1);
        if (s.endsWith("|")) s = s.substring(0, s.length() - 1);
        return s.split("\\|", -1);
    }

    // ------------------------------------------------------------- inline ---
    public static CharSequence inline(Context c, String text, final LinkHandler links) {
        Theme t = Theme.get(c);
        SpannableStringBuilder sb = new SpannableStringBuilder();
        int i = 0;
        while (i < text.length()) {
            char ch = text.charAt(i);
            if (ch == '!' && i + 1 < text.length() && text.charAt(i + 1) == '[') {
                int close = text.indexOf("](", i);
                if (close > 0) {
                    int end = text.indexOf(')', close);
                    if (end > 0) {
                        String alt = text.substring(i + 2, close);
                        sb.append(alt.isEmpty() ? " " : alt);
                        i = end + 1;
                        continue;
                    }
                }
            }
            if (ch == '[') {
                int close = text.indexOf("](", i);
                if (close > 0) {
                    int end = text.indexOf(')', close);
                    if (end > 0) {
                        String label = text.substring(i + 1, close);
                        final String url = resolveUrl(text.substring(close + 2, end));
                        int start = sb.length();
                        CharSequence inner = inline(c, label, links);
                        sb.append(inner);
                        sb.setSpan(new ClickableSpan() {
                            @Override
                            public void onClick(View widget) {
                                if (links != null) links.onLink(url);
                            }

                            @Override
                            public void updateDrawState(TextPaint ds) {
                                ds.setColor(Theme.get(c).primary);
                                ds.setUnderlineText(false);
                            }
                        }, start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                        i = end + 1;
                        continue;
                    }
                }
            }
            if (ch == '*' || ch == '_') {
                int runLen = 1;
                while (i + runLen < text.length() && text.charAt(i + runLen) == ch) runLen++;
                String marker = text.substring(i, i + runLen);
                int close = text.indexOf(marker, i + runLen);
                if (close > i + runLen) {
                    String inner = text.substring(i + runLen, close);
                    int start = sb.length();
                    sb.append(inner);
                    sb.setSpan(new StyleSpan(runLen >= 2 ? Typeface.BOLD : Typeface.ITALIC),
                            start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    if (runLen >= 2) {
                        sb.setSpan(new StyleSpan(Typeface.ITALIC), start, sb.length(),
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    }
                    i = close + runLen;
                    continue;
                }
            }
            if (ch == '`') {
                int close = text.indexOf('`', i + 1);
                if (close > i) {
                    String code = text.substring(i + 1, close);
                    int start = sb.length();
                    sb.append(code);
                    sb.setSpan(new TypefaceSpan("monospace"), start, sb.length(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    sb.setSpan(new BackgroundColorSpan(Core.alpha(t.surfaceContainerHighest, 0.85f)),
                            start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    i = close + 1;
                    continue;
                }
            }
            if (ch == '~' && i + 1 < text.length() && text.charAt(i + 1) == '~') {
                int close = text.indexOf("~~", i + 2);
                if (close > 0) {
                    int start = sb.length();
                    sb.append(text.substring(i + 2, close));
                    sb.setSpan(new android.text.style.StrikethroughSpan(), start, sb.length(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    i = close + 2;
                    continue;
                }
            }
            if (ch == '<') {
                int close = text.indexOf('>', i);
                if (close > i) {
                    String tag = text.substring(i + 1, close).trim().toLowerCase();
                    if (tag.equals("br") || tag.equals("br/")) {
                        sb.append('\n');
                        i = close + 1;
                        continue;
                    }
                    if (tag.startsWith("a ")) {
                        int h = tag.indexOf("href=");
                        if (h > 0) {
                            String href = tag.substring(h + 5).replace("\"", "").replace("'", "").trim();
                            final String url = resolveUrl(href);
                            int endTag = text.toLowerCase().indexOf("</a>", close);
                            if (endTag > 0) {
                                int start = sb.length();
                                sb.append(text.substring(close + 1, endTag));
                                sb.setSpan(new ClickableSpan() {
                                    @Override
                                    public void onClick(View widget) {
                                        if (links != null) links.onLink(url);
                                    }

                                    @Override
                                    public void updateDrawState(TextPaint ds) {
                                        ds.setColor(Theme.get(c).primary);
                                        ds.setUnderlineText(false);
                                    }
                                }, start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                                i = endTag + 4;
                                continue;
                            }
                        }
                    }
                    if (tag.startsWith("img")) {
                        sb.append(" ");
                        i = close + 1;
                        continue;
                    }
                    if (tag.startsWith("code")) {
                        int endTag = text.toLowerCase().indexOf("</code>", close);
                        if (endTag > 0) {
                            int start = sb.length();
                            sb.append(text.substring(close + 1, endTag));
                            sb.setSpan(new TypefaceSpan("monospace"), start, sb.length(),
                                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                            i = endTag + 7;
                            continue;
                        }
                    }
                    // strip any other tag
                    i = close + 1;
                    continue;
                }
            }
            if (ch == '&') {
                int semi = text.indexOf(';', i);
                if (semi > i && semi - i < 8) {
                    String ent = text.substring(i, semi + 1);
                    String rep = ent.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
                            .replace("&quot;", "\"").replace("&#39;", "'").replace("&nbsp;", " ")
                            .replace("&mdash;", "—").replace("&ndash;", "–");
                    sb.append(rep);
                    i = semi + 1;
                    continue;
                }
            }
            sb.append(ch);
            i++;
        }
        return sb;
    }

    private static String resolveUrl(String url) {
        if (url == null) return "";
        if (url.startsWith("//")) return "https:" + url;
        return url;
    }

    static String resolve(String base, String url) {
        if (url == null) return null;
        if (url.startsWith("data:")) return url;
        if (url.startsWith("http://") || url.startsWith("https://")) return url;
        if (url.startsWith("//")) return "https:" + url;
        if (base == null) return url;
        if (url.startsWith("/")) {
            try {
                java.net.URL b = new java.net.URL(base);
                return b.getProtocol() + "://" + b.getHost() + url;
            } catch (Exception e) {
                return url;
            }
        }
        String b = base.endsWith("/") ? base : base + "/";
        while (url.startsWith("./")) url = url.substring(2);
        return b + url;
    }

    private static String preprocess(String md) {
        String s = md.replace("\r\n", "\n").replace("\r", "\n");
        s = s.replaceAll("(?s)<!--.*?-->", "");
        // drop the noisy badge rows many READMEs put on top
        s = s.replaceAll("(?m)^\\s*\\[!\\[[^\\]]*\\]\\([^)]*\\)\\]\\([^)]*\\)\\s*$", "");
        s = s.replaceAll("(?m)<div[^>]*>", "").replaceAll("(?m)</div>", "");
        s = s.replaceAll("(?m)<p[^>]*>", "").replaceAll("(?m)</p>", "\n");
        s = s.replaceAll("(?m)<br\\s*/?>", "\n");
        s = s.replaceAll("(?m)<(h[1-6])[^>]*>", "\n# ");
        s = s.replaceAll("(?m)</h[1-6]>", "\n");
        s = s.replaceAll("(?m)<(b|strong)>", "**").replaceAll("(?m)</(b|strong)>", "**");
        s = s.replaceAll("(?m)<(i|em)>", "*").replaceAll("(?m)</(i|em)>", "*");
        s = s.replaceAll("(?m)<table[^>]*>", "").replaceAll("(?m)</table>", "");
        s = s.replaceAll("(?m)</tr>", "\n").replaceAll("(?m)<tr[^>]*>", "");
        s = s.replaceAll("(?m)</t[dh]>", " | ").replaceAll("(?m)<t[dh][^>]*>", "| ");
        s = s.replaceAll("(?m)<img[^>]*src=\"([^\"]+)\"[^>]*>", "");
        // collapse 3+ blank lines
        s = s.replaceAll("\n{3,}", "\n\n");
        return s;
    }
}
