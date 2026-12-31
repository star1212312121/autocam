package com.seaz.wdmlib.pose;

import java.util.Locale;
import java.util.function.DoubleUnaryOperator;

/** The curves between two keyframes, by the names emote files use ("EASEINOUTQUAD", "inOutSine", "linear"). */
public final class Easing {

    private static final double BACK = 1.70158;

    private final DoubleUnaryOperator curve;

    private Easing(DoubleUnaryOperator curve) {
        this.curve = curve;
    }

    public static Easing named(String name) {
        String rest = name.toUpperCase(Locale.ROOT).replace("_", "");

        if (rest.startsWith("EASE")) {
            rest = rest.substring("EASE".length());
        }

        if (rest.equals("CONSTANT")) {
            return new Easing(at -> 0.0);
        }

        if (rest.startsWith("INOUT")) {
            DoubleUnaryOperator in = in(rest.substring("INOUT".length()));
            return new Easing(at -> at < 0.5 ? in.applyAsDouble(2.0 * at) / 2.0
                    : 1.0 - in.applyAsDouble(2.0 - 2.0 * at) / 2.0);
        }

        if (rest.startsWith("OUT")) {
            DoubleUnaryOperator in = in(rest.substring("OUT".length()));
            return new Easing(at -> 1.0 - in.applyAsDouble(1.0 - at));
        }

        return new Easing(rest.startsWith("IN") ? in(rest.substring("IN".length())) : at -> at);
    }

    private static DoubleUnaryOperator in(String kind) {
        return switch (kind) {
            case "SINE" -> at -> 1.0 - Math.cos(at * Math.PI / 2.0);
            case "QUAD" -> at -> at * at;
            case "CUBIC" -> at -> at * at * at;
            case "QUART" -> at -> at * at * at * at;
            case "QUINT" -> at -> at * at * at * at * at;
            case "EXPO" -> at -> at <= 0.0 ? 0.0 : Math.pow(2.0, 10.0 * at - 10.0);
            case "CIRC" -> at -> 1.0 - Math.sqrt(1.0 - at * at);
            case "BACK" -> at -> (BACK + 1.0) * at * at * at - BACK * at * at;
            case "ELASTIC" -> Easing::elastic;
            case "BOUNCE" -> at -> 1.0 - bounceOut(1.0 - at);
            default -> at -> at;
        };
    }

    private static double elastic(double at) {
        if (at <= 0.0 || at >= 1.0) {
            return at <= 0.0 ? 0.0 : 1.0;
        }

        return -Math.pow(2.0, 10.0 * at - 10.0) * Math.sin((at * 10.0 - 10.75) * 2.0 * Math.PI / 3.0);
    }

    private static double bounceOut(double at) {
        double strength = 7.5625;
        double width = 2.75;

        if (at < 1.0 / width) {
            return strength * at * at;
        }

        if (at < 2.0 / width) {
            double rest = at - 1.5 / width;
            return strength * rest * rest + 0.75;
        }

        if (at < 2.5 / width) {
            double rest = at - 2.25 / width;
            return strength * rest * rest + 0.9375;
        }

        double rest = at - 2.625 / width;
        return strength * rest * rest + 0.984375;
    }

    public float at(float progress) {
        return (float) curve.applyAsDouble(progress);
    }
}
