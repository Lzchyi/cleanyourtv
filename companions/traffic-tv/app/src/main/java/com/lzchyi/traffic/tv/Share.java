package com.lzchyi.traffic.tv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

final class Share extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float down, total;
    Share(Context context,long d,long u,long max) {
        super(context);
        down=d/(float)Math.max(1,max);
        total=(d+u)/(float)Math.max(1,max);
    }
    @Override protected void onDraw(Canvas canvas) {
        float h=getHeight(), w=getWidth();
        float t=Math.min(w,Math.max(total>0 ? h : 0,total*w));
        float d=total>0 ? t*down/total : 0;
        paint.setColor(0x22bed5e8);
        canvas.drawRoundRect(0,0,w,h,h/2,h/2,paint);
        paint.setColor(MainActivity.LILAC);
        canvas.drawRoundRect(0,0,t,h,h/2,h/2,paint);
        canvas.save();
        canvas.clipRect(0,0,d,h);
        paint.setColor(MainActivity.MINT);
        canvas.drawRoundRect(0,0,t,h,h/2,h/2,paint);
        canvas.restore();
    }
}
