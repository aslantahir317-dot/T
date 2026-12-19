package com.t.assistant;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQUEST_AUDIO = 41;
    private static final int REQUEST_SPEECH = 42;
    private TextView status;
    private TextToSpeech tts;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildScreen();
        tts = new TextToSpeech(this, result -> {
            if (result == TextToSpeech.SUCCESS) tts.setLanguage(new Locale("tr", "TR"));
        });
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(28, 28, 28, 28);
        root.setBackgroundColor(0xFF101426);

        TextView title = new TextView(this);
        title.setText("T ASİSTAN");
        title.setTextSize(30);
        title.setTextColor(0xFF9B91FF);
        title.setGravity(Gravity.CENTER);

        status = new TextView(this);
        status.setText("Merhaba! Ben T. Hazırım.");
        status.setTextSize(17);
        status.setTextColor(0xFFFFFFFF);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 28, 0, 28);

        Button voice = new Button(this);
        voice.setText("🎙 Sesli Komut");
        voice.setOnClickListener(v -> startListening());

        Button roblox = new Button(this);
        roblox.setText("Roblox'u Aç");
        roblox.setOnClickListener(v -> openRoblox());

        root.addView(title);
        root.addView(status);
        root.addView(voice);
        root.addView(roblox);
        setContentView(root);
    }

    private void startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_AUDIO);
            return;
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "T'ye ne yapmasını istediğini söyle");
        try {
            startActivityForResult(intent, REQUEST_SPEECH);
        } catch (Exception e) {
            say("Sesli komut şu anda kullanılamıyor.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_SPEECH && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) handleCommand(results.get(0));
        }
    }

    private void handleCommand(String command) {
        String text = command.toLowerCase(new Locale("tr", "TR"));
        status.setText("Duydum: " + command);
        if (text.contains("roblox")) {
            openRoblox();
        } else {
            say("Bu komutu henüz öğrenmedim.");
        }
    }

    private void openRoblox() {
        Intent launch = getPackageManager().getLaunchIntentForPackage("com.roblox.client");
        if (launch == null) {
            say("Roblox bu telefonda bulunamadı.");
            return;
        }
        status.setText("Roblox açılıyor...");
        startActivity(launch);
    }

    private void say(String message) {
        status.setText(message);
        if (tts != null) tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "T_MESSAGE");
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_AUDIO && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startListening();
        } else if (requestCode == REQUEST_AUDIO) {
            say("Sesli komut için mikrofon izni gerekiyor.");
        }
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}
