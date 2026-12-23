package eu.kanade.tachiyomi.testing;

import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.Handler;
import android.view.PixelCopy;
import android.view.Window;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.shadows.ShadowPixelCopy;

/**
 * Draws a window once more before its screenshot is taken. From SDK 37 Robolectric copies the last frame the window
 * presented, which can be older than what it holds: a screen that never draws again then comes out blank. Below SDK 37
 * it draws the view on copy, so there the request passes through unchanged.
 *
 * <p>Java, because Kotlin can't hide a static method of the parent.
 */
@Implements(value = PixelCopy.class, minSdk = 26)
public class CurrentFramePixelCopy extends ShadowPixelCopy {
  @Implementation
  protected static void request(
      Window source,
      Rect srcRect,
      Bitmap dest,
      PixelCopy.OnPixelCopyFinishedListener listener,
      Handler listenerThread) {
    if (RuntimeEnvironment.getApiLevel() >= 37) {
      source.getDecorView().invalidate();
      ShadowLooper.shadowMainLooper().idle();
    }
    ShadowPixelCopy.request(source, srcRect, dest, listener, listenerThread);
  }
}
