package com.nokia.dialer;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.view.Gravity;
import android.view.KeyEvent;
import android.widget.LinearLayout;
import android.widget.TextView;

public class DialerActivity extends Activity {
    private final StringBuilder num = new StringBuilder();
    private TextView display;
    private TextView hint;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#101010"));
        root.setPadding(12, 16, 12, 12);

        TextView title = new TextView(this);
        title.setText("8110 DIALER");
        title.setTextColor(Color.parseColor("#FFD600"));
        title.setTextSize(13);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(title);

        display = new TextView(this);
        display.setTextColor(Color.WHITE);
        display.setTextSize(26);
        display.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        display.setGravity(Gravity.CENTER);
        display.setPadding(4, 28, 4, 28);
        display.setMinLines(2);
        root.addView(display, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f));

        hint = new TextView(this);
        hint.setTextColor(Color.parseColor("#AAAAAA"));
        hint.setTextSize(11);
        hint.setGravity(Gravity.CENTER_HORIZONTAL);
        hint.setLineSpacing(2f, 1.15f);
        hint.setText("0-9 * # : Type  (Hold 0 = +)\nCALL / OK : Call   End : Del\nUp : Recents   Down : Contacts");
        root.addView(hint);

        setContentView(root);
        handleIntent(getIntent());
        refresh();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
        refresh();
    }

    private void handleIntent(Intent intent) {
        if (intent != null && intent.getData() != null && "tel".equals(intent.getData().getScheme())) {
            String s = intent.getData().getSchemeSpecificPart();
            if (s != null && s.length() > 0) { num.setLength(0); num.append(s); }
        }
    }

    private void refresh() {
        if (num.length() == 0) {
            display.setText("_");
            display.setTextColor(Color.parseColor("#666666"));
        } else {
            display.setText(num.toString());
            display.setTextColor(Color.WHITE);
        }
    }

    private void placeCall() {
        if (num.length() == 0) { openRecents(); return; }
        Intent i = new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(num.toString())));
        try { startActivity(i); num.setLength(0); refresh(); }
        catch (Exception e) { hint.setText("Call error: " + e.getMessage()); }
    }

    private void openRecents() {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setType(CallLog.Calls.CONTENT_TYPE);
            startActivity(i);
        } catch (Exception ignored) {}
    }

    private void openContacts() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI));
        } catch (Exception ignored) {}
    }

    @Override
    public boolean onKeyLongPress(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_0) {
            if (num.length() > 0 && num.charAt(num.length() - 1) == '0')
                num.setCharAt(num.length() - 1, '+');
            else num.append('+');
            refresh();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DEL) { num.setLength(0); refresh(); return true; }
        return super.onKeyLongPress(keyCode, event);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_0) {
            if (event.getRepeatCount() == 0) { event.startTracking(); num.append('0'); refresh(); }
            return true;
        }
        if (keyCode >= KeyEvent.KEYCODE_1 && keyCode <= KeyEvent.KEYCODE_9) {
            if (event.getRepeatCount() == 0) {
                num.append((char)('1' + (keyCode - KeyEvent.KEYCODE_1)));
                refresh();
            }
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_STAR) { if (event.getRepeatCount() == 0) { num.append('*'); refresh(); } return true; }
        if (keyCode == KeyEvent.KEYCODE_POUND) { if (event.getRepeatCount() == 0) { num.append('#'); refresh(); } return true; }
        if (keyCode == KeyEvent.KEYCODE_DEL) {
            if (event.getRepeatCount() == 0) {
                event.startTracking();
                if (num.length() > 0) { num.deleteCharAt(num.length() - 1); refresh(); }
            }
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (num.length() > 0) { num.deleteCharAt(num.length() - 1); refresh(); return true; }
            return super.onKeyDown(keyCode, event);
        }
        if (keyCode == KeyEvent.KEYCODE_CALL || keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
            placeCall();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_UP) { openRecents(); return true; }
        if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) { openContacts(); return true; }
        return super.onKeyDown(keyCode, event);
    }
}
