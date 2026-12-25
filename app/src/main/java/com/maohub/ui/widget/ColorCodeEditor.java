package com.maohub.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;

import io.github.rosemoe.sora.lang.styling.HighlightTextContainer;
import io.github.rosemoe.sora.widget.CodeEditor;
import io.github.rosemoe.sora.widget.EditorRenderer;

public class ColorCodeEditor extends CodeEditor {

    public ColorCodeEditor(Context context) {
        super(context);
    }

    public ColorCodeEditor(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @NonNull
    @Override
    protected EditorRenderer onCreateRenderer() {
        return new EditorRenderer(this) {
            @Override
            protected void patchHighlightedDelimiters(Canvas canvas, float textOffset) {
                HighlightTextContainer highlights = getHighlightTexts();
                if (highlights != null) {
                    boolean bold = getProps().boldMatchingDelimiters;
                    getProps().boldMatchingDelimiters = false;

                    int first = getFirstVisibleLine(), last = getLastVisibleLine();
                    for (HighlightTextContainer.HighlightText h : highlights.asList()) {
                        int line = h.getStartLine();
                        if (line < first || line > last) continue;
                        int bg = h.getColor().resolve(getColorScheme());
                        int fg = ColorUtils.calculateLuminance(bg) > 0.3 ? Color.BLACK : Color.WHITE;
                        int start = getText().getCharIndex(line, h.getStartColumn());
                        int end = getText().getCharIndex(h.getEndLine(), h.getEndColumn());
                        patchTextRegionWithColor(canvas, textOffset, start, end, fg, 0, 0);
                        
                        if (getCursor().isSelected()) {
                            int s = Math.max(start, getCursor().getLeft());
                            int e = Math.min(end, getCursor().getRight());
                            if (s < e) {
                                patchTextRegionWithColor(canvas, textOffset, s, e,
                                        getColorScheme().getColor(io.github.rosemoe.sora.widget.schemes.EditorColorScheme.TEXT_NORMAL),
                                        0, 0);
                            }
                        }
                    }
                    getProps().boldMatchingDelimiters = bold;
                }
                super.patchHighlightedDelimiters(canvas, textOffset);
            }
        };
    }
}