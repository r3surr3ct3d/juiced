package org.openjuice.android;

import android.content.Context;
import android.graphics.*;
import android.view.*;

final class TouchView extends View {
  TouchConfig config;
  boolean driving, editing;
  int selected = -1;
  java.util.function.IntConsumer selection;
  private final Paint paint = new Paint(3);
  private final TouchState state;
  private int drag = -1;
  private boolean gameDriving = false;
  private boolean manualOverride = false;
  private int togglePointer = -1;

  TouchView(Context c, TouchConfig config, boolean editing, TouchState.Sink sink) {
    super(c);
    this.config = config;
    this.editing = editing;
    this.driving = editing;
    this.gameDriving = editing;
    state = new TouchState(sink);
    setContentDescription(
        editing ? "Touch layout preview. Drag buttons to reposition." : "On-screen game controls");
    setFocusable(false);
  }

  void clear() {
    togglePointer = -1;
    state.clear();
    invalidate();
  }

  void driving(boolean value) {
    if (!editing && gameDriving == value && !manualOverride && driving == value) return;
    gameDriving = value;
    manualOverride = false;
    applyDriving(value);
  }

  private void applyDriving(boolean value) {
    if (driving != value) {
      clear();
      driving = value;
      selected = -1;
      if (selection != null) selection.accept(-1);
      invalidate();
    }
  }

  private float toggleR() {
    return Math.min(getWidth(), getHeight()) * .048f;
  }

  private float toggleX() {
    return Math.max(toggleR() + Ui.dp(getContext(), 6), getWidth() * .065f);
  }

  private float toggleY() {
    return Math.max(toggleR() + Ui.dp(getContext(), 6), getHeight() * .11f);
  }

  private boolean hitToggle(float px, float py) {
    float dx = px - toggleX(), dy = py - toggleY();
    float hr = toggleR() * 1.35f;
    return dx * dx + dy * dy <= hr * hr;
  }

  private float radius(int i) {
    return Math.min(getWidth(), getHeight())
        * .067f
        * (driving ? config.sizes[i] : config.menuSizes[i]);
  }

  private float x(int i) {
    return Math.max(
        radius(i),
        Math.min(
            getWidth() - radius(i),
            (driving ? config.positions[i][0] : TouchConfig.MENU[i][0]) * getWidth()));
  }

  private float y(int i) {
    return Math.max(
        radius(i),
        Math.min(
            getHeight() - radius(i),
            (driving ? config.positions[i][1] : TouchConfig.MENU[i][1]) * getHeight()));
  }

  private int action(int i) {
    return driving ? config.actions[i] : TouchConfig.MENU_ACTIONS[i];
  }

  private int hit(float x, float y) {
    int nearest = -1;
    float distance = Float.MAX_VALUE;
    for (int i = (driving ? TouchConfig.DRIVE.length : TouchConfig.MENU.length) - 1; i >= 0; i--) {
      float dx = x - x(i), dy = y - y(i);
      float hitRadius = editing ? Math.max(radius(i), Ui.dp(getContext(), 22)) : radius(i) * 1.14f;
      float d = dx * dx + dy * dy;
      if (d <= hitRadius * hitRadius && d < distance) {
        nearest = i;
        distance = d;
      }
    }
    return nearest;
  }

  @Override
  protected void onDraw(Canvas c) {
    super.onDraw(c);
    if (editing) {
      c.drawColor(Ui.INK);
      paint.setColor(0xff465054);
      paint.setStrokeWidth(2);
      c.drawLine(getWidth() * .4f, 0, getWidth() * .22f, getHeight(), paint);
      c.drawLine(getWidth() * .6f, 0, getWidth() * .78f, getHeight(), paint);
      paint.setColor(0xffbec5bf);
      paint.setTextAlign(Paint.Align.CENTER);
      paint.setTextSize(Ui.dp(getContext(), 13));
      c.drawText(
          driving ? "Drag a button • Tap to remap" : "Tap a menu button to resize",
          getWidth() / 2f,
          getHeight() / 2f,
          paint);
    }
    for (int i = 0; i < (driving ? TouchConfig.DRIVE.length : TouchConfig.MENU.length); i++) {
      int a = action(i);
      boolean down = state.held(a);
      float r = radius(i);
      paint.setStyle(Paint.Style.FILL);
      paint.setColor(down || editing && selected == i ? Ui.ORANGE : 0xff202a30);
      paint.setAlpha(down ? 225 : (int) (255 * config.opacity));
      c.drawCircle(x(i), y(i), r, paint);
      paint.setStyle(Paint.Style.STROKE);
      paint.setStrokeWidth(Ui.dp(getContext(), down ? 2 : 1));
      paint.setColor(down ? 0xffffcbb0 : 0xffe8eee9);
      paint.setAlpha((int) (255 * config.opacity));
      c.drawCircle(x(i), y(i), r, paint);
      paint.setStyle(Paint.Style.FILL);
      paint.setColor(Ui.WHITE);
      paint.setAlpha(230);
      paint.setTextAlign(Paint.Align.CENTER);
      paint.setTypeface(Typeface.create("sans-serif-medium", 0));
      String label =
          !driving && i == 2
              ? "▲"
              : !driving && i == 3 ? "▼" : driving && a == 5 ? "Pause" : TouchConfig.SHORT[a];
      paint.setTextSize(Math.min(Ui.dp(getContext(), 14), r * .45f));
      c.drawText(label, x(i), y(i) - (paint.ascent() + paint.descent()) / 2, paint);
    }

    if (!editing) {
      float tx = toggleX(), ty = toggleY(), tr = toggleR();
      paint.setStyle(Paint.Style.FILL);
      paint.setColor(manualOverride ? 0xff3b281c : 0xff202a30);
      paint.setAlpha((int) (255 * Math.min(.85f, config.opacity + .1f)));
      c.drawCircle(tx, ty, tr, paint);
      paint.setStyle(Paint.Style.STROKE);
      paint.setStrokeWidth(Ui.dp(getContext(), manualOverride ? 2 : 1));
      paint.setColor(manualOverride ? Ui.ORANGE : 0xffe8eee9);
      paint.setAlpha(220);
      c.drawCircle(tx, ty, tr, paint);
      paint.setStyle(Paint.Style.FILL);
      paint.setColor(Ui.WHITE);
      paint.setAlpha(235);
      paint.setTextAlign(Paint.Align.CENTER);
      paint.setTypeface(Typeface.create("sans-serif-medium", 0));
      paint.setTextSize(Math.min(Ui.dp(getContext(), 12), tr * .48f));
      c.drawText(driving ? "Menu" : "Drive", tx, ty - (paint.ascent() + paint.descent()) / 2, paint);
    }
  }

  @Override
  public boolean onTouchEvent(MotionEvent e) {
    int index = e.getActionIndex(), kind = e.getActionMasked();
    if (kind == MotionEvent.ACTION_CANCEL) {
      clear();
      drag = -1;
      return true;
    }
    if (editing) {

      if (kind == MotionEvent.ACTION_DOWN) {
        drag = hit(e.getX(), e.getY());
        if (drag >= 0) getParent().requestDisallowInterceptTouchEvent(true);
        selected = drag;
        if (selection != null) selection.accept(selected);
      } else if (kind == MotionEvent.ACTION_MOVE && drag >= 0 && driving) {
        config.positions[drag][0] = Math.max(.04f, Math.min(.96f, e.getX() / getWidth()));
        config.positions[drag][1] = Math.max(.08f, Math.min(.92f, e.getY() / getHeight()));
      } else if (kind == MotionEvent.ACTION_UP) {
        drag = -1;
        getParent().requestDisallowInterceptTouchEvent(false);
      }
      invalidate();
      return true;
    }
    int pid = e.getPointerId(index);
    if ((kind == MotionEvent.ACTION_DOWN || kind == MotionEvent.ACTION_POINTER_DOWN)
        && hitToggle(e.getX(index), e.getY(index))) {
      togglePointer = pid;
      manualOverride = true;
      applyDriving(!driving);
      return true;
    }
    if (kind == MotionEvent.ACTION_UP || kind == MotionEvent.ACTION_POINTER_UP) {
      if (pid == togglePointer) togglePointer = -1;
      else state.release(pid);
    } else {
      for (int i = 0; i < e.getPointerCount(); i++) {
        int id = e.getPointerId(i);
        if (id == togglePointer) continue;
        int slot = hit(e.getX(i), e.getY(i));
        state.update(id, slot < 0 ? -1 : action(slot));
      }
    }
    invalidate();
    return true;
  }

  @Override
  protected void onWindowVisibilityChanged(int visibility) {
    super.onWindowVisibilityChanged(visibility);
    if (visibility != VISIBLE && state != null) clear();
  }

  @Override
  protected void onDetachedFromWindow() {
    clear();
    super.onDetachedFromWindow();
  }
}
