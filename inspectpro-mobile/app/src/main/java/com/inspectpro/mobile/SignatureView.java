package com.inspectpro.mobile;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/** Vue de dessin au doigt pour capturer une signature, avec ligne guide et texte indicatif. */
public class SignatureView extends View {

    private final Path path = new Path();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint guideLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean empty = true;

    public SignatureView(Context context) {
        this(context, null);
    }

    public SignatureView(Context context, AttributeSet attrs) {
        super(context, attrs);
        float density = context.getResources().getDisplayMetrics().density;

        paint.setColor(Color.parseColor("#0F172A"));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.6f * density);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeCap(Paint.Cap.ROUND);

        guideLinePaint.setColor(Color.parseColor("#CBD5E1"));
        guideLinePaint.setStyle(Paint.Style.STROKE);
        guideLinePaint.setStrokeWidth(1.2f * density);
        guideLinePaint.setPathEffect(new DashPathEffect(new float[]{6f * density, 5f * density}, 0f));

        hintPaint.setColor(Color.parseColor("#94A3B8"));
        hintPaint.setTextAlign(Paint.Align.CENTER);
        hintPaint.setTextSize(13f * density);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float density = getResources().getDisplayMetrics().density;

        // Ligne pointillée discrète en bas de la zone
        float lineY = h - 34f * density;
        float marginX = 24f * density;
        if (w > marginX * 2 && lineY > 0) {
            canvas.drawLine(marginX, lineY, w - marginX, lineY, guideLinePaint);
        }

        // Texte indicatif disparaissant dès que le tracé commence
        if (empty) {
            canvas.drawText("Signer ici au doigt", w / 2f, h - 14f * density, hintPaint);
        } else {
            canvas.drawPath(path, paint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getAction()) {
            case MotionEvent.ACTION_DOWN:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                path.moveTo(x, y);
                path.lineTo(x + 0.1f, y + 0.1f);
                empty = false;
                break;
            case MotionEvent.ACTION_MOVE:
                path.lineTo(x, y);
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                break;
            default:
                return false;
        }
        invalidate();
        return true;
    }

    public void clear() {
        path.reset();
        empty = true;
        invalidate();
    }

    public boolean isEmpty() {
        return empty;
    }

    /** Rend uniquement la signature sur fond blanc (sans ligne guide ni texte indicatif). */
    public Bitmap toBitmap() {
        Bitmap bmp = Bitmap.createBitmap(
                Math.max(1, getWidth()),
                Math.max(1, getHeight()),
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(Color.WHITE);
        canvas.drawPath(path, paint);
        return bmp;
    }
}
