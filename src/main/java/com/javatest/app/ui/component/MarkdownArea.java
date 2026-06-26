package com.javatest.app.ui.component;

import com.vaadin.flow.component.Composite;
import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.html.Div;
import org.commonmark.Extension;
import org.commonmark.ext.autolink.AutolinkExtension;
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Safelist;

import java.util.List;

/**
 * Renders Markdown as HTML inside a Vaadin {@link Html} fragment, then asks
 * highlight.js (loaded once on {@code MainLayout}) to colourise any fenced code blocks.
 *
 * <p>Supported authoring syntax (admin-facing):
 * <ul>
 *   <li>{@code **bold**}, {@code *italic*}, {@code ~~strikethrough~~}</li>
 *   <li>{@code `inline code`} and fenced ```` ```java … ``` ```` blocks (syntax-highlighted)</li>
 *   <li>lists, blockquotes, GFM tables, autolinked URLs</li>
 *   <li>raw {@code <mark>…</mark>} to highlight a selective span</li>
 * </ul>
 *
 * <p><b>Security:</b> rendered HTML is passed through a Jsoup allow-list ({@link #SAFELIST})
 * before display, stripping scripts and event-handler attributes. Even though only ADMIN
 * users author questions, this is defence-in-depth against stored XSS via the raw-HTML
 * passthrough that {@code <mark>} relies on.
 */
public class MarkdownArea extends Composite<Div> {

    private static final List<Extension> EXTENSIONS = List.of(
            TablesExtension.create(),
            StrikethroughExtension.create(),
            AutolinkExtension.create());

    private static final Parser PARSER = Parser.builder()
            .extensions(EXTENSIONS)
            .build();

    private static final HtmlRenderer RENDERER = HtmlRenderer.builder()
            .extensions(EXTENSIONS)
            .build();

    /** Allow common formatting + the tags our Markdown emits; everything else is stripped. */
    private static final Safelist SAFELIST = Safelist.relaxed()
            .addTags("mark", "del", "ins")
            .addAttributes("code", "class")   // keep language-xxx for highlight.js
            .addAttributes("span", "class")
            .addAttributes("th", "align")
            .addAttributes("td", "align");

    public MarkdownArea() {
        getContent().addClassName("markdown-body");
    }

    public MarkdownArea(String markdown) {
        this();
        setMarkdown(markdown);
    }

    /** Replace the rendered content with freshly parsed Markdown. */
    public void setMarkdown(String markdown) {
        getContent().removeAll();
        // Html requires a single enclosing element — wrap the rendered fragment.
        getContent().add(new Html("<div>" + toHtml(markdown) + "</div>"));
        highlightCodeBlocks();
    }

    /** Block-level Markdown → sanitized HTML. */
    public static String toHtml(String markdown) {
        if (markdown == null || markdown.isBlank()) return "";
        return sanitize(RENDERER.render(PARSER.parse(markdown)));
    }

    /**
     * Inline Markdown → sanitized HTML with the wrapping paragraph removed.
     * Use for short single-line contexts like answer buttons. Collapses any extra
     * block-level paragraph breaks so multi-paragraph input can't break the inline host.
     */
    public static String renderInline(String markdown) {
        String html = toHtml(markdown).trim();
        // unwrap a single leading/trailing <p>…</p>
        if (html.startsWith("<p>") && html.endsWith("</p>")) {
            html = html.substring(3, html.length() - 4);
        }
        // collapse any remaining paragraph boundaries into spaces
        return html.replaceAll("</p>\\s*<p>", " ").replace("<p>", "").replace("</p>", "");
    }

    /**
     * Combine a question's prose with its optional code snippet into one Markdown document
     * (the snippet becomes a fenced {@code ```java} block). Shared by the test, result and
     * admin-preview views so the rendering rule lives in one place.
     */
    public static String questionWithCode(String text, String codeSnippet) {
        StringBuilder sb = new StringBuilder(text == null ? "" : text);
        if (codeSnippet != null && !codeSnippet.isBlank()) {
            sb.append("\n\n```java\n").append(codeSnippet).append("\n```");
        }
        return sb.toString();
    }

    private static String sanitize(String html) {
        // preserve relative/standard formatting; baseUri empty (no link resolution needed)
        return Jsoup.clean(html, "", SAFELIST, new Document.OutputSettings().prettyPrint(false));
    }

    /**
     * Re-run highlight.js over the fenced code blocks once the fragment is in the DOM.
     * Polls briefly because the script may still be loading on first navigation.
     */
    private void highlightCodeBlocks() {
        getContent().getElement().executeJs(
                "const el = this; let n = 0;" +
                "const run = () => {" +
                "  if (window.hljs) {" +
                "    el.querySelectorAll('pre code').forEach(b => window.hljs.highlightElement(b));" +
                "  } else if (n++ < 25) { setTimeout(run, 80); }" +
                "};" +
                "requestAnimationFrame(run);");
    }
}
