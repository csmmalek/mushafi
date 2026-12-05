package com.csm.mushafi.quran;

/**
 * آية اليوم: مراجع (سورة، آية) لآيات مشهورة تُدوَّر بحسب اليوم من السنة.
 * النص نفسه يُقرأ من قاعدة النص القرآني المتحقق منها، لا من هنا.
 */
public final class AyahOfDay {

    static final int[][] REFS = {
            {2, 255}, {2, 286}, {3, 173}, {13, 28}, {94, 5}, {94, 6}, {65, 3}, {39, 53},
            {2, 152}, {2, 186}, {40, 60}, {3, 139}, {9, 51}, {112, 1}, {59, 22}, {55, 13},
            {2, 45}, {2, 153}, {16, 128}, {93, 3}, {33, 56}
    };

    private AyahOfDay() {
    }

    /** يعيد {سورة، آية} لليوم المعطى (1..366)؛ ثابت خلال اليوم الواحد. */
    public static int[] forDay(int dayOfYear) {
        int i = Math.floorMod(dayOfYear - 1, REFS.length);
        return new int[]{REFS[i][0], REFS[i][1]};
    }
}
