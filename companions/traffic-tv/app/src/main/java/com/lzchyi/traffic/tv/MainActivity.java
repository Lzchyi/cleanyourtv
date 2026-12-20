package com.lzchyi.traffic.tv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.*;
import android.os.*;
import android.provider.Settings;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.style.RelativeSizeSpan;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;

public final class MainActivity extends Activity {
    static final int MINT=0xff66e6ce, LILAC=0xffb0b4ff;
    private static final int WHITE=0xfff2f6fc, MUTED=0xffa6b6cb, DEEP=0xff0a111e;
    private static final int FILL=-1, WRAP=-2;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final String[] sortNames={"Total", "Upload", "Background", "Download"};
    private final String[] ranges={"Today","7 days","30 days","Watch"};
    private final TextView[] tabs=new TextView[ranges.length];
    private Typeface normal,bold;
    private SharedPreferences prefs;
    private TextView rx,tx,downloaded,uploaded,status,summary,sort,foot,refresh;
    private LinearLayout list;
    private ScrollView scroller;
    private Graph graph;
    private Report report;
    private int range, order, generation, request;
    private long last,prevRx,prevTx;
    private boolean active;
    private Dialog modal;

    private int dp(int n) {return Math.round(getResources().getDisplayMetrics().density*n);}
    private int size(int n) {return n<0 ? n : dp(n);}
    private LinearLayout box(boolean horizontal) {
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(horizontal ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        if(horizontal) l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    private <T extends View> T add(LinearLayout parent,T child,int width,int height,int gap) {
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(size(width),size(height));
        if(width==0 || height==0) lp.weight=1;
        if(parent.getOrientation()==LinearLayout.HORIZONTAL) lp.leftMargin=dp(gap);
        else lp.topMargin=dp(gap);
        parent.addView(child,lp);
        return child;
    }
    private GradientDrawable panel(int fill,int border,int radius) {
        GradientDrawable g=new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radius));
        if(border!=0) g.setStroke(dp(1),border);
        return g;
    }
    private TextView label(String title,int font,int color) {
        TextView t=new TextView(this);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setTextSize(font);
        t.setTypeface(normal);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        t.setText(title);
        return t;
    }
    private TextView text(LinearLayout l,String title,int font,int color,int width,int height,int gap) {
        return add(l,label(title,font,color),width,height,gap);
    }
    private TextView action(String title,Runnable click) {
        TextView t=label(title,13,WHITE);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(bold);
        t.setFocusable(true);
        t.setOnClickListener(v->click.run());
        t.setOnFocusChangeListener((v,f)->style(t));
        style(t);
        return t;
    }
    private void style(TextView b) {
        boolean focus=b.hasFocus(),selected=b.isSelected();
        b.setTextColor(focus ? DEEP : selected ? MINT : WHITE);
        b.setBackground(panel(focus ? WHITE : selected ? 0xff173b3f : 0xff1a2639,
                selected && !focus ? 0xff38716d : 0,10));
    }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        normal=getResources().getFont(R.font.outfit_regular);
        bold=getResources().getFont(R.font.outfit_medium);
        prefs=getSharedPreferences("dashboard",MODE_PRIVATE);
        range=prefs.getInt("range",0);
        if (range==3 && !getSharedPreferences("interval",MODE_PRIVATE).contains("when")) range=0;
        order=prefs.getInt("sort",0);
        LinearLayout page=box(false);
        page.setPadding(dp(42),dp(21),dp(42),dp(15));
        page.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff0e202c,0xff0a101d,0xff101428}));
        LinearLayout header=add(page,box(true),FILL,34,0);
        ImageView icon=add(header,new ImageView(this),32,32,0);
        icon.setImageResource(R.drawable.mark);
        text(header,"Traffic TV",24,WHITE,0,FILL,10).setTypeface(bold);
        status=text(header,"",13,MINT,WRAP,FILL,0);
        TextClock clock=add(header,new TextClock(this),WRAP,FILL,22);
        clock.setFormat24Hour("HH:mm");
        clock.setFormat12Hour("h:mm a");
        clock.setGravity(Gravity.CENTER);
        clock.setTypeface(bold);
        clock.setTextSize(16);
        clock.setTextColor(WHITE);

        LinearLayout strip=add(page,box(true),FILL,136,15);
        strip.setPadding(dp(20),dp(12),dp(18),dp(12));
        strip.setBackground(panel(0xff132131,0xff223647,17));
        LinearLayout down=add(strip,box(false),166,95,0);
        LinearLayout up=add(strip,box(false),166,95,14);
        text(down,"↓   Download",15,MINT,FILL,20,0).setTypeface(bold);
        text(up,"↑   Upload",15,LILAC,FILL,20,0).setTypeface(bold);
        rx=text(down,"—",34,WHITE,FILL,46,2);
        tx=text(up,"—",34,WHITE,FILL,46,2);
        downloaded=text(down,"",12,MUTED,FILL,19,3);
        uploaded=text(up,"",12,MUTED,FILL,19,3);
        add(strip,new View(this),1,86,0).setBackgroundColor(0x32acbdcf);
        graph=add(strip,new Graph(this),0,FILL,20);

        LinearLayout toolbar=add(page,box(true),FILL,34,18);
        summary=text(toolbar,"App activity",19,WHITE,0,FILL,0);
        summary.setTypeface(bold);
        for(int i=0;i<tabs.length;i++) {
            final int selected=i;
            tabs[i]=add(toolbar,action(ranges[i],()->select(selected)),i==2 ? 80 : 67,FILL,6);
        }
        sort=add(toolbar,action("",()->{
            order=(order+1)%sortNames.length;
            prefs.edit().putInt("sort",order).apply();
            if(report!=null) showReport();
        }),150,FILL,12);
        refresh=add(toolbar,action("Refresh",()->load()),80,FILL,6);
        LinearLayout titles=add(page,box(true),FILL,27,8);
        titles.setPadding(dp(14),0,dp(14),0);
        text(titles,"APPLICATION",11,MUTED,0,FILL,0).setLetterSpacing(.08f);
        column(titles,"DOWNLOAD",MINT,true);
        column(titles,"UPLOAD",LILAC,true);
        column(titles,"BACKGROUND",MUTED,true);
        scroller=add(page,new ScrollView(this),FILL,0,0);
        scroller.setVerticalScrollBarEnabled(false);
        scroller.setOverScrollMode(View.OVER_SCROLL_NEVER);
        list=box(false);
        scroller.addView(list,new ScrollView.LayoutParams(FILL,WRAP));
        foot=text(page,"Reading Android network history…",12,MUTED,FILL,18,7);
        setContentView(page);
        markSelection();
        tabs[range].requestFocus();
    }
    private TextView column(LinearLayout row,String s,int color,boolean title) {
        TextView t=text(row,s,title ? 11 : 15,color,115,FILL,2);
        t.setGravity(Gravity.CENTER_VERTICAL|Gravity.END);
        if(title) t.setLetterSpacing(.06f);
        return t;
    }
    private void markSelection() {
        for (int i=0;i<tabs.length;i++) {
            tabs[i].setSelected(i==range);
            style(tabs[i]);
        }
        sort.setText("Sort by  ·  "+sortNames[order]);
    }
    private void select(int i) {
        if (i==3) { watchDialog(); return; }
        changePeriod(i);
    }
    private void changePeriod(int i) {
        range=i;
        prefs.edit().putInt("range",i).apply();
        markSelection();
        load();
    }
    private String transport() {
        ConnectivityManager manager=getSystemService(ConnectivityManager.class);
        NetworkCapabilities n=manager.getNetworkCapabilities(manager.getActiveNetwork());
        if (n==null) return "Offline";
        if (n.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return "VPN";
        if (n.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) return "Ethernet";
        return n.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ? "Wi-Fi" : "Connected";
    }
    private void load() { load(false); }

    private void load(boolean reset) {
        final int id=++request;
        boolean watch=range==3;
        long start=Report.start(new int[]{1,7,30,1}[range]);
        foot.setText("Reading Android network history…");
        worker.execute(()->{
            Report next=Report.read(getApplicationContext(),start,watch,reset);
            ui.post(()->{
                if (!active || id!=request) return;
                report=next;
                showReport();
            });
        });
    }
    private static String date(long time) {
        return new SimpleDateFormat("d MMM, HH:mm",Locale.getDefault()).format(new Date(time));
    }
    private void showReport() {
        markSelection();
        list.removeAllViews();
        scroller.scrollTo(0,0);
        summary.setText("App activity"+(report.apps.isEmpty() ? "" : "   ·   "+report.apps.size()));
        String period=range==3 ? "on watch" : ranges[range].toLowerCase(Locale.ROOT);
        downloaded.setText(report.wifi || report.ethernet ? Totals.bytes(report.down)+"  "+period : "All interfaces");
        uploaded.setText(report.wifi || report.ethernet ? Totals.bytes(report.up)+"  "+period : "All interfaces");
        if (!report.permitted) {
            text(list,"Allow Usage Access to see per-app totals.",17,WHITE,FILL,36,15);
            add(list,action("Open Usage Access",()->{
                try {startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));}
                catch (RuntimeException e) {foot.setText("Enable Traffic TV in Android’s special app access settings.");}
            }),190,40,12);
            foot.setText("Traffic TV reads Android’s counters on this TV. Live device rates work without access.");
            return;
        }
        if (range==3 && report.apps.isEmpty() && (report.wifi || report.ethernet)) {
            text(list,report.incomplete ? "Counters changed. Restart Watch for a new baseline." :
                    "No new bytes reported yet. Use another app, then return and refresh.",16,WHITE,FILL,40,14);
            foot.setText("Watch compares Android totals. Delayed traffic may appear later.");
            return;
        }
        if (report.apps.isEmpty()) {
            text(list,report.wifi || report.ethernet ? "No usage reported yet. Android can batch recent traffic." :
                    "Android did not return a network report.",16,WHITE,FILL,40,14);
        }
        report.apps.sort((a,b)->Long.compare(b.data.by(order),a.data.by(order)));
        long max=1;
        for (Report.Entry app:report.apps) max=Math.max(max,app.data.total());
        int rank=0;
        for (Report.Entry app:report.apps) row(app,++rank,max);
        foot.setText(report.networks()+"   ·   "+(range==3 ? "Since "+date(report.start) : "Read "+date(report.end))
                +(report.incomplete ? "   ·   Counters changed. Some entries omitted. Restart Watch." :
                        "   ·   Android totals can lag. Background uses Android’s default state.   ·   OK for details"));
    }
    private void row(Report.Entry app,int rank,long max) {
        LinearLayout row=add(list,box(true),FILL,45,rank==1 ? 0 : 4);
        row.setPadding(dp(14),0,dp(14),0);
        row.setFocusable(true);
        row.setClickable(true);
        row.setOnClickListener(v->details(app));
        StateListDrawable states=new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused},panel(0xff1b3744, MINT,10));
        states.addState(new int[0],panel(0x99172538,0,10));
        row.setBackground(states);
        text(row,String.valueOf(rank),12,MUTED,23,FILL,0);
        ImageView icon=add(row,new ImageView(this),25,25,3);
        icon.setImageResource(R.drawable.mark);
        if (app.pkg!=null) {
            int id=request;
            worker.execute(()->{
                try {
                    Drawable d=getPackageManager().getApplicationIcon(app.pkg);
                    ui.post(()->{if (active && request==id) icon.setImageDrawable(d);});
                } catch (PackageManager.NameNotFoundException ignored) {}
            });
        } else icon.setImageResource(android.R.drawable.ic_menu_manage);
        text(row,app.name,15,WHITE,210,FILL,12).setTypeface(bold);
        Totals data=app.data;
        add(row,new Share(this,data.down,data.up,max),0,5,12);
        add(row,new View(this),18,1,0);
        column(row,Totals.bytes(data.down),WHITE,false);
        column(row,Totals.bytes(data.up),WHITE,false);
        column(row,data.unclassified()>0 ? "—" : Totals.bytes(data.other()),MUTED,false);
    }
    private LinearLayout dialog(String title,String subtitle) {
        modal=new Dialog(this);
        modal.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box=box(false);
        box.setBackground(panel(0xff131f32,0xff34475f,20));
        box.setPadding(dp(26),dp(22),dp(26),dp(20));
        text(box,title,24,WHITE,FILL,31,0).setTypeface(bold);
        text(box,subtitle,13,MUTED,FILL,21,2);
        modal.setContentView(box);
        modal.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        modal.getWindow().setDimAmount(.68f);
        modal.show();
        modal.getWindow().setLayout(dp(570),WRAP);
        return box;
    }
    private void breakdown(LinearLayout parent,String name,String down,String up,int color) {
        LinearLayout row=add(parent,box(true),FILL,34,2);
        text(row,name,15,color,0,FILL,0);
        column(row,down,MINT,false);
        column(row,up,LILAC,false);
    }
    private void details(Report.Entry app) {
        Totals t=app.data;
        LinearLayout panel=dialog(app.name,app.description);
        text(panel,date(report.start)+"   –   "+date(report.end)+"     ·     "+report.networks(),13,WHITE,FILL,25,12);
        LinearLayout titles=add(panel,box(true),FILL,25,12);
        text(titles,"ANDROID STATE",11,MUTED,0,FILL,0);
        column(titles,"DOWNLOAD",MINT,true);
        column(titles,"UPLOAD",LILAC,true);
        breakdown(panel,"Foreground",Totals.bytes(t.foregroundDown),Totals.bytes(t.foregroundUp),WHITE);
        breakdown(panel,"Background (default)",Totals.bytes(t.otherDown),Totals.bytes(t.otherUp),WHITE);
        if(t.unclassified()>0) breakdown(panel,"Unclassified",Totals.bytes(t.down-t.foregroundDown-t.otherDown),
                Totals.bytes(t.up-t.foregroundUp-t.otherUp),MUTED);
        add(panel,new View(this),FILL,1,7).setBackgroundColor(0x40b1c3d4);
        breakdown(panel,"Total   ·   "+Totals.bytes(t.total()),Totals.bytes(t.down),Totals.bytes(t.up),WHITE);
        text(panel,"Background can include playback. These totals alone cannot prove sharing.",13,MUTED,FILL,24,6);
        LinearLayout buttons=add(panel,box(true),FILL,36,16);
        add(buttons,action("Close",()->modal.dismiss()),130,FILL,0).requestFocus();
        add(buttons,action("Watch interval",()->{modal.dismiss();watchDialog();}),165,FILL,10);
    }
    private void watchDialog() {
        long start=getSharedPreferences("interval",MODE_PRIVATE).getLong("when",0);
        LinearLayout panel=dialog("Watch interval",start==0 ? "Set a start time for the whole TV." : "Watching since "+date(start));
        TextView explanation=text(panel,"Save a snapshot of Android’s app totals on this TV. Leave it on Home or use another app, then return to compare. Android may report earlier traffic late. A blank interval cannot confirm zero activity.",15,WHITE,FILL,WRAP,16);
        explanation.setSingleLine(false);
        explanation.setLineSpacing(dp(4),1);
        LinearLayout actions=add(panel,box(true),FILL,37,20);
        if (start>0) add(actions,action("View interval",()->{modal.dismiss();changePeriod(3);}),145,FILL,0).requestFocus();
        TextView button=add(actions,action(start==0 ? "Start watch" : "Restart watch",()->{
            modal.dismiss();
            range=3;
            prefs.edit().putInt("range",3).apply();
            markSelection();
            load(true);
        }),155,FILL,start==0 ? 0 : 10);
        if (start==0) button.requestFocus();
        if (start>0) add(actions,action("Clear",()->{
            getSharedPreferences("interval",MODE_PRIVATE).edit().clear().apply();
            modal.dismiss();
            changePeriod(0);
        }),95,FILL,10);
        else add(actions,action("Cancel",()->modal.dismiss()),120,FILL,10);
    }
    private void updateRate(TextView view,double value) {
        String s=Totals.rate(value);
        SpannableString span=new SpannableString(s);
        span.setSpan(new RelativeSizeSpan(.45f),s.indexOf(' '),s.length(),0);
        view.setText(span);
    }
    private void sample() {
        int session=generation;
        worker.execute(()->{
            long in=TrafficStats.getTotalRxBytes(),out=TrafficStats.getTotalTxBytes();
            long now=SystemClock.elapsedRealtime();
            String link=transport();
            ui.post(()->{
                if (!active || session!=generation) return;
                status.setText("●   "+link+"    /    Live");
                double down=Totals.perSecond(prevRx,in,now-last),up=Totals.perSecond(prevTx,out,now-last);
                if (last!=0) {
                    updateRate(rx,down);
                    updateRate(tx,up);
                    graph.add(now,down,up);
                }
                last=now;
                prevRx=in;
                prevTx=out;
                ui.postDelayed(this::sample,1000);
            });
        });
    }
    @Override protected void onResume() {
        super.onResume();
        active=true;
        last=0;
        updateRate(rx,-1); updateRate(tx,-1);
        sample(); load();
    }
    @Override protected void onPause() {
        active=false;
        generation++;
        request++;
        ui.removeCallbacksAndMessages(null);
        super.onPause();
    }
    @Override protected void onDestroy() {
        if (modal!=null) modal.dismiss();
        worker.shutdownNow();
        super.onDestroy();
    }
}
