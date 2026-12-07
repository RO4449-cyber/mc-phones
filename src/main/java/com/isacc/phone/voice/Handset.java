package com.isacc.phone.voice;

public final class Handset {
    public static final int EAR = 0;
    public static final int LOUD = 1;
    private static final double RATE = 48000.0;
    private static final double ATTACK = pace(0.002);
    private static final double RELEASE = pace(0.12);
    private static final double THRESHOLD = Math.pow(10.0, -1.3);
    private final int preset;
    private final Handset.Biquad[] band;
    private final Handset.Biquad smooth;
    private final double slope;
    private final double gain;
    private final double ceiling;
    private double level;

    public Handset(int preset) {
        this.preset = preset;
        boolean loud = preset == 1;
        double low = loud ? 520.0 : 350.0;
        this.band = new Handset.Biquad[]{
            Handset.Biquad.highPass(low, 0.5412),
            Handset.Biquad.highPass(low, 1.3066),
            Handset.Biquad.lowPass(3400.0, 0.5412),
            Handset.Biquad.lowPass(3400.0, 1.3066),
            loud ? Handset.Biquad.peak(2400.0, 1.3, 5.0) : Handset.Biquad.peak(1700.0, 0.9, 4.0)
        };
        this.smooth = Handset.Biquad.lowPass(loud ? 3900.0 : 3700.0, 0.7071);
        this.slope = 1.0 / (loud ? 4 : 3) - 1.0;
        this.gain = loud ? 4.8 : 3.5;
        this.ceiling = loud ? 0.68 : 0.9;
    }

    public int preset() {
        return this.preset;
    }

    public void process(short[] pcm, int channels) {
        int i = 0;

        while (i + channels <= pcm.length) {
            double sum = 0.0;

            for (int c = 0; c < channels; c++) {
                sum += pcm[i + c];
            }

            double y = this.next(sum / (channels * 32768.0));
            short out = (short)Math.max(-32768L, Math.min(32767L, Math.round(y * 32768.0)));

            for (int c = 0; c < channels; c++) {
                pcm[i + c] = out;
            }

            i += channels;
        }
    }

    private double next(double x) {
        for (Handset.Biquad b : this.band) {
            x = b.next(x);
        }

        double a = Math.abs(x);
        this.level = this.level + (a > this.level ? ATTACK : RELEASE) * (a - this.level);
        if (this.level > THRESHOLD) {
            x *= Math.pow(this.level / THRESHOLD, this.slope);
        }

        return this.smooth.next(ulaw(Math.tanh(x * this.gain / this.ceiling) * this.ceiling));
    }

    private static double ulaw(double x) {
        int pcm = (int)Math.max(-32767L, Math.min(32767L, Math.round(x * 32767.0)));
        int sign = pcm < 0 ? -1 : 1;
        int mag = Math.min(Math.abs(pcm), 32635) + 132;
        int exponent = 31 - Integer.numberOfLeadingZeros(mag) - 7;
        int mantissa = mag >> exponent + 3 & 15;
        int back = ((mantissa << 3) + 132 << exponent) - 132;
        return sign * back / 32768.0;
    }

    private static double pace(double seconds) {
        return 1.0 - Math.exp(-1.0 / (seconds * 48000.0));
    }

    private static final class Biquad {
        private final double b0;
        private final double b1;
        private final double b2;
        private final double a1;
        private final double a2;
        private double x1;
        private double x2;
        private double y1;
        private double y2;

        private Biquad(double b0, double b1, double b2, double a0, double a1, double a2) {
            this.b0 = b0 / a0;
            this.b1 = b1 / a0;
            this.b2 = b2 / a0;
            this.a1 = a1 / a0;
            this.a2 = a2 / a0;
        }

        static Handset.Biquad lowPass(double hz, double q) {
            double w = (Math.PI * 2) * hz / 48000.0;
            double cos = Math.cos(w);
            double alpha = Math.sin(w) / (2.0 * q);
            return new Handset.Biquad((1.0 - cos) / 2.0, 1.0 - cos, (1.0 - cos) / 2.0, 1.0 + alpha, -2.0 * cos, 1.0 - alpha);
        }

        static Handset.Biquad highPass(double hz, double q) {
            double w = (Math.PI * 2) * hz / 48000.0;
            double cos = Math.cos(w);
            double alpha = Math.sin(w) / (2.0 * q);
            return new Handset.Biquad((1.0 + cos) / 2.0, -(1.0 + cos), (1.0 + cos) / 2.0, 1.0 + alpha, -2.0 * cos, 1.0 - alpha);
        }

        static Handset.Biquad peak(double hz, double q, double db) {
            double gain = Math.pow(10.0, db / 40.0);
            double w = (Math.PI * 2) * hz / 48000.0;
            double cos = Math.cos(w);
            double alpha = Math.sin(w) / (2.0 * q);
            return new Handset.Biquad(1.0 + alpha * gain, -2.0 * cos, 1.0 - alpha * gain, 1.0 + alpha / gain, -2.0 * cos, 1.0 - alpha / gain);
        }

        double next(double x) {
            double y = this.b0 * x + this.b1 * this.x1 + this.b2 * this.x2 - this.a1 * this.y1 - this.a2 * this.y2;
            this.x2 = this.x1;
            this.x1 = x;
            this.y2 = this.y1;
            this.y1 = y;
            return y;
        }
    }
}
