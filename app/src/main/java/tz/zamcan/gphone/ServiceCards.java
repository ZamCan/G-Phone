package tz.zamcan.gphone;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.util.List;

final class ServiceCards extends BaseAdapter {
    private final Main app;
    private final List<String[]> entries;
    ServiceCards(Main app,List<String[]> entries){this.app=app;this.entries=entries;}
    public int getCount(){return entries.size();}
    public String[] getItem(int index){return entries.get(index);}
    public long getItemId(int index){return index;}
    public boolean areAllItemsEnabled(){return false;}
    public boolean isEnabled(int index){return getItem(index).length>1;}
    public View getView(int index,View old,ViewGroup parent){
        String[] item=getItem(index);
        if(!isEnabled(index)){
            TextView title=app.label(item[0],14);
            title.setTypeface(null,Typeface.BOLD);
            title.setTextColor(app.teal);
            title.setPadding(app.dp(6),app.dp(18),0,app.dp(5));
            return title;
        }
        LinearLayout outer=app.column();
        outer.setPadding(0,app.dp(3),0,app.dp(3));
        LinearLayout card=app.row(outer);
        GradientDrawable shape=new GradientDrawable();
        shape.setColor(app.white);
        shape.setCornerRadius(app.dp(16));
        shape.setStroke(app.dp(1),0xffd4e2de);
        card.setBackground(shape);
        card.setPadding(app.dp(10),app.dp(12),app.dp(10),app.dp(12));
        TextView symbol=app.label(item[0].substring(0,1),19);symbol.setTypeface(null,Typeface.BOLD);symbol.setGravity(android.view.Gravity.CENTER);GradientDrawable tile=new GradientDrawable();tile.setColor(app.pale);tile.setCornerRadius(app.dp(12));symbol.setBackground(tile);symbol.setTextColor(app.teal);card.addView(symbol,app.dp(40),app.dp(40));
        TextView name=app.label(item[0],17);
        name.setTypeface(null,Typeface.BOLD);
        card.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        TextView code=app.label("›",22);
        code.setTypeface(Typeface.MONOSPACE);
        code.setMaxWidth(app.dp(132));
        code.setTextColor(app.teal);
        card.addView(code);
        return outer;
    }
}
