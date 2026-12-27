package com.github.spynets.speler.swing;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

import com.github.spynets.speler.*;
import com.github.spynets.speler.ecs.Camera;
import com.github.spynets.speler.render.Renderer;
import com.github.spynets.speler.resources.ResourceManager;

public class SwingRenderer implements Renderer {

    private Graphics2D g;
    private int screenW, screenH;

    public SwingRenderer() {
    }

    public SwingRenderer(Graphics2D g) {
        this.g = g;
    }

    @Override
    public void begin(int w, int h) {
        this.screenW = w;
        this.screenH = h;
    }

    @Override
    public void setWindowSize(Vector2 size) {}

    @Override
    public Vector2 getWindowSize(){
        return new Vector2(screenW, screenH);
    }


    @Override
    public void drawSprite(
                           Camera camera,
            String imageId,
            Vector2 pos,
            float rot,
            Vector2 scale,
            boolean flipX
    ) {
        if (imageId == null) return;
        BufferedImage img = ResourceManager.getImage(imageId);
        if (img == null) return;

        // Round to whole pixels to prevent gaps between tiles
        int x = Math.round(camera.worldToScreenX(pos.getX(), screenW));
        int y = Math.round(camera.worldToScreenY(pos.getY(), screenH));
        int w = Math.round(camera.worldToScreenSize(scale.getX()));
        int h = Math.round(camera.worldToScreenSize(scale.getY()));

        boolean flip = flipX;
        if (w < 0) { w = -w; flip = !flip; }
        if (h < 0) { h = -h; }

        AffineTransform old = g.getTransform();

        g.translate(x, y);
        g.rotate(Math.toRadians(rot));
        if (flip) g.scale(-1, 1);
        g.drawImage(img, -w / 2, -h / 2, w, h, null);

        g.setTransform(old);
    }

    @Override
    public void drawRect(Camera camera, Vector2 position, Vector2 size, float rotationDeg, Color color) {
        int x = Math.round(camera.worldToScreenX(position.getX(), screenW));
        int y = Math.round(camera.worldToScreenY(position.getY(), screenH));
        int w = Math.round(camera.worldToScreenSize(size.getX()));
        int h = Math.round(camera.worldToScreenSize(size.getY()));

        Color oldColor = g.getColor();
        if (color != null) g.setColor(color);
        AffineTransform old = g.getTransform();

        g.translate(x, y);
        g.rotate(Math.toRadians(rotationDeg));
        g.drawRect(-w / 2, -h / 2, w, h);

        g.setTransform(old);
        g.setColor(oldColor);
    }


    @Override
    public void fillRect(Camera camera, Vector2 pos, Vector2 size, float rot, Color color) {
        // Round to whole pixels to prevent gaps
        int x = Math.round(camera.worldToScreenX(pos.getX(), screenW));
        int y = Math.round(camera.worldToScreenY(pos.getY(), screenH));
        int w = Math.round(camera.worldToScreenSize(size.getX()));
        int h = Math.round(camera.worldToScreenSize(size.getY()));

        Color oldColor = g.getColor();
        if (color != null) g.setColor(color);
        AffineTransform old = g.getTransform();

        g.translate(x, y);
        g.rotate(Math.toRadians(rot));
        g.fillRect(-w / 2, -h / 2, w, h);

        g.setTransform(old);
        g.setColor(oldColor);
    }

    public void setGraphics(Graphics2D g) {
        this.g = g;
    }

    @Override
    public void end() {
    }

	@Override
	public void beginUI() {
	}

	@Override
	public void drawUISprite(String imageId, Vector2 screenPosition, Vector2 size, float rot, boolean flipX) {
      if (imageId == null) return;
      BufferedImage img = ResourceManager.getImage(imageId);
      if (img == null) return;

      int x = Math.round(screenPosition.getX());
      int y = Math.round(screenPosition.getY());
      int w = Math.round(size.getX());
      int h = Math.round(size.getY());

      boolean flip = flipX;
      if (w < 0) { w = -w; flip = !flip; }
      if (h < 0) { h = -h; }
      if (w == 0 || h == 0) return;

      AffineTransform old = g.getTransform();
      g.translate(x, y);
      g.rotate(Math.toRadians(rot));
      if (flip) g.scale(-1, 1);
      g.drawImage(img, -w / 2, -h / 2, w, h, null);

      g.setTransform(old);
	}

	@Override
	public void drawUIText(String text, Vector2 screenPosition, float fontSize, Color color) {
			if (text == null) return;
			Font old = g.getFont();
      Color oldc = g.getColor();
      if (color != null) g.setColor(color);
			g.setFont(new Font("Arial", Font.PLAIN, Math.max(1, (int)fontSize)));
			g.drawString(text, screenPosition.getX(), screenPosition.getY());
			g.setFont(old);
      g.setColor(oldc);
	}

	@Override
	public void drawUIRect(Vector2 screenPosition, Vector2 size) {
		drawUIRect(screenPosition, size, 0f, null);
	}

	@Override
	public void drawUIRect(Vector2 screenPosition, Vector2 size, float rotationDeg, Color color) {
		int x = Math.round(screenPosition.getX());
		int y = Math.round(screenPosition.getY());
		int w = Math.abs(Math.round(size.getX()));
		int h = Math.abs(Math.round(size.getY()));
		if (w == 0 || h == 0) return;

		Color oldColor = g.getColor();
		if (color != null) g.setColor(color);
		AffineTransform old = g.getTransform();

		g.translate(x, y);
		g.rotate(Math.toRadians(rotationDeg));
		g.fillRect(-w / 2, -h / 2, w, h);

		g.setTransform(old);
		g.setColor(oldColor);
	}

	@Override
	public void endUI() {
	}


}
