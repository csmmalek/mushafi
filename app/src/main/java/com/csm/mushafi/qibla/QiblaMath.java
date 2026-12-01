package com.csm.mushafi.qibla;

/** اتجاه القبلة بدائرة عظمى نحو الكعبة (21.4225، 39.8262). */
public final class QiblaMath {
    public static final double KAABA_LAT = 21.4225;
    public static final double KAABA_LON = 39.8262;

    private QiblaMath() {
    }

    /** الزاوية من الشمال الحقيقي باتجاه عقارب الساعة، من 0 إلى 360. */
    public static double bearing(double lat, double lon) {
        double p1 = Math.toRadians(lat);
        double p2 = Math.toRadians(KAABA_LAT);
        double dl = Math.toRadians(KAABA_LON - lon);
        double y = Math.sin(dl) * Math.cos(p2);
        double x = Math.cos(p1) * Math.sin(p2) - Math.sin(p1) * Math.cos(p2) * Math.cos(dl);
        return (Math.toDegrees(Math.atan2(y, x)) + 360) % 360;
    }

    /** أقصر فرق موقّع بين زاويتين، من -180 إلى 180. */
    public static double delta(double from, double to) {
        double d = (to - from + 540) % 360 - 180;
        return d;
    }
}
