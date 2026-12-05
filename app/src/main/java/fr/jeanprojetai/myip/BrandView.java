package fr.jeanprojetai.myip;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Canvas counterpart of the adaptive vector icon, independent of theme drawable caches. */
final class BrandView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final int ink, hole, dot;
    private final android.graphics.drawable.Drawable relief;
    BrandView(Context context, boolean night) {
        super(context); setContentDescription(context.getString(R.string.brand_description));
        ink = context.getColor(night ? R.color.night_red : R.color.brand_accent);
        hole = night ? Color.BLACK : Color.rgb(16, 39, 43); dot = night ? ink : Color.WHITE;
        relief = night ? null : context.getDrawable(R.drawable.ic_mark);
    }
    @Override protected void onDraw(Canvas canvas) {
        if (relief != null) { relief.setBounds(0, 0, getWidth(), getHeight()); relief.draw(canvas); return; }
        super.onDraw(canvas); canvas.save(); canvas.scale(getWidth() / 108f, getHeight() / 108f);
        paint.setStyle(Paint.Style.FILL); paint.setColor(ink);
        path.reset(); path.moveTo(54, 21); path.cubicTo(39, 21, 29, 31, 29, 45); path.cubicTo(29, 63, 54, 86, 54, 86);
        path.cubicTo(54, 86, 79, 63, 79, 45); path.cubicTo(79, 31, 69, 21, 54, 21); path.close(); canvas.drawPath(path, paint);
        paint.setColor(hole); canvas.drawCircle(54, 45, 16, paint);
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(1.8f); paint.setColor(ink);
        canvas.drawLine(38, 45, 70, 45, paint); canvas.drawLine(41, 37, 67, 37, paint); canvas.drawLine(41, 53, 67, 53, paint);
        path.reset(); path.moveTo(54, 29); path.cubicTo(43, 37, 43, 53, 54, 61); canvas.drawPath(path, paint);
        path.reset(); path.moveTo(54, 29); path.cubicTo(65, 37, 65, 53, 54, 61); canvas.drawPath(path, paint);
        paint.setStyle(Paint.Style.FILL); paint.setColor(dot); canvas.drawCircle(69, 24, 4, paint); canvas.restore();
    }
}
