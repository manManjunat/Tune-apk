package app.tune;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.net.Uri;
import android.view.Surface;
import android.view.TextureView;
import android.widget.TextView;
import com.yausername.youtubedl_android.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Silent, transient preview. Only a stream address is requested from the extractor. */
final class Preview extends TextureView implements TextureView.SurfaceTextureListener {
    private final TextView status;
    private final ExecutorService resolver = Executors.newSingleThreadExecutor();
    private MediaPlayer player;
    private volatile int generation;
    private boolean active;
    private String url;
    private final Runnable load = this::resolve;

    Preview(Context context, TextView status) {
        super(context);
        this.status = status;
        setSurfaceTextureListener(this);
        setAlpha(0f);
    }

    void update(String next) {
        url = next;
        reset();
        if (active && isAvailable() && url != null) {
            status.setText("Loading preview…");
            postDelayed(load,350);
        }
    }

    void resumePreview() { active = true; update(url); }
    void pausePreview() { active = false; reset(); }
    void dispose() { pausePreview(); resolver.shutdownNow(); }

    private void reset() {
        generation++;
        removeCallbacks(load);
        setAlpha(0f);
        status.setText("");
        if (player != null) {
            MediaPlayer old = player;
            player = null;
            old.release();
        }
    }

    private void failed(int ticket) {
        if (ticket != generation) return;
        reset();
        status.setText("Preview unavailable");
    }

    private void resolve() {
        final String target = url;
        final int ticket = generation;
        resolver.execute(() -> {
            if (generation != ticket) return;
            try {
                YoutubeDL engine = YoutubeDL.getInstance();
                engine.init(getContext().getApplicationContext());
                YoutubeDLRequest job = new YoutubeDLRequest(target);
                job.addOption("--no-playlist");
                job.addOption("--no-cache-dir");
                job.addOption("--skip-download");
                job.addOption("--get-url");
                job.addOption("--socket-timeout","10");
                job.addOption("--retries","1");
                job.addOption("-f","bv[protocol=https][vcodec^=avc1][height<=1080]/b[protocol=https][ext=mp4]/bv[protocol=https][height<=720]");
                String stream = engine.execute(job).getOut().trim();
                Uri address = Uri.parse(stream);
                String host = address.getHost();
                if (!"https".equals(address.getScheme()) || host == null ||
                    !host.endsWith(".googlevideo.com")) throw new IllegalArgumentException();
                post(() -> play(stream,ticket));
            } catch (Exception error) {
                post(() -> failed(ticket));
            }
        });
    }

    private void play(String stream,int ticket) {
        if (ticket != generation || !isAvailable()) return;
        try {
            MediaPlayer mp = new MediaPlayer();
            player = mp;
            Surface surface = new Surface(getSurfaceTexture());
            try { mp.setSurface(surface); } finally { surface.release(); }
            mp.setVolume(0f,0f);
            mp.setLooping(true);
            mp.setOnErrorListener((p,what,extra) -> { failed(ticket); return true; });
            mp.setOnVideoSizeChangedListener((p,w,h) -> { if (p == player) crop(w,h); });
            mp.setOnPreparedListener(p -> {
                if (p == player) {
                    crop(p.getVideoWidth(),p.getVideoHeight());
                    p.start();
                }
            });
            mp.setOnInfoListener((p,what,extra) -> {
                if (p == player && what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                    status.setText("");
                    setAlpha(1f);
                }
                return false;
            });
            mp.setDataSource(stream);
            mp.prepareAsync();
        } catch (Exception error) { failed(ticket); }
    }

    private void crop(int w,int h) {
        if (w<=0 || h<=0 || getWidth()==0 || getHeight()==0) return;
        float ratio = (float)w/h * getHeight()/getWidth();
        Matrix m = new Matrix();
        m.setScale(Math.max(1f,ratio),Math.max(1f,1f/ratio),getWidth()/2f,getHeight()/2f);
        setTransform(m);
    }
    public void onSurfaceTextureAvailable(SurfaceTexture t,int w,int h) { update(url); }
    public boolean onSurfaceTextureDestroyed(SurfaceTexture t) { reset(); return true; }
    public void onSurfaceTextureSizeChanged(SurfaceTexture t,int w,int h) {
        if (player != null) crop(player.getVideoWidth(),player.getVideoHeight());
    }
    public void onSurfaceTextureUpdated(SurfaceTexture t) {}
}
