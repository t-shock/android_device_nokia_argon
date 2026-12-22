package com.nokia.guide;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private TextView makeHeader(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.parseColor("#FFD600"));
        tv.setTextSize(15);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(0, 14, 0, 4);
        return tv;
    }

    private TextView makeBody(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(13);
        tv.setLineSpacing(2f, 1.15f);
        return tv;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#121212"));
        scroll.setFocusable(true);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(12, 10, 12, 16);

        layout.addView(makeHeader("VOLUME CONTROL (ANYWHERE)"));
        layout.addView(makeBody(
            "- Hold Green CALL (0.4s): Volume Popup\n" +
            "- Up / Down: Volume Up / Down\n" +
            "- Left / Right: Ring / Media / Call / Alarm\n" +
            "- #: Cycle Ring / Vibrate / Silent\n" +
            "- OK, Back, or wait 3.5s: Close"
        ));

        layout.addView(makeHeader("CALLS & SLIDER FLAP"));
        layout.addView(makeBody(
            "- Open flap: Wake screen / Answer call\n" +
            "- Close flap: End call & Sleep screen\n" +
            "- Red End key: Hang up / Reject call\n" +
            "- Any key (flap open): Wake screen"
        ));

        layout.addView(makeHeader("MOUSE CURSOR MODE"));
        layout.addView(makeBody(
            "- Hold * (0.5s): Turn Mouse ON\n" +
            "- D-Pad: Move cursor\n" +
            "- Center (OK): Click / Hold to drag\n" +
            "- 2 / 8: Scroll Up / Down\n" +
            "- 1: Open Notifications\n" +
            "- 3: Open Quick Settings\n" +
            "- 0: Close Status Bar\n" +
            "- *, Back, or Home: Exit Mouse"
        ));

        layout.addView(makeHeader("STATUS BAR SHORTCUT"));
        layout.addView(makeBody(
            "- Hold # (0.5s): Drop down Status Bar\n" +
            "  (works anytime, no mouse needed)"
        ));

        layout.addView(makeHeader("KEYPAD MAPPING"));
        layout.addView(makeBody(
            "- Soft Left: Home\n" +
            "- Soft Right: Back\n" +
            "- Center: OK / Select\n" +
            "- Power / End: Backspace / Wake"
        ));

        layout.addView(makeHeader("T9 KEYBOARD (TT9)"));
        layout.addView(makeBody(
            "- #: Switch T9 / ABC / 123\n" +
            "- *: Symbols & Punctuation\n" +
            "- Open TT9 app to add languages"
        ));

        scroll.addView(layout);
        setContentView(scroll);
    }
}
