package com.isacc.phone.client;

import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;

public final class Thai {
    public static final int PUA = 983040;
    public static final int LEFT = 1;
    public static final int HIGH = 2;
    public static final int HIGH_LEFT = 3;
    public static final int LOW = 4;
    public static final int LIFT = 5;
    public static final int LIFT_LEFT = 6;
    private static final int AM = 3635;

    public static boolean consonant(int c) {
        return c >= 3585 && c <= 3630;
    }

    static boolean tall(int c) {
        return c == 3611 || c == 3613 || c == 3615 || c == 3628;
    }

    static boolean deep(int c) {
        return c == 3597 || c == 3598 || c == 3599 || c == 3600 || c == 3620 || c == 3622;
    }

    static boolean above(int c) {
        return c == 3633 || c >= 3636 && c <= 3639 || c == 3655 || c == 3661;
    }

    static boolean tone(int c) {
        return c >= 3656 && c <= 3660 || c == 3662;
    }

    static boolean below(int c) {
        return c >= 3640 && c <= 3642;
    }

    static boolean mark(int c) {
        return above(c) || tone(c) || below(c);
    }

    static int variant(int kind, int mark) {
        return kind == 0 ? mark : 983040 + (kind << 8) + (mark - 3584);
    }

    public static boolean has(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 3633 && c <= 3662) {
                return true;
            }
        }

        return false;
    }

    public static String shape(String s) {
        if (!has(s)) {
            return s;
        } else {
            StringBuilder out = new StringBuilder(s.length() + 8);
            Thai.Shaper shaper = new Thai.Shaper((index, style, cx) -> {
                out.appendCodePoint(cx);
                return true;
            });
            int i = 0;

            while (i < s.length()) {
                int c = s.codePointAt(i);
                shaper.accept(i, Style.EMPTY, c);
                i += Character.charCount(c);
            }

            shaper.flush();
            return out.toString();
        }
    }

    public static FormattedCharSequence shape(FormattedCharSequence text) {
        return sink -> {
            Thai.Shaper shaper = new Thai.Shaper(sink);
            boolean done = text.accept(shaper);
            return shaper.flush() && done;
        };
    }

    private Thai() {
    }

    private static final class Shaper implements FormattedCharSink {
        private final FormattedCharSink out;
        private int base;
        private boolean capped;
        private int held = -1;
        private int heldIndex;
        private Style heldStyle = Style.EMPTY;
        private boolean open = true;

        private Shaper(FormattedCharSink out) {
            this.out = out;
        }

        public boolean accept(int index, Style style, int c) {
            if (this.held >= 0) {
                this.release(c == 3635);
            }

            if (!this.open) {
                return false;
            } else if (Thai.tone(c)) {
                this.held = c;
                this.heldIndex = index;
                this.heldStyle = style;
                return true;
            } else {
                int shown = c;
                if (Thai.above(c)) {
                    shown = Thai.tall(this.base) ? Thai.variant(1, c) : c;
                    this.capped = true;
                } else if (Thai.below(c)) {
                    shown = Thai.deep(this.base) ? Thai.variant(4, c) : c;
                } else {
                    this.base = Thai.consonant(c) ? c : 0;
                    this.capped = false;
                }

                this.open = this.out.accept(index, style, shown);
                return this.open;
            }
        }

        private void release(boolean beforeAm) {
            int c = this.held;
            this.held = -1;
            if (this.open) {
                int kind;
                if (this.capped) {
                    kind = Thai.tall(this.base) ? 3 : 2;
                } else if (beforeAm) {
                    kind = Thai.tall(this.base) ? 6 : 5;
                } else {
                    kind = Thai.tall(this.base) ? 1 : 0;
                }

                this.open = this.out.accept(this.heldIndex, this.heldStyle, Thai.variant(kind, c));
            }
        }

        private boolean flush() {
            if (this.held >= 0) {
                this.release(false);
            }

            return this.open;
        }
    }
}
