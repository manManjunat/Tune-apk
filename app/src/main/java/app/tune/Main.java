package app.tune;

import android.app.Activity;
import android.app.AlertDialog;
import android.provider.DocumentsContract;
import android.content.res.ColorStateList;
import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import com.yausername.ffmpeg.FFmpeg;
import com.yausername.youtubedl_android.*;
import java.io.*;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicBoolean;

public final class Main extends Activity {
    private final static AtomicBoolean busy = new AtomicBoolean();
    private Preview preview;
    @Override protected void onResume() { super.onResume(); preview.resumePreview(); }
    @Override protected void onPause() { preview.pausePreview(); super.onPause(); }
    @Override protected void onDestroy() { preview.dispose(); super.onDestroy(); }

    private ProgressBar bar;
    private ImageButton settings;
    private static final String DIRECTORY = "directory";
    private static final int PICK = 7;

    private String folder() {
        return getPreferences(MODE_PRIVATE).getString(DIRECTORY,null);
    }

    private void chooseFolder() {
        String current = folder();
        String label = current == null ? "Music/Tune" :
            DocumentsContract.getTreeDocumentId(Uri.parse(current));
        new AlertDialog.Builder(this).setTitle("Save MP3 files to")
            .setMessage(label)
            .setPositiveButton("Choose folder",(dialog,which) -> {
                Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                if (current != null)
                    picker.putExtra(DocumentsContract.EXTRA_INITIAL_URI,Uri.parse(current));
                startActivityForResult(picker,PICK);
            })
            .setNeutralButton("Use Music/Tune",(dialog,which) -> remember(null))
            .setNegativeButton("Cancel",null).show();
    }

    private void remember(String uri) {
        String old = folder();
        getPreferences(MODE_PRIVATE).edit().putString(DIRECTORY,uri).apply();
        if (old != null && !old.equals(uri)) {
            try {
                getContentResolver().releasePersistableUriPermission(
                    Uri.parse(old),Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (SecurityException ignored) { /* Already revoked */ }
        }
        Toast.makeText(this,"Save folder updated",Toast.LENGTH_SHORT).show();
    }

    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if (request != PICK || result != RESULT_OK || data == null || data.getData() == null) return;
        try {
            Uri tree = data.getData();
            getContentResolver().takePersistableUriPermission(tree,Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            remember(tree.toString());
        } catch (SecurityException e) {
            Toast.makeText(this,"Choose a writable folder",Toast.LENGTH_LONG).show();
        }
    }

    private void stage(String text) {
        runOnUiThread(() -> {
            bar.setIndeterminate(true);
            download.setText(text);
        });
    }

    private EditText link;
    private Button download;
    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
    private GradientDrawable box(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(16));
        return shape;
    }
    public void onCreate(Bundle saved) {
        super.onCreate(saved);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setBackgroundColor(0x52041016);
        panel.setPadding(dp(24),dp(32),dp(24),dp(32));
        link = new EditText(this);
        link.setSingleLine(true);
        link.setInputType(17);
        link.setHint("Paste YouTube link");
        link.setHintTextColor(0xffb5c9cb);
        link.setTextColor(0xffffffff);
        link.setTextSize(17);
        GradientDrawable field = box(0xff162b32);
        field.setStroke(dp(1),0xff416069);
        link.setBackground(field);
        link.setPadding(dp(18),0,dp(18),0);
        panel.addView(link,-1,dp(62));
        download = new Button(this);
        download.setBackground(box(0xff63f1c0));
        download.setTextColor(0xff092b25);
        download.setTextSize(17);
        download.setAllCaps(false);
        download.setText("Download MP3");
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1,dp(58));
        size.topMargin = dp(14);
        panel.addView(download,size);
        download.setOnClickListener(v -> start());
        link.setOnEditorActionListener((v,action,key) -> { start(); return true; });
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
        bar = new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        ColorStateList mint = ColorStateList.valueOf(0xff63f1c0);
        bar.setProgressTintList(mint);
        bar.setIndeterminateTintList(mint);
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(0xff29444a));
        bar.setVisibility(View.INVISIBLE);
        bar.setMax(100);
        LinearLayout.LayoutParams track = new LinearLayout.LayoutParams(-1,dp(16));
        track.topMargin = dp(12);
        panel.addView(bar,track);
        FrameLayout root = new FrameLayout(this);
        TextView status = new TextView(this);
        status.setTextColor(0xffffffff);
        status.setShadowLayer(5,0,1,0xff000000);
        status.setGravity(Gravity.CENTER);
        panel.addView(status,-1,dp(32));
        preview = new Preview(this,status);
        root.addView(preview,-1,-1);
        root.addView(panel);
        link.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            public void onTextChanged(CharSequence s,int start,int before,int count) {}
            public void afterTextChanged(android.text.Editable s) {
                preview.update(Links.normalize(s.toString()));
            }
        });
        settings = new ImageButton(this);
        settings.setImageResource(R.drawable.settings);
        settings.setContentDescription("Choose MP3 save folder");
        settings.setBackground(box(0xb00c191e));
        settings.setOnClickListener(v -> chooseFolder());
        FrameLayout.LayoutParams pos = new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP|Gravity.END);
        pos.setMarginEnd(dp(12));
        pos.topMargin = dp(10);
        root.addView(settings,pos);
        root.setBackgroundColor(0xff0c191e);
        root.setOnApplyWindowInsetsListener((v,insets) -> {
            v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(root);
    }

    private void start() {
        String url = Links.normalize(link.getText().toString());
        if (url == null) {
            link.setError("Paste a YouTube video link");
            return;
        }
        if (!busy.compareAndSet(false,true)) {
            Toast.makeText(this,"Download already running",Toast.LENGTH_SHORT).show();
            return;
        }
        settings.setEnabled(false);
        bar.setVisibility(View.VISIBLE);
        bar.setIndeterminate(true);
        link.setEnabled(false);
        download.setEnabled(false);
        download.setText("Preparing…");
        download.setKeepScreenOn(true);
        new Thread(() -> {
            String result;
            try {
                convert(url);
                result = folder() == null ? "Saved in Music/Tune" : "Saved in chosen folder";
            } catch (IOException | SecurityException failure) {
                result = "Could not save MP3. Check storage or choose a folder in settings.";
            } catch (Exception failure) {
                result = "Download failed. Check your connection and try a public video.";
            } finally {
                busy.set(false);
            }
            String message = result;
            runOnUiThread(() -> {
                Toast.makeText(getApplicationContext(),message,Toast.LENGTH_LONG).show();
                bar.setVisibility(View.INVISIBLE);
                settings.setEnabled(true);
                download.setKeepScreenOn(false);
                download.setEnabled(true);
                download.setText("Download MP3");
                link.setEnabled(true);
            });
        }).start();
    }

    private void convert(String url) throws Exception {
        YoutubeDL engine = YoutubeDL.getInstance();
        engine.init(getApplicationContext());
        FFmpeg.getInstance().init(getApplicationContext());
        File temp = Files.createTempDirectory(getCacheDir().toPath(),"audio").toFile();
        try {
            YoutubeDLRequest job = new YoutubeDLRequest(url);
            job.addOption("--no-playlist");
            job.addOption("--match-filter","!is_live");
            job.addOption("-f","bestaudio/best");
            job.addOption("-x");
            job.addOption("--audio-format","mp3");
            job.addOption("--audio-quality","320K");
            job.addOption("--embed-thumbnail");
            job.addOption("--convert-thumbnails","jpg");
            job.addOption("-o",new File(temp,"%(title).60B [%(id)s].%(ext)s").getPath());
            stage("Downloading…");
            engine.execute(job,"track",(progress,eta,line) -> {
                if (progress >= 100) stage("Converting…");
                else if (progress >= 0) runOnUiThread(() -> {
                    bar.setIndeterminate(false);
                    bar.setProgress(progress.intValue());
                    download.setText("Downloading " + progress.intValue() + "%");
                });
                return kotlin.Unit.INSTANCE;
            });
            File[] files = temp.listFiles(f -> f.getName().endsWith(".mp3") && f.length()>0);
            if (files == null || files.length != 1) throw new Exception("Missing audio");
            stage("Saving…");
            publish(files[0]);
        } finally {
            org.apache.commons.io.FileUtils.deleteQuietly(temp);
        }
    }

    private void publish(File file) throws IOException {
        ContentResolver resolver = getContentResolver();
        String directory = folder();
        if (directory != null) {
            Uri tree = Uri.parse(directory);
            Uri parent = DocumentsContract.buildDocumentUriUsingTree(tree,
                DocumentsContract.getTreeDocumentId(tree));
            Uri target = DocumentsContract.createDocument(resolver,parent,"audio/mpeg",file.getName());
            if (target == null) throw new IOException();
            try (OutputStream stream = resolver.openOutputStream(target)) {
                if (stream == null) throw new IOException();
                Files.copy(file.toPath(),stream);
            } catch (IOException | RuntimeException failure) {
                try { DocumentsContract.deleteDocument(resolver,target); }
                catch (Exception cleanup) { failure.addSuppressed(cleanup); }
                throw failure;
            }
            return;
        }
        ContentValues row = new ContentValues();
        row.put(MediaStore.Audio.Media.DISPLAY_NAME,file.getName());
        row.put(MediaStore.Audio.Media.MIME_TYPE,"audio/mpeg");
        row.put(MediaStore.Audio.Media.RELATIVE_PATH,"Music/Tune/");
        row.put(MediaStore.Audio.Media.IS_PENDING,1);
        Uri uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,row);
        if (uri == null) throw new IOException();
        boolean saved = false;
        try {
            try (OutputStream out = resolver.openOutputStream(uri)) {
                if (out == null) throw new IOException();
                Files.copy(file.toPath(),out);
            }
            row.clear();
            row.put(MediaStore.Audio.Media.IS_PENDING,0);
            saved = resolver.update(uri,row,null,null) == 1;
            if (!saved) throw new IOException();
        } finally {
            if (!saved) resolver.delete(uri,null,null);
        }
    }
}
