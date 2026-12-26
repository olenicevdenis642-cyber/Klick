package org.bot.jhclicker;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.util.DisplayMetrics;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class ScreenScanner {
    public static MediaProjection mediaProjection;
    private static ImageReader imageReader;
    private static VirtualDisplay virtualDisplay;
    public static int width, height, density;

    public static void setup(Activity activity, int resultCode, Intent data) {
        MediaProjectionManager mpm = (MediaProjectionManager) activity.getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        mediaProjection = mpm.getMediaProjection(resultCode, data);

        DisplayMetrics metrics = new DisplayMetrics();
        activity.getWindowManager().getDefaultDisplay().getRealMetrics(metrics);
        width = metrics.widthPixels;
        height = metrics.heightPixels;
        density = metrics.densityDpi;

        imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2);
        virtualDisplay = mediaProjection.createVirtualDisplay(
            "JHScreen", width, height, density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader.getSurface(), null, null
        );
    }

    private static Bitmap captureBitmap() {
        if (imageReader == null) return null;
        Image image = imageReader.acquireLatestImage();
        if (image == null) return null;

        Image.Plane[] planes = image.getPlanes();
        ByteBuffer buffer = planes[0].getBuffer();
        int pixelStride = planes[0].getPixelStride();
        int rowStride = planes[0].getRowStride();
        int rowPadding = rowStride - pixelStride * width;

        Bitmap bitmap = Bitmap.createBitmap(width + rowPadding / pixelStride, height, Bitmap.Config.ARGB_8888);
        bitmap.copyPixelsFromBuffer(buffer);
        image.close();
        return bitmap;
    }

    public static float[] findLightGreenZone() {
        Bitmap bmp = captureBitmap();
        if (bmp == null) return null;
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        List<float[]> safePoints = new ArrayList<>();

        int minX = (int)(w * 0.14);
        int maxX = (int)(w * 0.85);
        int minY = (int)(h * 0.16);
        int maxY = (int)(h * 0.72);

        for (int x = minX; x < maxX; x += 22) {
            for (int y = minY; y < maxY; y += 22) {
                int p = bmp.getPixel(x, y);
                int r = Color.red(p);
                int g = Color.green(p);
                int b = Color.blue(p);

                boolean isLightGreen = (g >= 115 && g <= 215) && (g > r + 15) && (r > b + 25);
                boolean nearRed = isRedPixel(bmp, x - 18, y) || isRedPixel(bmp, x + 18, y) ||
                                  isRedPixel(bmp, x, y - 18) || isRedPixel(bmp, x, y + 18);

                if (isLightGreen && !nearRed) {
                    safePoints.add(new float[]{x, y});
                }
            }
        }
        bmp.recycle();
        if (safePoints.isEmpty()) return null;
        return safePoints.get(new Random().nextInt(safePoints.size()));
    }

    private static boolean isRedPixel(Bitmap bmp, int x, int y) {
        if (x < 0 || y < 0 || x >= bmp.getWidth() || y >= bmp.getHeight()) return true;
        int p = bmp.getPixel(x, y);
        return Color.red(p) > Color.green(p) + 45 && Color.red(p) > 130;
    }

    public static boolean hasGreenButtonAt(float pctX, float pctY) {
        Bitmap bmp = captureBitmap();
        if (bmp == null) return false;
        int cx = (int)(bmp.getWidth() * pctX);
        int cy = (int)(bmp.getHeight() * pctY);
        int greenCount = 0;

        for (int dx = -20; dx <= 20; dx += 10) {
            for (int dy = -10; dy <= 10; dy += 10) {
                int x = Math.min(Math.max(cx + dx, 0), bmp.getWidth() - 1);
                int y = Math.min(Math.max(cy + dy, 0), bmp.getHeight() - 1);
                int p = bmp.getPixel(x, y);
                if (Color.green(p) > Color.red(p) + 25 && Color.green(p) > 110) {
                    greenCount++;
                }
            }
        }
        bmp.recycle();
        return greenCount >= 6;
    }

    public static int getScreenWidth() {
        Bitmap bmp = captureBitmap();
        if (bmp == null) return width;
        int w = bmp.getWidth();
        bmp.recycle();
        return w;
    }

    public static int getScreenHeight() {
        Bitmap bmp = captureBitmap();
        if (bmp == null) return height;
        int h = bmp.getHeight();
        bmp.recycle();
        return h;
    }
}
