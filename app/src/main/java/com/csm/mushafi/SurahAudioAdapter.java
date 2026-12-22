package com.csm.mushafi;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.csm.mushafi.data.DownloadEntity;

import java.util.List;
import java.util.Map;

/**
 * قائمة سور القارئ. السورة المحمّلة تعمل دون إنترنت، وغير المحمّلة تُعطَّل في وضع الطيران.
 * لكل سورة زر ظاهر يعرض حالتها (تنزيل، في الانتظار، جارٍ التنزيل، إعادة، محمّلة).
 */
final class SurahAudioAdapter extends RecyclerView.Adapter<SurahAudioAdapter.Holder> {

    interface Listener {
        void onPlay(int index);

        /** ضغطة مطوّلة أو ضغط زر السورة المحمّلة: خيارات الحذف. */
        void onManage(int surah);

        /** ضغط زر التنزيل أو الإعادة لسورة واحدة. */
        void onDownload(int surah, DownloadEntity existing);

        void onBlocked(int surah);
    }

    private final List<Integer> surahs;
    /** حالة كل سورة لها سجل تنزيل، أياً كانت حالته. */
    private Map<Integer, DownloadEntity> items;
    /** السور التي ملفها موجود فعلاً على الجهاز. */
    private Map<Integer, DownloadEntity> completed;
    private boolean online;
    private final Listener listener;

    SurahAudioAdapter(List<Integer> surahs, Map<Integer, DownloadEntity> items,
                      Map<Integer, DownloadEntity> completed, boolean online, Listener listener) {
        this.surahs = surahs;
        this.items = items;
        this.completed = completed;
        this.online = online;
        this.listener = listener;
    }

    /** يحدّث الحالات دون إعادة إنشاء القائمة، فلا يقفز موضع التمرير. */
    void update(Map<Integer, DownloadEntity> items, Map<Integer, DownloadEntity> completed, boolean online) {
        this.items = items;
        this.completed = completed;
        this.online = online;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_surah_audio, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        final int surah = surahs.get(position);
        final boolean local = completed.containsKey(surah);
        final DownloadEntity item = items.get(surah);
        final boolean playable = local || online;
        holder.title.setText(SurahNames.title(holder.itemView.getContext(), surah));
        int hint = local ? R.string.play_surah_local : (online ? R.string.play_surah_hint : R.string.play_needs_network);
        holder.subtitle.setText(hint);
        holder.itemView.setAlpha(playable ? 1f : 0.5f);
        holder.itemView.setOnClickListener(v -> {
            if (playable) {
                listener.onPlay(position);
            } else {
                listener.onBlocked(surah);
            }
        });
        holder.itemView.setOnLongClickListener(v -> {
            listener.onManage(surah);
            return true;
        });

        boolean busy = item != null && !local
                && (DownloadEntity.QUEUED.equals(item.state) || DownloadEntity.RUNNING.equals(item.state));
        boolean retry = item != null && !local
                && (DownloadEntity.FAILED.equals(item.state) || DownloadEntity.PAUSED.equals(item.state));
        if (local) {
            holder.button.setText(R.string.surah_btn_done);
            holder.button.setEnabled(true);
            holder.button.setOnClickListener(v -> listener.onManage(surah));
        } else if (busy) {
            holder.button.setText(DownloadEntity.RUNNING.equals(item.state)
                    ? R.string.surah_btn_running : R.string.surah_btn_waiting);
            holder.button.setEnabled(false);
            holder.button.setOnClickListener(null);
        } else {
            holder.button.setText(retry ? R.string.surah_btn_retry : R.string.surah_btn_download);
            holder.button.setEnabled(true);
            holder.button.setOnClickListener(v -> listener.onDownload(surah, item));
        }
    }

    @Override
    public int getItemCount() {
        return surahs.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;
        final Button button;

        Holder(View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.surah_title);
            subtitle = itemView.findViewById(R.id.surah_subtitle);
            button = itemView.findViewById(R.id.btn_surah_download);
        }
    }
}
