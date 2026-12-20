package com.lzchyi.traffic.tv;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Trailing minute of device interface counters. A pause creates a gap, not a zero. */
final class Graph extends View {
    private final long[] time = new long[66];
    private final double[] rx = new double[66], tx = new double[66];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path line = new Path();
    private final float density;
    private long latest;
    private double max;
    private int position;
    Graph(Context c) {
        super(c);
        density=c.getResources().getDisplayMetrics().density;
        paint.setTypeface(c.getResources().getFont(R.font.outfit_regular));
    }
    void add(long now, double down, double up) {
        latest=now;
        time[position]=now;
        rx[position]=down;
        tx[position]=up;
        position=(position+1)%time.length;
        max=1000;
        for(int i=0;i<time.length;i++) if(time[i]>latest-60000)
            max=Math.max(max,Math.max(rx[i],tx[i]));
        invalidate();
    }
    @Override protected void onDraw(Canvas c) {
        c.save();
        c.scale(density,density);
        float w=getWidth()/density-4;
        float bottom=getHeight()/density-23;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xffa8bacb);
        paint.setTextSize(11);
        paint.setTextAlign(Paint.Align.LEFT);
        c.drawText("Last 60 seconds",1,11,paint);
        paint.setTextAlign(Paint.Align.RIGHT);
        c.drawText("Scale   "+Totals.rate(max),w,11,paint);
        for(int i=0;i<3;i++) {
            float y=22+(bottom-22)*i/2;
            paint.setStrokeWidth(0.65f);
            paint.setColor(0x28b4d7dc);
            c.drawLine(1,y,w,y,paint);
        }
        for(int i=0;i<=4;i++) {
            paint.setTextAlign(i==0 ? Paint.Align.LEFT : i==4 ? Paint.Align.RIGHT : Paint.Align.CENTER);
            paint.setColor(0xff91a7bd);
            c.drawText(i==4 ? "Now" : "−"+(60-i*15)+"s",1+(w-1)*i/4,bottom+17,paint);
        }
        drawCurve(c,rx,MainActivity.MINT,w,bottom);
        drawCurve(c,tx,MainActivity.LILAC,w,bottom);
        c.restore();
    }
    private void drawCurve(Canvas c,double[] data,int color,float w,float bottom) {
        line.reset();
        long previous=0;
        float x=0,y=0;
        for (int n=0;n<time.length;n++) {
            int i=(position+n)%time.length;
            if (time[i]==0 || time[i]<latest-60000 || data[i]<0) continue;
            x=w-(latest-time[i])*(w-1)/60000f;
            y=bottom-(bottom-22)*(float)(data[i]/max);
            if(previous==0 || time[i]-previous>1800) line.moveTo(x,y);
            else line.lineTo(x,y);
            previous=time[i];
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setColor(color);
        paint.setStrokeWidth(1.6f);
        c.drawPath(line,paint);
        if(previous==latest && previous>0) {
            paint.setStyle(Paint.Style.FILL);
            c.drawCircle(x,y,3,paint);
        }
    }
}
