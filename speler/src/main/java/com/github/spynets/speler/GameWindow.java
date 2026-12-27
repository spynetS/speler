package com.github.spynets.speler;

import java.awt.image.BufferedImage;

import com.github.spynets.speler.debug.*;

public interface GameWindow {
		void setSelectedScene(Scene scene);
		void renderWindow();
		void setBlankCursor();
		void renderDebug(DebugInfo info);

		/** Size of the drawing surface, in pixels. */
		int getViewportWidth();
		int getViewportHeight();

		/**
		 * Hands a finished frame to the window for presentation. The window must
		 * not keep or draw from {@code frame} after this call returns, because the
		 * game thread reuses it; it should copy/snapshot it if presentation is
		 * asynchronous.
		 */
		void presentFrame(BufferedImage frame);
}
