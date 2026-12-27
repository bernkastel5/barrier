package com.example.barrier;

import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class AppListAdapter extends RecyclerView.Adapter<AppListAdapter.VH> {

    public static class AppInfo {
        final String packageName;
        final CharSequence label;
        final Drawable icon;
        boolean marked;

        AppInfo(String packageName, CharSequence label, Drawable icon, boolean marked) {
            this.packageName = packageName;
            this.label = label;
            this.icon = icon;
            this.marked = marked;
        }
    }

    public interface OnMarkedChangeListener {
        void onChanged(String pkg, boolean marked);
    }

    private final List<AppInfo> items = new ArrayList<>();
    private final OnMarkedChangeListener listener;

    public AppListAdapter(OnMarkedChangeListener listener) {
        this.listener = listener;
    }

    public void setItems(List<AppInfo> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.list_item_app, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        holder.bind(items.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        private final ImageView icon;
        private final TextView label;
        private final CheckBox check;
        private boolean binding = false;

        VH(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.item_icon);
            label = itemView.findViewById(R.id.item_label);
            check = itemView.findViewById(R.id.item_check);
        }

        void bind(final AppInfo info, final OnMarkedChangeListener listener) {
            binding = true;
            icon.setImageDrawable(info.icon);
            label.setText(info.label);
            check.setChecked(info.marked);
            binding = false;

            check.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (binding) return;
                info.marked = isChecked;
                listener.onChanged(info.packageName, isChecked);
            });
        }
    }
}
