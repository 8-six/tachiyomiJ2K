package eu.kanade.tachiyomi.feature.reader.manga.components

import android.view.KeyEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderKey

private val readerKeys =
    mapOf(
        KeyEvent.KEYCODE_VOLUME_UP to ReaderKey.VOLUME_UP,
        KeyEvent.KEYCODE_VOLUME_DOWN to ReaderKey.VOLUME_DOWN,
        KeyEvent.KEYCODE_DPAD_LEFT to ReaderKey.DPAD_LEFT,
        KeyEvent.KEYCODE_DPAD_RIGHT to ReaderKey.DPAD_RIGHT,
        KeyEvent.KEYCODE_DPAD_UP to ReaderKey.DPAD_UP,
        KeyEvent.KEYCODE_DPAD_DOWN to ReaderKey.DPAD_DOWN,
        KeyEvent.KEYCODE_PAGE_UP to ReaderKey.PAGE_UP,
        KeyEvent.KEYCODE_PAGE_DOWN to ReaderKey.PAGE_DOWN,
        KeyEvent.KEYCODE_BUTTON_L1 to ReaderKey.SHOULDER_LEFT,
        KeyEvent.KEYCODE_BUTTON_R1 to ReaderKey.SHOULDER_RIGHT,
        KeyEvent.KEYCODE_E to ReaderKey.NEXT_PAGE,
        KeyEvent.KEYCODE_Q to ReaderKey.PREVIOUS_PAGE,
        KeyEvent.KEYCODE_N to ReaderKey.NEXT_CHAPTER,
        KeyEvent.KEYCODE_P to ReaderKey.PREVIOUS_CHAPTER,
        KeyEvent.KEYCODE_L to ReaderKey.LEFT_CHAPTER,
        KeyEvent.KEYCODE_R to ReaderKey.RIGHT_CHAPTER,
        KeyEvent.KEYCODE_MENU to ReaderKey.MENU,
        KeyEvent.KEYCODE_BUTTON_START to ReaderKey.MENU,
    )

/** J2K's reader key bindings; any other key is left to the system. */
internal fun readerKeyOf(keyCode: Int): ReaderKey? = readerKeys[keyCode]

/** J2K's confirm keys, which the reader swallows while its menu is hidden. */
internal fun isConfirmKey(keyCode: Int): Boolean =
    keyCode == KeyEvent.KEYCODE_BUTTON_A ||
        keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
        keyCode == KeyEvent.KEYCODE_ENTER ||
        keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
        keyCode == KeyEvent.KEYCODE_SPACE
