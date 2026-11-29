package com.example.memorycanvas;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.customview.widget.ExploreByTouchHelper;

import java.util.List;

public class TilesView extends View {
    private static final long MATCH_DELAY = 700;
    private static final long MISMATCH_DELAY = 1400;
    private static final float CARD_ASPECT = 1.14f;
    private static final int[] IMAGE_IDS = {
            R.drawable.card_sun, R.drawable.card_moon, R.drawable.card_planet,
            R.drawable.card_rocket, R.drawable.card_comet, R.drawable.card_satellite
    };
    private static final int[] FACE_NAMES = {
            R.string.face_sun, R.string.face_moon, R.string.face_planet,
            R.string.face_rocket, R.string.face_comet, R.string.face_satellite
    };

    private final MemoryGame game = new MemoryGame();
    private final RectF[] cardBounds = new RectF[MemoryGame.CARD_COUNT];
    private final RectF drawingBounds = new RectF();
    private final Bitmap[] illustrations = new Bitmap[MemoryGame.PAIRS];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final CardAccessibility accessibility;
    private final Runnable resolvePair = this::finishTurn;
    private final float density;
    private final int closedColor;
    private final int outlineColor;
    private final int faceColor;
    private final int starColor;
    private long resolveAt;
    private ProgressListener progressListener;
    private int downCard = -1;

    public TilesView(Context context) {
        this(context, null);
    }

    public TilesView(Context context, AttributeSet attributes) {
        super(context, attributes);
        density = getResources().getDisplayMetrics().density;
        closedColor = ContextCompat.getColor(context, R.color.card_closed);
        outlineColor = ContextCompat.getColor(context, R.color.card_outline);
        faceColor = ContextCompat.getColor(context, R.color.card_open);
        starColor = ContextCompat.getColor(context, R.color.memory_accent);
        for (int index = 0; index < cardBounds.length; index++) {
            cardBounds[index] = new RectF();
        }
        for (int index = 0; index < illustrations.length; index++) {
            illustrations[index] = BitmapFactory.decodeResource(getResources(), IMAGE_IDS[index]);
        }
        accessibility = new CardAccessibility(this);
        ViewCompat.setAccessibilityDelegate(this, accessibility);
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        int columns = width > height * 1.3f ? 6 : 3;
        int rows = MemoryGame.CARD_COUNT / columns;
        float gap = density * 10;
        float cardWidth = Math.max(0, Math.min((width - gap * (columns - 1)) / columns,
                (height - gap * (rows - 1)) / (rows * CARD_ASPECT)));
        float cardHeight = cardWidth * CARD_ASPECT;
        float left = (width - cardWidth * columns - gap * (columns - 1)) / 2;
        float top = (height - cardHeight * rows - gap * (rows - 1)) / 2;
        for (int index = 0; index < cardBounds.length; index++) {
            float x = left + index % columns * (cardWidth + gap);
            float y = top + index / columns * (cardHeight + gap);
            cardBounds[index].set(x, y, x + cardWidth, y + cardHeight);
        }
        accessibility.invalidateRoot();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        for (int index = 0; index < cardBounds.length; index++) {
            if (!game.isMatched(index)) {
                drawCard(canvas, index);
            }
        }
    }

    private void drawCard(Canvas canvas, int index) {
        RectF bounds = cardBounds[index];
        boolean faceUp = game.isFaceUp(index);
        float corner = 14 * density;
        paint.setColor(faceUp ? faceColor : closedColor);
        canvas.drawRoundRect(bounds, corner, corner, paint);
        if (faceUp) {
            float size = bounds.width() * 0.78f;
            drawingBounds.set(bounds.centerX() - size / 2, bounds.centerY() - size / 2,
                    bounds.centerX() + size / 2, bounds.centerY() + size / 2);
            canvas.drawBitmap(illustrations[game.faceAt(index)], null, drawingBounds, paint);
            return;
        }

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(density);
        paint.setColor(outlineColor);
        drawingBounds.set(bounds);
        drawingBounds.inset(density / 2, density / 2);
        canvas.drawRoundRect(drawingBounds, corner, corner, paint);

        float x = bounds.centerX();
        float y = bounds.centerY();
        float symbol = bounds.width() * 0.16f;
        canvas.drawCircle(x, y, symbol * 1.5f, paint);
        paint.setColor(starColor);
        paint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawLine(x - symbol, y, x + symbol, y, paint);
        canvas.drawLine(x, y - symbol, x, y + symbol, paint);
        canvas.drawLine(x - symbol / 2, y - symbol / 2, x + symbol / 2, y + symbol / 2, paint);
        canvas.drawLine(x - symbol / 2, y + symbol / 2, x + symbol / 2, y - symbol / 2, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int card = cardAt(event.getX(), event.getY());
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downCard = card;
                return card >= 0;
            case MotionEvent.ACTION_UP:
                if (card == downCard && openCard(card)) {
                    performClick();
                }
                downCard = -1;
                return true;
            case MotionEvent.ACTION_CANCEL:
                downCard = -1;
                return true;
            default:
                return true;
        }
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    @Override
    public boolean dispatchHoverEvent(MotionEvent event) {
        return accessibility.dispatchHoverEvent(event) || super.dispatchHoverEvent(event);
    }

    private int cardAt(float x, float y) {
        for (int index = 0; index < cardBounds.length; index++) {
            if (!game.isMatched(index) && cardBounds[index].contains(x, y)) {
                return index;
            }
        }
        return -1;
    }

    private boolean openCard(int index) {
        if (!game.select(index)) {
            return false;
        }
        if (game.awaitingResolution()) {
            long delay = game.hasPair() ? MATCH_DELAY : MISMATCH_DELAY;
            resolveAt = SystemClock.uptimeMillis() + delay;
            postDelayed(resolvePair, delay);
        }
        redraw();
        return true;
    }

    private void finishTurn() {
        game.resolve();
        resolveAt = 0;
        redraw();
        publishProgress();
    }

    void newGame() {
        removeCallbacks(resolvePair);
        resolveAt = 0;
        game.start();
        redraw();
        publishProgress();
    }

    void setProgressListener(ProgressListener listener) {
        progressListener = listener;
        publishProgress();
    }

    private void publishProgress() {
        if (progressListener != null) {
            progressListener.onChanged(game.pairsFound(), game.isWon());
        }
    }

    private void redraw() {
        invalidate();
        accessibility.invalidateRoot();
    }

    Bundle saveGame() {
        Bundle state = new Bundle();
        state.putIntArray("cards", game.cards());
        state.putBooleanArray("matches", game.matches());
        state.putInt("first", game.firstCard());
        state.putInt("second", game.secondCard());
        state.putLong("resolve_at", resolveAt);
        return state;
    }

    void restoreGame(Bundle state) {
        int[] cards = state.getIntArray("cards");
        boolean[] matches = state.getBooleanArray("matches");
        if (cards != null && matches != null && cards.length == MemoryGame.CARD_COUNT
                && matches.length == MemoryGame.CARD_COUNT) {
            game.restore(cards, matches, state.getInt("first", -1), state.getInt("second", -1));
            resolveAt = state.getLong("resolve_at");
            if (ViewCompat.isAttachedToWindow(this)) {
                resumePendingTurn();
            }
            redraw();
            publishProgress();
        }
    }

    private void resumePendingTurn() {
        if (game.awaitingResolution()) {
            postDelayed(resolvePair, Math.max(0, resolveAt - SystemClock.uptimeMillis()));
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        resumePendingTurn();
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(resolvePair);
        super.onDetachedFromWindow();
    }

    interface ProgressListener {
        void onChanged(int found, boolean won);
    }

    private final class CardAccessibility extends ExploreByTouchHelper {
        CardAccessibility(View host) {
            super(host);
        }

        @Override
        protected int getVirtualViewAt(float x, float y) {
            int card = cardAt(x, y);
            return card < 0 ? INVALID_ID : card;
        }

        @Override
        protected void getVisibleVirtualViews(List<Integer> ids) {
            for (int index = 0; index < cardBounds.length; index++) {
                if (!game.isMatched(index)) {
                    ids.add(index);
                }
            }
        }

        @Override
        protected void onPopulateNodeForVirtualView(int id, AccessibilityNodeInfoCompat node) {
            Rect bounds = new Rect();
            cardBounds[id].roundOut(bounds);
            node.setBoundsInParent(bounds);
            node.setClassName("android.widget.Button");
            boolean faceUp = game.isFaceUp(id);
            String description = faceUp
                    ? getResources().getString(R.string.open_card, id + 1, getResources().getString(FACE_NAMES[game.faceAt(id)]))
                    : getResources().getString(R.string.closed_card, id + 1);
            node.setContentDescription(description);
            boolean playable = !faceUp && !game.awaitingResolution() && !game.isMatched(id);
            node.setEnabled(playable);
            node.setClickable(playable);
            if (playable) {
                node.addAction(AccessibilityNodeInfoCompat.ACTION_CLICK);
            }
        }

        @Override
        protected boolean onPerformActionForVirtualView(int id, int action, Bundle arguments) {
            return action == AccessibilityNodeInfoCompat.ACTION_CLICK && openCard(id);
        }
    }
}
