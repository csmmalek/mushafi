package com.csm.mushafi;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/** قائمة فهرس عامة (الأجزاء والأحزاب): عنوان وسطر ثانٍ، والنقر يعيد رقم العنصر في القائمة. */
final class IndexAdapter extends RecyclerView.Adapter<IndexAdapter.Holder> {

    interface OnItemClick {
        void onClick(int position);
    }

    private final List<String[]> rows;
    private final OnItemClick listener;

    IndexAdapter(List<String[]> rows, OnItemClick listener) {
        this.rows = rows;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_surah, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        String[] row = rows.get(position);
        holder.title.setText(row[0]);
        holder.subtitle.setText(row[1]);
        holder.itemView.setOnClickListener(v -> listener.onClick(position));
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;

        Holder(View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.surah_title);
            subtitle = itemView.findViewById(R.id.surah_subtitle);
        }
    }
}
