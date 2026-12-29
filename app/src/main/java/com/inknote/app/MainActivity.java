package com.inknote.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private DrawingView drawingView;
    private TextView penButton, pencilButton, highlighterButton, eraserButton;
    private final int[] palette = new int[]{Color.BLACK, Color.rgb(40, 92, 210), Color.rgb(210, 55, 65), Color.rgb(20, 135, 90), Color.rgb(130, 75, 180)};
    private int paletteIndex = 0;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(247,248,252));
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(247,248,252));

        TextView title = new TextView(this);
        title.setText("InkNote"); title.setTextSize(20); title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setTextColor(Color.rgb(28,35,54)); title.setPadding(dp(18),dp(12),dp(18),dp(8));
        root.addView(title, new LinearLayout.LayoutParams(-1, -2));

        HorizontalScrollView scroller = new HorizontalScrollView(this);
        scroller.setHorizontalScrollBarEnabled(false);
        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL); tools.setGravity(Gravity.CENTER_VERTICAL);
        tools.setPadding(dp(10),dp(6),dp(10),dp(8));
        penButton = tool("Pen", true); pencilButton = tool("Pencil", false);
        highlighterButton = tool("Highlight", false); eraserButton = tool("Eraser", false);
        tools.addView(penButton); tools.addView(pencilButton); tools.addView(highlighterButton); tools.addView(eraserButton);
        tools.addView(tool("Color", false)); tools.addView(tool("−", false)); tools.addView(tool("+", false));
        tools.addView(tool("Undo", false)); tools.addView(tool("Clear", false)); tools.addView(tool("Save", false));
        scroller.addView(tools); root.addView(scroller, new LinearLayout.LayoutParams(-1, dp(56)));

        drawingView = new DrawingView(this);
        drawingView.setBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams canvasParams = new LinearLayout.LayoutParams(-1, 0, 1f);
        canvasParams.setMargins(dp(10), dp(4), dp(10), dp(8));
        root.addView(drawingView, canvasParams);

        TextView hint = new TextView(this);
        hint.setText("Use your REDMI Smart Pen to write  •  Notes save automatically");
        hint.setTextSize(12); hint.setTextColor(Color.rgb(105,112,128)); hint.setGravity(Gravity.CENTER);
        hint.setPadding(dp(8),dp(4),dp(8),dp(12)); root.addView(hint);
        setContentView(root);

        penButton.setOnClickListener(v -> setTool(DrawingView.Tool.PEN));
        pencilButton.setOnClickListener(v -> setTool(DrawingView.Tool.PENCIL));
        highlighterButton.setOnClickListener(v -> setTool(DrawingView.Tool.HIGHLIGHTER));
        eraserButton.setOnClickListener(v -> setTool(DrawingView.Tool.ERASER));
        tools.getChildAt(4).setOnClickListener(v -> { paletteIndex = (paletteIndex + 1) % palette.length; drawingView.setColor(palette[paletteIndex]); });
        tools.getChildAt(5).setOnClickListener(v -> drawingView.changeWidth(-0.5f));
        tools.getChildAt(6).setOnClickListener(v -> drawingView.changeWidth(0.5f));
        tools.getChildAt(7).setOnClickListener(v -> drawingView.undo());
        tools.getChildAt(8).setOnClickListener(v -> { drawingView.clearPage(); Toast.makeText(this,"Page cleared",Toast.LENGTH_SHORT).show(); });
        tools.getChildAt(9).setOnClickListener(v -> { drawingView.saveNow(); Toast.makeText(this,"Note saved on this tablet",Toast.LENGTH_SHORT).show(); });
        drawingView.loadSaved();
    }

    private void setTool(DrawingView.Tool tool) {
        drawingView.setTool(tool);
        penButton.setAlpha(tool == DrawingView.Tool.PEN ? 1f : .55f);
        pencilButton.setAlpha(tool == DrawingView.Tool.PENCIL ? 1f : .55f);
        highlighterButton.setAlpha(tool == DrawingView.Tool.HIGHLIGHTER ? 1f : .55f);
        eraserButton.setAlpha(tool == DrawingView.Tool.ERASER ? 1f : .55f);
    }

    private TextView tool(String label, boolean selected) {
        TextView v = new TextView(this); v.setText(label); v.setTextSize(13); v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        v.setTextColor(Color.rgb(35,45,68)); v.setGravity(Gravity.CENTER); v.setPadding(dp(13),dp(9),dp(13),dp(9));
        v.setBackgroundResource(android.R.drawable.btn_default); v.setAlpha(selected ? 1f : .75f);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(42)); p.setMargins(dp(3),0,dp(3),0); v.setLayoutParams(p); return v;
    }
    private int dp(float n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }
    @Override protected void onPause() { if (drawingView != null) drawingView.saveNow(); super.onPause(); }
}
