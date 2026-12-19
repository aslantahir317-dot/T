package com.t.assistant;

import android.Manifest;
import android.app.Activity;
import android.graphics.Bitmap;
import android.app.AlertDialog;
import android.text.InputType;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;

public class MainActivity extends Activity {
    private static final int REQUEST_AUDIO = 41;
    private static final int REQUEST_SPEECH = 42;
    private static final int REQUEST_CAMERA = 43;
    private static final String PREFS = "t_local_memory";
    private static final String HISTORY = "chat_history";
    private static final String API_KEY = "pojinc_user_key";
    private static final String API_URL = "https://pojinc-api.onrender.com/v1/chat/completions";
    private static final String MODEL = "qwen/qwen3.8-27b";

    private TextView status;
    private TextView chatLog;
    private EditText messageInput;
    private TextToSpeech tts;
    private SharedPreferences memory;
    private String history = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        memory = getSharedPreferences(PREFS, MODE_PRIVATE);
        history = memory.getString(HISTORY, "");
        buildScreen();
        tts = new TextToSpeech(this, result -> {
            if (result == TextToSpeech.SUCCESS) {
                tts.setLanguage(new Locale("tr", "TR"));
            }
        });
        showHistory();
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(18, 18, 18, 18);
        root.setBackgroundColor(0xFF101426);

        TextView title = new TextView(this);
        title.setText("T ASİSTAN");
        title.setTextSize(27);
        title.setTextColor(0xFF9B91FF);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        status = new TextView(this);
        status.setText("Merhaba! Ben T. Hazırım.");
        status.setTextSize(15);
        status.setTextColor(0xFFFFFFFF);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 10, 0, 10);
        root.addView(status);

        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollParams =
                new LinearLayout.LayoutParams(-1, 0, 1f);
        scroll.setLayoutParams(scrollParams);
        chatLog = new TextView(this);
        chatLog.setTextColor(0xFFE8E8F2);
        chatLog.setTextSize(15);
        chatLog.setPadding(12, 12, 12, 12);
        chatLog.setBackgroundColor(0xFF202943);
        scroll.addView(chatLog);
        root.addView(scroll);

        messageInput = new EditText(this);
        messageInput.setSingleLine(true);
        messageInput.setHint("T'ye mesaj yaz...");
        messageInput.setTextColor(0xFFFFFFFF);
        messageInput.setHintTextColor(0xFFAAAAAA);
        root.addView(messageInput);

        Button send = new Button(this);
        send.setText("Mesaj Gönder");
        send.setOnClickListener(v -> sendMessage());
        root.addView(send);

        Button voice = new Button(this);
        voice.setText("🎙 Sesli Komut");
        voice.setOnClickListener(v -> startListening());
        root.addView(voice);

        Button robot = new Button(this);
        robot.setText("3D Robotu Gör");
        robot.setOnClickListener(v -> startActivity(new Intent(this, RobotActivity.class)));
        root.addView(robot);

        Button camera = new Button(this);
        camera.setText("📷 Kamerayla Nesne Tanı");
        camera.setOnClickListener(v -> takePhoto());
        root.addView(camera);

        Button apps = new Button(this);
        apps.setText("📱 Uygulamalarımı Göster");
        apps.setOnClickListener(v -> showInstalledApps());
        root.addView(apps);

        Button roblox = new Button(this);
        roblox.setText("Roblox'u Aç");
        roblox.setOnClickListener(v -> openRoblox());
        root.addView(roblox);

        Button keyButton = new Button(this);
        keyButton.setText("🔑 Pojinc API Anahtarı");
        keyButton.setOnClickListener(v -> editApiKey());
        root.addView(keyButton);

        Button clear = new Button(this);
        clear.setText("Sohbet Geçmişini Temizle");
        clear.setOnClickListener(v -> clearHistory());
        root.addView(clear);

        setContentView(root);
    }

    private void sendMessage() {
        String message = messageInput.getText().toString().trim();
        if (message.isEmpty()) return;
        messageInput.setText("");
        addToHistory("Sen: " + message);
        String reply = createLocalReply(message);
        if (reply != null) {
            addToHistory("T: " + reply);
            say(reply);
        } else {
            askPojinc(message);
        }
    }

    private String createLocalReply(String message) {
        String text = message.toLowerCase(new Locale("tr", "TR"));
        if (text.contains("merhaba") || text.contains("selam")) {
            return "Merhaba! Bugün sana nasıl yardımcı olayım?";
        }
        if (text.contains("nasılsın")) {
            return "İyiyim, teşekkür ederim! Senin için hazırım.";
        }
        if (text.contains("saat")) {
            return "Şu an saat " +
                    new java.text.SimpleDateFormat("HH:mm", Locale.getDefault())
                    .format(new java.util.Date()) + ".";
        }
        if (text.contains("pil") || text.contains("batarya")) {
            android.content.IntentFilter filter =
                    new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED);
            android.content.Intent battery = registerReceiver(null, filter);
            if (battery != null) {
                int level = battery.getIntExtra("level", -1);
                return "Telefonunun pil seviyesi yüzde " + level + ".";
            }
            return "Pil bilgisine şu anda ulaşamadım.";
        }
        if (text.contains("roblox")) {
            openRoblox();
            return "Roblox'u açmayı deniyorum.";
        }
        if (text.startsWith("aç ") || text.startsWith("başlat ")) {
            String appName = text.startsWith("aç ")
                    ? message.substring(3).trim() : message.substring(7).trim();
            if (openAppByName(appName)) return appName + " uygulamasını açıyorum.";
            return appName + " adlı uygulamayı bulamadım.";
        }
        if (text.contains("yardım")) {
            return "Şimdilik sohbet edebilir, saati ve pil seviyesini söyleyebilir, Roblox'u açabilirim.";
        }
        return null;
    }

    private void editApiKey() {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setHint("Pojinc kullanıcı API anahtarı");
        String saved = memory.getString(API_KEY, "");
        if (!saved.isEmpty()) input.setText(saved);
        new AlertDialog.Builder(this)
                .setTitle("Pojinc API anahtarı")
                .setMessage("Anahtar yalnızca bu uygulamanın özel alanında saklanır. GitHub koduna eklenmez.")
                .setView(input)
                .setPositiveButton("Kaydet", (dialog, which) -> {
                    String key = input.getText().toString().trim();
                    if (key.isEmpty()) {
                        memory.edit().remove(API_KEY).apply();
                        say("API anahtarı kaldırıldı.");
                    } else {
                        memory.edit().putString(API_KEY, key).apply();
                        say("Pojinc anahtarı kaydedildi.");
                    }
                })
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    private void askPojinc(String userMessage) {
        String key = memory.getString(API_KEY, "");
        if (key.isEmpty()) {
            String warning = "Gerçek yapay zekâ için Pojinc API anahtarını ekle.";
            addToHistory("T: " + warning);
            say(warning);
            return;
        }
        status.setText("T düşünüyor...");
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(API_URL);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(45000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                connection.setRequestProperty("Authorization", "Bearer " + key);

                JSONArray messages = new JSONArray();
                messages.put(new JSONObject()
                        .put("role", "system")
                        .put("content", "Sen T adlı Türkçe konuşan, yardımcı ve güvenli bir Android asistanısın. Kısa, anlaşılır ve doğru cevap ver. Önceki sohbet mesajlarını bağlam olarak kullan; emin olmadığın bilgileri uydurma."));
                String[] recentLines = history.split("\\n");
                int end = Math.max(0, recentLines.length - 1);
                int start = Math.max(0, end - 12);
                for (int i = start; i < end; i++) {
                    String line = recentLines[i];
                    if (line.startsWith("Sen: ")) {
                        messages.put(new JSONObject().put("role", "user")
                                .put("content", line.substring(5)));
                    } else if (line.startsWith("T: ")) {
                        messages.put(new JSONObject().put("role", "assistant")
                                .put("content", line.substring(3)));
                    }
                }
                messages.put(new JSONObject().put("role", "user").put("content", userMessage));
                JSONObject payload = new JSONObject()
                        .put("model", MODEL)
                        .put("messages", messages)
                        .put("temperature", 0.7)
                        .put("max_tokens", 700);

                try (OutputStream out = connection.getOutputStream()) {
                    out.write(payload.toString().getBytes("UTF-8"));
                }

                int code = connection.getResponseCode();
                InputStream stream = code >= 200 && code < 300
                        ? connection.getInputStream() : connection.getErrorStream();
                StringBuilder body = new StringBuilder();
                if (stream != null) {
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(stream, "UTF-8"))) {
                        String line;
                        while ((line = reader.readLine()) != null) body.append(line);
                    }
                }
                if (code < 200 || code >= 300) {
                    throw new Exception("API HTTP " + code);
                }
                JSONObject json = new JSONObject(body.toString());
                String answer = json.getJSONArray("choices")
                        .getJSONObject(0).getJSONObject("message").getString("content").trim();
                runOnUiThread(() -> {
                    addToHistory("T: " + answer);
                    say(answer);
                });
            } catch (Exception error) {
                runOnUiThread(() -> {
                    String message = "Pojinc bağlantısı başarısız. API anahtarını ve interneti kontrol et.";
                    addToHistory("T: " + message);
                    say(message);
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();
    }

    private void addToHistory(String line) {
        history += line + "\n";
        String[] lines = history.split("\n");
        if (lines.length > 40) {
            StringBuilder recent = new StringBuilder();
            for (int i = lines.length - 40; i < lines.length; i++) {
                recent.append(lines[i]).append("\n");
            }
            history = recent.toString();
        }
        memory.edit().putString(HISTORY, history).apply();
        showHistory();
    }

    private void showHistory() {
        if (chatLog != null) {
            chatLog.setText(history.isEmpty()
                    ? "Sohbet burada görünecek.\nGeçmiş bu telefonda saklanır."
                    : history);
        }
    }

    private void clearHistory() {
        history = "";
        memory.edit().remove(HISTORY).apply();
        showHistory();
        say("Sohbet geçmişini temizledim.");
    }

    private void startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_AUDIO);
            return;
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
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
        if (requestCode == REQUEST_CAMERA && resultCode == RESULT_OK && data != null) {
            Bundle extras = data.getExtras();
            Bitmap photo = extras == null ? null : (Bitmap) extras.get("data");
            if (photo != null) analyzePhoto(photo);
            else say("Fotoğraf alınamadı. Tekrar deneyebilirsin.");
            return;
        }
        if (requestCode == REQUEST_SPEECH && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results =
                    data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) handleCommand(results.get(0));
        }
    }

    private void handleCommand(String command) {
        String text = command.toLowerCase(new Locale("tr", "TR")).trim();
        addToHistory("Sen: " + command);

        if (text.contains("roblox")) {
            openRoblox();
            return;
        }
        if (text.contains("ayarları aç") || text.contains("ayarlar aç")) {
            launchSystemScreen(new Intent(android.provider.Settings.ACTION_SETTINGS),
                    "Ayarlar ekranını açıyorum.");
            return;
        }
        if (text.contains("wi-fi ayar") || text.contains("wifi ayar")) {
            launchSystemScreen(new Intent(android.provider.Settings.ACTION_WIFI_SETTINGS),
                    "Wi-Fi ayarlarını açıyorum.");
            return;
        }
        if (text.contains("bluetooth ayar")) {
            launchSystemScreen(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS),
                    "Bluetooth ayarlarını açıyorum.");
            return;
        }
        if (text.contains("arama ekran") || text.contains("telefon ekran")) {
            launchSystemScreen(new Intent(Intent.ACTION_DIAL),
                    "Telefon arama ekranını açıyorum. Aramayı sen başlatabilirsin.");
            return;
        }
        if (text.contains("alarm") && (text.contains("aç") || text.contains("kur"))) {
            launchSystemScreen(new Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS),
                    "Alarm ekranını açıyorum. Saati oradan ayarlayabilirsin.");
            return;
        }
        if (text.startsWith("aç ") || text.startsWith("başlat ")
                || text.endsWith(" aç")) {
            String appName;
            if (text.startsWith("aç ")) appName = command.substring(3).trim();
            else if (text.startsWith("başlat ")) appName = command.substring(7).trim();
            else appName = command.substring(0, command.length() - 3).trim();
            if (openAppByName(appName)) {
                say(appName + " uygulamasını açıyorum.");
            } else {
                say(appName + " adlı uygulamayı bulamadım.");
            }
            return;
        }
        messageInput.setText(command);
        sendMessage();
    }

    private void takePhoto() {
        Intent cameraIntent = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
        if (cameraIntent.resolveActivity(getPackageManager()) != null) {
            try {
                startActivityForResult(cameraIntent, REQUEST_CAMERA);
            } catch (Exception e) {
                say("Kamera uygulamasını açamadım.");
            }
        } else {
            say("Bu telefonda kullanılabilir kamera uygulaması bulamadım.");
        }
    }

    private void analyzePhoto(Bitmap photo) {
        say("Fotoğrafı inceliyorum...");
        InputImage image = InputImage.fromBitmap(photo, 0);
        com.google.mlkit.vision.label.ImageLabeler labeler =
                ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS);
        labeler.process(image)
                .addOnSuccessListener(labels -> {
                    if (labels == null || labels.isEmpty()) {
                        say("Fotoğrafta belirgin bir nesne tanıyamadım.");
                        return;
                    }
                    StringBuilder result = new StringBuilder("Fotoğrafta şunları görüyorum: ");
                    int count = Math.min(3, labels.size());
                    for (int i = 0; i < count; i++) {
                        if (i > 0) result.append(", ");
                        result.append(labels.get(i).getText());
                    }
                    say(result.toString());
                    addToHistory("T (kamera): " + result);
                })
                .addOnFailureListener(error ->
                        say("Nesne tanıma şu anda başarısız oldu."));
    }

    private void launchSystemScreen(Intent intent, String message) {
        try {
            if (intent.resolveActivity(getPackageManager()) != null) {
                say(message);
                startActivity(intent);
            } else {
                say("Bu ekran bu telefonda açılamıyor.");
            }
        } catch (Exception e) {
            say("Bu ekranı açamadım.");
        }
    }

    private ArrayList<ResolveInfo> getLaunchableApps() {
        Intent launcherIntent = new Intent(Intent.ACTION_MAIN);
        launcherIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        ArrayList<ResolveInfo> apps = new ArrayList<>(
                getPackageManager().queryIntentActivities(launcherIntent, 0));
        Collections.sort(apps, new Comparator<ResolveInfo>() {
            @Override
            public int compare(ResolveInfo a, ResolveInfo b) {
                String first = a.loadLabel(getPackageManager()).toString();
                String second = b.loadLabel(getPackageManager()).toString();
                return first.compareToIgnoreCase(second);
            }
        });
        return apps;
    }

    private void showInstalledApps() {
        ArrayList<ResolveInfo> apps = getLaunchableApps();
        if (apps.isEmpty()) {
            say("Açılabilir uygulama bulamadım.");
            return;
        }
        String[] labels = new String[apps.size()];
        for (int i = 0; i < apps.size(); i++) {
            labels[i] = apps.get(i).loadLabel(getPackageManager()).toString();
        }
        new AlertDialog.Builder(this)
                .setTitle("Açılabilir uygulamalar")
                .setItems(labels, (dialog, which) ->
                        launchPackage(apps.get(which).activityInfo.packageName))
                .setNegativeButton("Kapat", null)
                .show();
    }

    private boolean openAppByName(String requestedName) {
        String wanted = requestedName.toLowerCase(new Locale("tr", "TR"))
                .replace("uygulamasını", "").replace("uygulamasini", "")
                .replace("uygulaması", "").replace("uygulamasi", "").trim();
        for (ResolveInfo app : getLaunchableApps()) {
            String label = app.loadLabel(getPackageManager()).toString()
                    .toLowerCase(new Locale("tr", "TR"));
            if (label.equals(wanted) || label.contains(wanted) || wanted.contains(label)) {
                return launchPackage(app.activityInfo.packageName);
            }
        }
        return false;
    }

    private boolean launchPackage(String packageName) {
        Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
        if (launch == null) return false;
        status.setText("Uygulama açılıyor...");
        startActivity(launch);
        return true;
    }

    private void openRoblox() {
        Intent launch = getPackageManager()
                .getLaunchIntentForPackage("com.roblox.client");
        if (launch == null) {
            say("Roblox bu telefonda bulunamadı.");
            return;
        }
        status.setText("Roblox açılıyor...");
        startActivity(launch);
    }

    private void say(String message) {
        status.setText(message);
        if (tts != null) {
            tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "T_MESSAGE");
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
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
