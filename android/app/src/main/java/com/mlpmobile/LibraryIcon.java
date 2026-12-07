package com.mlpmobile;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Small platform-neutral line icons, sized in dp by the containing layout. */
final class LibraryIcon extends View {
    private final String kind; private final int color;
    LibraryIcon(Context context,String kind,int color) { super(context);this.kind=kind;this.color=color;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }
    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);c.save();c.scale(getWidth()/24f,getHeight()/24f);
        Paint p=new Paint(3);p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.8f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        switch(kind) {
            case "search": c.drawCircle(10,10,6,p);c.drawLine(14.5f,14.5f,21,21,p);break;
            case "library":
                c.drawRoundRect(3,3,8,21,1,1,p);c.drawRoundRect(10,7,15,21,1,1,p);
                c.save();c.rotate(-12,19,12);c.drawRoundRect(17,3,21,21,1,1,p);c.restore();break;
            case "back": c.drawLine(15,5,8,12,p);c.drawLine(8,12,15,19,p);break;
            case "arrow": c.drawLine(4,12,20,12,p);c.drawLine(14,6,20,12,p);c.drawLine(14,18,20,12,p);break;
            case "play":
                c.drawCircle(12,12,9,p);Path play=new Path();play.moveTo(10,8);play.lineTo(16,12);play.lineTo(10,16);play.close();c.drawPath(play,p);break;
            case "next":
                Path next=new Path();next.moveTo(5,5);next.lineTo(15,12);next.lineTo(5,19);next.close();c.drawPath(next,p);c.drawLine(19,5,19,19,p);break;
            case "studio":
                c.drawRoundRect(3,6,21,21,2,2,p);c.drawLine(3,11,21,11,p);c.drawLine(7,2,3,6,p);c.drawLine(13,2,9,6,p);c.drawLine(19,2,15,6,p);break;
            case "close": c.drawLine(6,6,18,18,p);c.drawLine(6,18,18,6,p);break;
            default:
                c.drawArc(4,4,20,20,35,290,false,p);c.drawLine(20,4,20,9,p);c.drawLine(15,9,20,9,p);
        }
        c.restore();
    }
}
