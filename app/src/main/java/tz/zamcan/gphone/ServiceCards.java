package tz.zamcan.gphone;
import com.zamcan.gphone.R;

import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;

final class ServiceCards extends BaseAdapter {
    private final Main app;
    private final List<Object> rows = new ArrayList<>();
    private final Consumer<String[]> launch;
    private final Consumer<String[]> details;

    ServiceCards(Main app, SortedMap<String,List<String[]>> groups,
            Consumer<String[]> launch, Consumer<String[]> details) {
        this.app = app;
        this.launch = launch;
        this.details = details;
        for (Map.Entry<String,List<String[]>> group : groups.entrySet()) {
            rows.add(group.getKey());
            List<String[]> services = group.getValue();
            services.sort(Comparator.comparing(service -> service[0], String.CASE_INSENSITIVE_ORDER));
            for (int i = 0; i < services.size(); i += 2) {
                rows.add(services.subList(i, Math.min(i + 2, services.size())));
            }
        }
    }

    public int getCount() { return rows.size(); }
    public Object getItem(int position) { return rows.get(position); }
    public long getItemId(int position) { return position; }
    public boolean areAllItemsEnabled() { return false; }
    public boolean isEnabled(int position) { return !(getItem(position) instanceof String); }

    @SuppressWarnings("unchecked")
    public View getView(int position, View old, ViewGroup parent) {
        Object row = getItem(position);
        if (row instanceof String) {
            TextView heading = app.label((String) row, 14);
            heading.setTypeface(null, Typeface.BOLD);
            heading.setTextColor(app.teal);
            heading.setPadding(app.dp(6), app.dp(13), 0, app.dp(4));
            return heading;
        }
        LinearLayout pair = new LinearLayout(app);
        for (String[] item : (List<String[]>) row) {
            Button card = app.button(pair,item[0],()->launch.accept(item),false);
            card.setGravity(Gravity.CENTER);
            card.getLayoutParams().height = app.dp(96);
            card.setPadding(app.dp(8),app.dp(7),app.dp(8),app.dp(7));
            app.icon(card,serviceIcon(item[1]),app.teal,23);
            card.setOnLongClickListener(view -> { details.accept(item); return true; });
        }
        if(pair.getChildCount() == 1)pair.addView(new Space(app),new LinearLayout.LayoutParams(0,1,1));
        return pair;
    }

    private int serviceIcon(String description) {
        String category = description.toLowerCase(Locale.ROOT);
        if (category.contains("data") || category.contains("bundle")) return android.R.drawable.stat_sys_download;
        if (category.contains("care") || category.contains("emergency")) return R.drawable.call_audio;
        if (category.contains("money") || category.contains("credit") || category.contains("account")) return android.R.drawable.ic_menu_agenda;
        return android.R.drawable.ic_dialog_dialer;
    }
}
