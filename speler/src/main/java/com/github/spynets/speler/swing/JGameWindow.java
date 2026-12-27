package com.github.spynets.speler.swing;

import com.github.spynets.speler.GameWindow;
import com.github.spynets.speler.Scene;
import com.github.spynets.speler.Vector2;
import com.github.spynets.speler.input.Input;
import com.github.spynets.speler.debug.DebugInfo;

import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Toolkit;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;

import java.awt.Cursor;
import java.awt.Font;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.plaf.FontUIResource;

public class JGameWindow extends JFrame implements GameWindow
{

		
		GamePanel gamePanel;

		public JGameWindow() {
				super("example");
				setSize(800, 600);
				setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
				gamePanel = new GamePanel(null);
				gamePanel.setBackground(new Color(40, 125, 255));
				gamePanel.initInput();
				gamePanel.setDoubleBuffered(true); // helps prevent flickering
				add(gamePanel,BorderLayout.CENTER);
				setVisible(true);
		}

		@Override
		public void setSelectedScene(Scene scene) {
				gamePanel.myScene = scene;
		}

		@Override
		public void renderWindow() {
				// Repaint is safe to call from any thread; the panel only draws
				// the snapshot handed to it by presentFrame().
				gamePanel.repaint();
		}

    public void renderDebug(DebugInfo info) {
        gamePanel.info = info;
    }

		@Override
		public int getViewportWidth() {
				return gamePanel.viewportWidth;
		}

		@Override
		public int getViewportHeight() {
				return gamePanel.viewportHeight;
		}

		@Override
		public void presentFrame(BufferedImage frame) {
				gamePanel.presentFrame(frame);
		}

    public void setBlankCursor() {

        // Transparent 16 x 16 pixel cursor image.
        BufferedImage cursorImg = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);

        // Create a new blank cursor.
        Cursor blankCursor = Toolkit.getDefaultToolkit().createCustomCursor(
                                                                            cursorImg, new Point(0, 0), "blank cursor");
        // Set the blank cursor to the JFrame.
        this.getContentPane().setCursor(blankCursor);
    }

		public static class GamePanel extends JPanel {

				volatile Scene myScene;
        public volatile DebugInfo info;

				// Guarded by frameLock. The game thread copies into displayBuffer;
				// the EDT only reads it while holding the same lock.
				private final Object frameLock = new Object();
				private BufferedImage displayBuffer;

				volatile int viewportWidth;
				volatile int viewportHeight;

				public GamePanel(Scene myScene){
						this.myScene = myScene;
						addComponentListener(new ComponentAdapter() {
								@Override
								public void componentResized(ComponentEvent e) {
										viewportWidth = getWidth();
										viewportHeight = getHeight();
								}
						});
				}

				void presentFrame(BufferedImage frame) {
						synchronized (frameLock) {
								if (displayBuffer == null
												|| displayBuffer.getWidth() != frame.getWidth()
												|| displayBuffer.getHeight() != frame.getHeight()) {
										displayBuffer = new BufferedImage(frame.getWidth(), frame.getHeight(),
																										 BufferedImage.TYPE_INT_ARGB);
								}
								Graphics2D g2 = displayBuffer.createGraphics();
								g2.setComposite(AlphaComposite.Clear);
								g2.fillRect(0, 0, displayBuffer.getWidth(), displayBuffer.getHeight());
								g2.setComposite(AlphaComposite.SrcOver);
								g2.drawImage(frame, 0, 0, null);
								g2.dispose();
						}
						repaint();
				}
				
				public void removeInput() {
						removeMouseListener(getMouseListeners()[0]);
				}


        private void renderDebug(Graphics2D g) {
            DebugInfo snapshot = info;
            if (snapshot == null) return;

            int x = 10;
            int y = 10;
            int width = 190;
            int height = 145;

            // Background
            g.setColor(new Color(0, 0, 0, 180));
            g.fillRoundRect(x, y, width, height, 10, 10);

            // Text
            g.setColor(Color.WHITE);
            g.setFont(new Font("Monospaced", Font.PLAIN, 12));

            int lineHeight = 18;
            int textY = y + 22;

            g.drawString("DEBUG", x + 10, textY);
            textY += lineHeight;

            g.drawString("FPS: " + snapshot.fps(), x + 10, textY);
            textY += lineHeight;

            g.drawString("Frame time: " + String.format("%.2f ms", snapshot.frameTime()), x + 10, textY);
            textY += lineHeight;

            g.drawString("Entities: " + snapshot.entityCount(), x + 10, textY);
            textY += lineHeight;

            g.drawString("Components: " + snapshot.componentCount(), x + 10, textY);
            textY += lineHeight;

            g.drawString("Systems: " + snapshot.systemCount(), x + 10, textY);
            textY += lineHeight;

            g.drawString("Memory: " + String.format("%.1f MB",
                                                    snapshot.memoryUsed() / (1024f * 1024f)), x + 10, textY);
        }

				@Override
				protected void paintComponent(Graphics g) {
						super.paintComponent(g);

						Graphics2D graphics2D = (Graphics2D) g;

						// Only blit the latest snapshot; never touch ECS or renderer state here.
						synchronized (frameLock) {
								if (displayBuffer != null) {
										graphics2D.drawImage(displayBuffer, 0, 0, null);
								}
						}
            renderDebug(graphics2D);

						Toolkit.getDefaultToolkit().sync();
				}

				
				public void initInput() {
						//setLayout(new GridLayout(0, 1));

						setFocusable(true);

						addKeyListener(new KeyAdapter() {
										@Override
										public void keyPressed(KeyEvent e) {
												super.keyPressed(e);
												Input.addKey(e);
										}

										@Override
										public void keyReleased(KeyEvent e) {
												super.keyReleased(e);
												Input.removeKey(e);
										}
								});

						MouseAdapter mouseAdapter = new MouseAdapter() {
										@Override
										public void mousePressed(MouseEvent e) {
												super.mousePressed(e);
												Input.addMouseButton(e);
												Input.setMouseEvent(e);
												Input.setMousePressed(e.getButton());
												//										requestFocus();
										}

										@Override
										public void mouseReleased(MouseEvent e) {
												super.mouseReleased(e);
												Input.removeMouseButton(e);
												Input.setMouseEvent(e);

										}

										@Override
										public void mouseDragged(MouseEvent e) {
												super.mouseDragged(e);
												Input.setMousePositionOnCanvas(
																											 new Vector2((float) e.getPoint().getX(), (float) e.getPoint().getY()));
												Input.setMouseEvent(e);

										}

										@Override
										public void mouseMoved(MouseEvent e) {
												super.mouseMoved(e);
												Input.setMousePositionOnCanvas(
																											 new Vector2((float) e.getPoint().getX(), (float) e.getPoint().getY()));
												Input.setMouseEvent(e);
												//requestFocus();
										}

										@Override
										public void mouseWheelMoved(MouseWheelEvent e) {
												Input.setScrollValue((float) e.getPreciseWheelRotation());
												Input.setMouseEvent(e);
										}
								};
						addMouseListener(mouseAdapter);
						addMouseMotionListener(mouseAdapter);
						addMouseWheelListener(mouseAdapter);
				}
		}		
}
