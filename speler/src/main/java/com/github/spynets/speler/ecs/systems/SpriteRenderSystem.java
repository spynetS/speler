package com.github.spynets.speler.ecs.systems;

import java.awt.Color;
import java.util.*;

import com.github.spynets.speler.*;
import com.github.spynets.speler.ecs.*;
import com.github.spynets.speler.ecs.components.*;
import com.github.spynets.speler.render.Renderer;
import com.github.spynets.speler.input.Input;


public class SpriteRenderSystem implements RenderSystem {

    Camera active_camera = null;

    @Override
    public void render(ECS ecs, Renderer renderer, int w, int h) {

        renderer.begin(w, h);

        // Find and position the camera before drawing anything, then snap it to
        // the screen pixel grid once for the whole frame. Rounding every sprite
        // against a fractional camera made their relative positions shimmer as
        // the camera moved.
        Camera camera = findActiveCamera(ecs);
        active_camera = camera;
        if (active_camera == null) {
            renderer.end();
            return;
        }

        int mouseX = (int) Input.getMousePositionOnCanvas().getX();
        int mouseY = (int) Input.getMousePositionOnCanvas().getY();
        Input.setMousePosition(new Vector2(
                active_camera.screenToWorldX(mouseX, (int) renderer.getWindowSize().getX()),
                active_camera.screenToWorldY(mouseY, (int) renderer.getWindowSize().getY())));

        List<UUID> ordered = new ArrayList<>();

        for (UUID id : ecs.getEntities()) {
            Transform t = ecs.getComponent(id, Transform.class);
            if (t == null) continue;

            SpriteComponent sprite = ecs.getComponent(id, SpriteComponent.class);
            Renderable r = ecs.getComponent(id, Renderable.class);
            ColliderComponent cp = ecs.getComponent(id, ColliderComponent.class);

            if (sprite != null) {
                if (sprite.order) ordered.add(id);
                else draw(id, ecs, renderer);
            }

            if (r != null) {
                renderer.fillRect(
                        active_camera,
                        t.worldPosition,
                        t.worldScale,
                        t.worldRotation,
                        new Color(225,225,225)
                );
            }

            if (cp != null) {
                renderer.drawRect(
                        active_camera,
                        t.worldPosition,
                        t.worldScale.add(new Vector2(cp.width, cp.height)),
                        t.worldRotation,
                        new Color(0,225,0)
                );
            }
        }

        ordered.sort(Comparator.comparing(
																					id -> ecs.getComponent(id, Transform.class).position.getY()
        ));

        for (UUID id : ordered)
            draw(id, ecs, renderer);

        renderer.end();
    }

    private Camera findActiveCamera(ECS ecs) {
        Camera camera = null;
        for (UUID id : ecs.getEntities()) {
            Camera c = ecs.getComponent(id, Camera.class);
            if (c == null) continue;

            camera = c;
            Transform t = ecs.getComponent(id, Transform.class);
            if (t != null) {
                camera.x = t.worldPosition.getX();
                camera.y = t.worldPosition.getY();
            }
            camera.snapToPixelGrid();
        }
        return camera;
    }

    private void draw(
            UUID id,
            ECS ecs,
            Renderer renderer) {
        Transform t = ecs.getComponent(id, Transform.class);
        SpriteComponent s = ecs.getComponent(id, SpriteComponent.class);

        renderer.drawSprite(
                            active_camera,
                s.image,
                t.worldPosition.add(s.offset),
                t.worldRotation,
                t.worldScale,
                s.inverted
        );
    }
}
