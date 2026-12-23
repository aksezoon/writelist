package com.example.textlink;

import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.widget.*;
import java.io.*;
import java.net.*;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private EditText address, text;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);

        address = new EditText(this);
        address.setHint("Адрес ПК, например 192.168.43.100:8765");
        address.setSingleLine(true);
        address.setText(getPreferences(MODE_PRIVATE).getString("address", ""));
        text = new EditText(this);
        text.setHint("Текст");
        text.setGravity(android.view.Gravity.TOP);

        root.addView(address);
        root.addView(text, new LinearLayout.LayoutParams(-1, 0, 1));
        button(root, "Отправить на ПК", () -> request(text.getText().toString()));
        button(root, "Получить с ПК", () -> request(null));
        button(root, "Копировать", () -> {
            ClipboardManager c = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            c.setPrimaryClip(ClipData.newPlainText("text", text.getText()));
        });
        setContentView(root);

    }

    private void button(LinearLayout root, String title, Runnable action) {
        Button b = new Button(this);
        b.setText(title);
        b.setOnClickListener(v -> action.run());
        root.addView(b);
    }

    private void request(String toSend) {
        String host = address.getText().toString().trim();
        getPreferences(MODE_PRIVATE).edit().putString("address", host).apply();
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL("http://" + host + "/text").openConnection();
                c.setConnectTimeout(4000);
                c.setReadTimeout(4000);
                c.setRequestProperty("X-App", "1");
                if (toSend != null) {
                    c.setDoOutput(true);
                    try (OutputStream out = c.getOutputStream()) {
                        out.write(toSend.getBytes("UTF-8"));
                    }
                }
                if (c.getResponseCode() != 200) throw new IOException("код " + c.getResponseCode());
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                try (InputStream in = c.getInputStream()) {
                    byte[] chunk = new byte[4096];
                    for (int n; (n = in.read(chunk)) != -1; ) buffer.write(chunk, 0, n);
                }
                if (toSend == null) {
                    String got = new JSONObject(buffer.toString("UTF-8")).getString("text");
                    runOnUiThread(() -> text.setText(got));
                }
                toast(toSend == null ? "Получено" : "Отправлено");
            } catch (Exception e) {
                toast("Нет связи: " + e.getMessage());
            }
        }).start();
    }

    private void toast(String message) {
        runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_SHORT).show());
    }
}
