/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.util.math.easing;

public enum Easings implements Easing {
    LINEAR(new Easing.Linear()),

    IN(new Easing.In()),
    OUT(new Easing.Out()),
    IN_OUT(new Easing.InOut()),

    IN_CUBIC(new Easing.In(3f)),
    OUT_CUBIC(new Easing.Out(3f)),
    IN_OUT_CUBIC(new Easing.InOut(3f)),
    SMOOTHSTEP(new Easing.Smoothstep()),
    LOG(new Easing.Log()),

    IN_SIN(new Easing.InSin()),
    OUT_SIN(new Easing.OutSin()),
    IN_OUT_SIN(new Easing.InOutSin()),

    IN_EXPO(new Easing.InExpo()),
    OUT_EXPO(new Easing.OutExpo()),
    IN_OUT_EXPO(new Easing.InOutExpo()),

    IN_BACK(new Easing.InBack()),
    OUT_BACK(new Easing.OutBack()),
    IN_OUT_BACK(new Easing.InOutBack()),

    IN_CIRC(new Easing.InCirc()),
    OUT_CIRC(new Easing.OutCirc()),
    IN_OUT_CIRC(new Easing.InOutCirc()),

    IN_ELASTIC(new Easing.InElastic()),
    OUT_ELASTIC(new Easing.OutElastic()),
    IN_OUT_ELASTIC(new Easing.InOutElastic()),

    IN_BOUNCE(new Easing.InBounce()),
    OUT_BOUNCE(new Easing.OutBounce()),
    IN_OUT_BOUNCE(new Easing.InOutBounce());


    private final Easing easing;

    Easings(Easing easing) {
        this.easing = easing;
    }

    @Override
    public float progress(float t) {
        return easing.progress(t);
    }

    @Override
    public double inverse(double y) {
        return easing.inverse(y);
    }

}
