package app.dzire.dash;
import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Simple original sedan drawing. */
public class CarView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    public CarView(Context c) { super(c); }
    @Override protected void onDraw(Canvas c) {
        float s = Math.min(getWidth() / 100f, getHeight() / 40f);
        c.translate((getWidth() - 100 * s) / 2, (getHeight() - 40 * s) / 2);
        c.scale(s, s);
        Path body = new Path();
        body.moveTo(4, 30); body.lineTo(5, 20); body.lineTo(18, 18);
        body.quadTo(32, 5, 50, 6); body.quadTo(64, 6, 74, 17);
        body.lineTo(90, 19); body.quadTo(97, 21, 96, 30); body.close();
        p.setColor(Color.rgb(200, 205, 212)); c.drawPath(body, p);
        p.setColor(Color.rgb(30, 40, 55));
        Path glass = new Path();
        glass.moveTo(24, 17); glass.quadTo(34, 8, 49, 9);
        glass.quadTo(61, 9, 69, 17); glass.close();
        c.drawPath(glass, p);
        for (int x : new int[]{23, 77}) {
            p.setColor(Color.BLACK); c.drawCircle(x, 30, 8, p);
            p.setColor(Color.GRAY); c.drawCircle(x, 30, 4, p);
        }
    }
}
