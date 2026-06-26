package com.javatest.app.ui.component;

import com.vaadin.flow.component.AbstractField.ComponentValueChangeEvent;
import com.vaadin.flow.component.Composite;
import com.vaadin.flow.component.HasValue;
import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.shared.Registration;

/**
 * A Markdown text editor: a {@link TextArea} whose <b>format toolbar</b> appears on focus.
 * <p>
 * Buttons wrap/insert Markdown tokens at the caret; the stored value stays plain Markdown,
 * rendered everywhere by {@link MarkdownArea}. Each button uses a distinct line icon so two
 * actions never look alike (the earlier "H" collision between heading and highlight is gone).
 * <p>
 * Editor niceties, matching GitHub/StackEdit:
 * <ul>
 *   <li>Toolbar reveals on container {@code focusin}/{@code focusout}.</li>
 *   <li>Buttons cancel {@code mousedown} default so the textarea keeps its selection.</li>
 *   <li>Pressing <kbd>Enter</kbd> inside a list/quote continues it; on an empty item it exits.</li>
 * </ul>
 */
public class MarkdownEditor extends Composite<Div> {

    private final TextArea textArea = new TextArea();

    public MarkdownEditor() { this(false); }

    /** @param compact reduced button set (bold/italic/code/highlight/link) for short fields. */
    public MarkdownEditor(boolean compact) {
        getContent().addClassName("md-editor");
        getContent().add(new Html(toolbarHtml(compact)));
        textArea.setWidthFull();
        getContent().add(textArea);
        getContent().setWidthFull();
        getContent().addAttachListener(e -> initToolbar());
    }

    // ── Toolbar markup ─────────────────────────────────────────────────
    private String toolbarHtml(boolean compact) {
        StringBuilder b = new StringBuilder("<div class='md-toolbar' part='md-toolbar'>");
        b.append(btn("bold", "Bold", ICON_BOLD));
        b.append(btn("italic", "Italic", ICON_ITALIC));
        if (!compact) b.append(btn("strike", "Strikethrough", ICON_STRIKE));
        b.append(sep());
        if (!compact) b.append(btn("heading", "Heading", ICON_HEADING));
        b.append(btn("code", "Inline code", ICON_CODE));
        b.append(btn("mark", "Highlight", ICON_MARK));
        b.append(btn("link", "Link", ICON_LINK));
        if (!compact) {
            b.append(sep());
            b.append(btn("ul", "Bullet list", ICON_UL));
            b.append(btn("ol", "Numbered list", ICON_OL));
            b.append(btn("quote", "Quote", ICON_QUOTE));
            b.append(btn("table", "Table", ICON_TABLE));
        }
        b.append("</div>");
        return b.toString();
    }

    private String btn(String action, String title, String icon) {
        return "<button type='button' class='md-tool' data-md='" + action + "' title='" + title
                + "' aria-label='" + title + "'>" + svg(icon) + "</button>";
    }

    private String sep() { return "<span class='md-sep' aria-hidden='true'></span>"; }

    private String svg(String inner) {
        return "<svg viewBox='0 0 24 24' width='16' height='16' fill='none' stroke='currentColor' "
                + "stroke-width='2' stroke-linecap='round' stroke-linejoin='round'>" + inner + "</svg>";
    }

    // Line-icon paths (Lucide-style).
    private static final String ICON_BOLD    = "<path d='M6 4h7a4 4 0 0 1 0 8H6z'/><path d='M6 12h8a4 4 0 0 1 0 8H6z'/>";
    private static final String ICON_ITALIC  = "<line x1='19' y1='4' x2='10' y2='4'/><line x1='14' y1='20' x2='5' y2='20'/><line x1='15' y1='4' x2='9' y2='20'/>";
    private static final String ICON_STRIKE  = "<path d='M16 5H9.5a3.5 3.5 0 0 0-1.1 6.8'/><path d='M14 12.5a3.5 3.5 0 0 1-1 6.5H8'/><line x1='4' y1='12' x2='20' y2='12'/>";
    private static final String ICON_HEADING = "<path d='M5 5v14'/><path d='M13 5v14'/><path d='M5 12h8'/><path d='M17 9l3-1v11'/>";
    private static final String ICON_CODE    = "<polyline points='16 18 22 12 16 6'/><polyline points='8 6 2 12 8 18'/>";
    private static final String ICON_MARK    = "<path d='m9 11-6 6v3h9l3-3'/><path d='m22 12-4.6 4.6a2 2 0 0 1-2.8 0l-5.2-5.2a2 2 0 0 1 0-2.8L14 4'/>";
    private static final String ICON_LINK    = "<path d='M10 13a5 5 0 0 0 7 0l2-2a5 5 0 0 0-7-7l-1 1'/><path d='M14 11a5 5 0 0 0-7 0l-2 2a5 5 0 0 0 7 7l1-1'/>";
    private static final String ICON_UL      = "<line x1='9' y1='6' x2='20' y2='6'/><line x1='9' y1='12' x2='20' y2='12'/><line x1='9' y1='18' x2='20' y2='18'/><circle cx='4.5' cy='6' r='1.3' fill='currentColor' stroke='none'/><circle cx='4.5' cy='12' r='1.3' fill='currentColor' stroke='none'/><circle cx='4.5' cy='18' r='1.3' fill='currentColor' stroke='none'/>";
    private static final String ICON_OL      = "<line x1='10' y1='6' x2='20' y2='6'/><line x1='10' y1='12' x2='20' y2='12'/><line x1='10' y1='18' x2='20' y2='18'/><path d='M4 5h1v4'/><path d='M3.5 9.2h2'/><path d='M3.6 14c.1-.9 1.9-.9 1.9.1 0 .9-1.9 1.4-1.9 2.9h2'/>";
    private static final String ICON_QUOTE   = "<path d='M7 7H4.5A1.5 1.5 0 0 0 3 8.5V11a1.5 1.5 0 0 0 1.5 1.5H6v1A2.5 2.5 0 0 1 3.5 16'/><path d='M17 7h-2.5A1.5 1.5 0 0 0 13 8.5V11a1.5 1.5 0 0 0 1.5 1.5H16v1a2.5 2.5 0 0 1-2.5 2.5'/>";
    private static final String ICON_TABLE   = "<rect x='3' y='4' width='18' height='16' rx='1.5'/><line x1='3' y1='10' x2='21' y2='10'/><line x1='3' y1='15' x2='21' y2='15'/><line x1='10' y1='4' x2='10' y2='20'/>";

    // ── Client wiring ──────────────────────────────────────────────────
    private void initToolbar() {
        getContent().getElement().executeJs("""
            const root = this;
            const input = () => { const c = root.querySelector('vaadin-text-area'); return c && c.inputElement; };
            const sync = (t) => t.dispatchEvent(new Event('input', { bubbles: true }));

            root.addEventListener('focusin', () => root.classList.add('md-focused'));
            root.addEventListener('focusout', (e) => {
                if (!root.contains(e.relatedTarget)) root.classList.remove('md-focused');
            });

            const wrap = (pre, suf, placeholder) => {
                const t = input(); if (!t) return;
                const s = t.selectionStart, e = t.selectionEnd, v = t.value;
                const sel = v.slice(s, e) || placeholder;
                t.value = v.slice(0, s) + pre + sel + suf + v.slice(e);
                t.focus();
                t.setSelectionRange(s + pre.length, s + pre.length + sel.length);
                sync(t);
            };
            const linePrefix = (mode) => {
                const t = input(); if (!t) return;
                const s = t.selectionStart, e = t.selectionEnd, v = t.value;
                const from = v.lastIndexOf('\\n', s - 1) + 1;
                const block = v.slice(from, e) || 'item';
                const lines = block.split('\\n');
                const out = lines.map((l, i) =>
                    (mode === 'ol' ? (i + 1) + '. ' : mode === 'ul' ? '- ' : '> ') + l).join('\\n');
                t.value = v.slice(0, from) + out + v.slice(e);
                t.focus();
                t.setSelectionRange(from, from + out.length);
                sync(t);
            };
            const insert = (text) => {
                const t = input(); if (!t) return;
                const s = t.selectionStart, v = t.value;
                t.value = v.slice(0, s) + text + v.slice(s);
                t.focus();
                t.setSelectionRange(s + text.length, s + text.length);
                sync(t);
            };
            const TABLE = '\\n| Column A | Column B |\\n| --- | --- |\\n| value | value |\\n';

            root.querySelectorAll('[data-md]').forEach(btn => {
                btn.addEventListener('mousedown', ev => ev.preventDefault());
                btn.addEventListener('click', ev => {
                    ev.preventDefault();
                    switch (btn.getAttribute('data-md')) {
                        case 'bold':    wrap('**', '**', 'bold text'); break;
                        case 'italic':  wrap('*', '*', 'italic text'); break;
                        case 'strike':  wrap('~~', '~~', 'text'); break;
                        case 'heading': linePrefix('h'); break;
                        case 'code':    wrap('`', '`', 'code'); break;
                        case 'mark':    wrap('<mark>', '</mark>', 'highlight'); break;
                        case 'ul':      linePrefix('ul'); break;
                        case 'ol':      linePrefix('ol'); break;
                        case 'quote':   linePrefix('q'); break;
                        case 'table':   insert(TABLE); break;
                        case 'link':    wrap('[', '](https://)', 'link text'); break;
                    }
                });
            });

            // Continue lists / quotes on Enter; exit on an empty item.
            const attachKeys = () => {
                const t = input();
                if (!t) { setTimeout(attachKeys, 50); return; }
                t.addEventListener('keydown', (e) => {
                    if (e.key !== 'Enter' || e.shiftKey) return;
                    const v = t.value, s = t.selectionStart;
                    if (s !== t.selectionEnd) return;
                    const from = v.lastIndexOf('\\n', s - 1) + 1;
                    const line = v.slice(from, s);
                    const exit = () => { e.preventDefault(); t.value = v.slice(0, from) + v.slice(s);
                        t.setSelectionRange(from, from); sync(t); };
                    const cont = (marker) => { e.preventDefault(); const ins = '\\n' + marker;
                        t.value = v.slice(0, s) + ins + v.slice(s);
                        const p = s + ins.length; t.setSelectionRange(p, p); sync(t); };
                    let m;
                    if (m = line.match(/^(\\s*)[-*+] (.*)$/)) {
                        if (m[2].trim() === '') return exit();
                        return cont(m[1] + '- ');
                    }
                    if (m = line.match(/^(\\s*)(\\d+)\\. (.*)$/)) {
                        if (m[3].trim() === '') return exit();
                        return cont(m[1] + (parseInt(m[2], 10) + 1) + '. ');
                    }
                    if (m = line.match(/^(\\s*)> (.*)$/)) {
                        if (m[2].trim() === '') return exit();
                        return cont(m[1] + '> ');
                    }
                });
            };
            attachKeys();
            """);
    }

    // ── Delegating API ─────────────────────────────────────────────────
    public String getValue() { return textArea.getValue(); }
    public void setValue(String value) { textArea.setValue(value == null ? "" : value); }
    public boolean isEmpty() { return textArea.isEmpty(); }
    public void setLabel(String label) { textArea.setLabel(label); }
    public void setHelperText(String helper) { textArea.setHelperText(helper); }
    public void setMinHeight(String height) { textArea.setMinHeight(height); }
    public void setValueChangeMode(ValueChangeMode mode) { textArea.setValueChangeMode(mode); }

    public Registration addValueChangeListener(
            HasValue.ValueChangeListener<? super ComponentValueChangeEvent<TextArea, String>> listener) {
        return textArea.addValueChangeListener(listener);
    }
}
