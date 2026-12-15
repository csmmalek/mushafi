package com.csm.mushafi.status;

import android.content.Context;
import android.graphics.Bitmap;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.csm.mushafi.R;
import com.csm.mushafi.SurahNames;
import com.csm.mushafi.data.AyahEntity;
import com.csm.mushafi.data.QuranRepository;
import com.csm.mushafi.quran.AyahOfDay;
import com.csm.mushafi.quran.ArabicDigits;
import com.csm.mushafi.share.AyahImage;

import java.io.File;
import java.time.LocalDate;
import java.util.List;

/**
 * يجهّز صورة آية اليوم (نصها من قاعدة القرآن الموثّقة نفسها التي تعرضها بطاقة «آية اليوم»، دون
 * أي تعديل) ثم يعرض إشعاراً يفتح واتساب لنشرها في الحالة بضغطة واحدة.
 */
public final class StatusWorker extends Worker {
    private static final int MAX_ATTEMPTS = 3;

    public StatusWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context c = getApplicationContext();
        StatusPrefs prefs = new StatusPrefs(c);
        if (!prefs.enabled()) {
            return Result.success();
        }
        LocalDate today = LocalDate.now();
        if (!today.toString().equals(prefs.lastDate())) {
            try {
                int[] ref = AyahOfDay.forDay(today.getDayOfYear());
                List<AyahEntity> list = new QuranRepository(c).dao().ayahsOfSurah(ref[0]);
                if (ref[1] > list.size()) {
                    // قاعدة القرآن لم تكتمل بعد: نعيد المحاولة ثم نتجاوز هذا اليوم.
                    return retryOrSkip(c);
                }
                String text = list.get(ref[1] - 1).text + " ۝" + ArabicDigits.format(ref[1]);
                String caption = c.getString(R.string.surah_name_format, SurahNames.name(c, ref[0]))
                        + " • " + ArabicDigits.format(ref[1]);
                Bitmap bmp = AyahImage.render(c, text, caption);
                File file = AyahImage.save(c, bmp);
                if (StatusNotifier.post(c, file)) {
                    prefs.setLastDate(today.toString());
                }
            } catch (Exception e) {
                return retryOrSkip(c);
            }
        }
        StatusScheduler.scheduleNext(c);
        return Result.success();
    }

    private Result retryOrSkip(Context c) {
        if (getRunAttemptCount() < MAX_ATTEMPTS) {
            return Result.retry();
        }
        StatusScheduler.scheduleNext(c);
        return Result.success();
    }
}
