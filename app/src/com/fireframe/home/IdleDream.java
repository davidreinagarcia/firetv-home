package com.fireframe.home;

import android.service.dreams.DreamService;

// The system screensaver. Android starts this on its own when the TV has sat idle, in place of Amazon's
// photo slideshow, and any key ends it. It plays the same show as the idle screen, entered at a random point.
public class IdleDream extends DreamService {
    @Override public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false);
        setFullscreen(true);
        setScreenBright(true);
        setContentView(new IdleActivity.Show(this, (float) (Math.random() * IdleActivity.LOOP)));
    }
}
