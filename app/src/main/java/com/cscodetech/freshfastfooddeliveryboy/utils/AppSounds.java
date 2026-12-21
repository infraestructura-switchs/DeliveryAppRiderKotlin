package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

/**
 * Audible feedback for order / availability events.
 * Uses media stream (not notification stream) so it still plays when
 * notification volume is muted.
 */
public final class AppSounds {

    private static final String TAG = "AppSounds";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final int SAMPLE_RATE = 22050;

    private AppSounds() {
    }

    /** Order accepted. */
    public static void playAccept(Context context) {
        playTonePair(context, 880f, 160, 1175f, 140);
    }

    /** Order rejected, cancelled, or delivery closed/completed. */
    public static void playClose(Context context) {
        playTonePair(context, 660f, 150, 440f, 220);
    }

    /** Rider switched to available. */
    public static void playAvailable(Context context) {
        playTone(context, 988f, 220);
    }

    /** Rider switched to unavailable. */
    public static void playUnavailable(Context context) {
        playTone(context, 392f, 260);
    }

    private static void playTone(Context context, float freqHz, int durationMs) {
        if (context == null) {
            return;
        }
        final Context appCtx = context.getApplicationContext();
        MAIN.post(() -> {
            bumpMediaVolumeHint(appCtx);
            if (!playSine(appCtx, freqHz, durationMs)) {
                playSystemNotification(appCtx);
            }
        });
    }

    private static void playTonePair(Context context, float f1, int d1, float f2, int d2) {
        if (context == null) {
            return;
        }
        final Context appCtx = context.getApplicationContext();
        MAIN.post(() -> {
            bumpMediaVolumeHint(appCtx);
            boolean first = playSine(appCtx, f1, d1);
            MAIN.postDelayed(() -> {
                if (!playSine(appCtx, f2, d2) && !first) {
                    playSystemNotification(appCtx);
                }
            }, d1 + 40L);
        });
    }

    /** Raise media volume slightly if it was completely muted (optional soft nudge). */
    private static void bumpMediaVolumeHint(Context context) {
        try {
            AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) {
                return;
            }
            int current = am.getStreamVolume(AudioManager.STREAM_MUSIC);
            if (current == 0) {
                int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                int target = Math.max(1, max / 4);
                am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0);
            }
        } catch (Exception e) {
            Log.w(TAG, "volume adjust failed", e);
        }
    }

    private static boolean playSine(Context context, float freqHz, int durationMs) {
        AudioTrack track = null;
        try {
            int samples = Math.max(1, (SAMPLE_RATE * durationMs) / 1000);
            short[] buffer = new short[samples];
            double angle = 0.0;
            double step = 2.0 * Math.PI * freqHz / SAMPLE_RATE;
            // Fade in/out to avoid clicks.
            int fade = Math.min(samples / 10, SAMPLE_RATE / 50);
            for (int i = 0; i < samples; i++) {
                float envelope = 1f;
                if (i < fade) {
                    envelope = i / (float) fade;
                } else if (i > samples - fade) {
                    envelope = (samples - i) / (float) fade;
                }
                buffer[i] = (short) (Math.sin(angle) * Short.MAX_VALUE * 0.55 * envelope);
                angle += step;
            }

            int minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
            );
            int bufSize = Math.max(minBuf, buffer.length * 2);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                track = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build())
                        .setAudioFormat(new AudioFormat.Builder()
                                .setSampleRate(SAMPLE_RATE)
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build())
                        .setBufferSizeInBytes(bufSize)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build();
            } else {
                track = new AudioTrack(
                        AudioManager.STREAM_MUSIC,
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        bufSize,
                        AudioTrack.MODE_STATIC
                );
            }

            track.write(buffer, 0, buffer.length);
            track.play();

            final AudioTrack toRelease = track;
            MAIN.postDelayed(() -> {
                try {
                    toRelease.stop();
                } catch (Exception ignored) {
                }
                try {
                    toRelease.release();
                } catch (Exception ignored) {
                }
            }, durationMs + 80L);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "playSine failed", e);
            if (track != null) {
                try {
                    track.release();
                } catch (Exception ignored) {
                }
            }
            return false;
        }
    }

    private static void playSystemNotification(Context context) {
        try {
            Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            Ringtone ringtone = RingtoneManager.getRingtone(context, uri);
            if (ringtone == null) {
                return;
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ringtone.setLooping(false);
            }
            ringtone.play();
        } catch (Exception e) {
            Log.e(TAG, "system ringtone failed", e);
        }
    }
}
