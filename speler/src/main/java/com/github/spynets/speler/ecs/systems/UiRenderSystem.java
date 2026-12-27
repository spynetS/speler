package com.github.spynets.speler.ecs.systems;

import java.util.*;

import com.github.spynets.speler.*;
import com.github.spynets.speler.ecs.*;
import com.github.spynets.speler.ecs.components.*;
import com.github.spynets.speler.ecs.components.ui.SpriteUiComponent;
import com.github.spynets.speler.ecs.components.ui.TextElement;
import com.github.spynets.speler.render.Renderer;

public class UiRenderSystem implements RenderSystem {

    @Override
    public void render(ECS ecs, Renderer renderer, int w, int h) {
				renderer.begin(w, h);
				renderer.beginUI();

				// UI entities live in screen space: position is the screen point,
				// worldScale is the authored pixel size on roots, and rotation is
				// local rotation. Parent/world transforms are deliberately ignored.
				List<UUID> ordered = new ArrayList<>(ecs.getEntities());
				ordered.sort(Comparator.comparingInt(id -> uiOrder(ecs, id)));

				for (UUID id : ordered) {
            Transform t = ecs.getComponent(id, Transform.class);
						if (t == null) continue;

						TextElement te = ecs.getComponent(id, TextElement.class);
            SpriteUiComponent suc = ecs.getComponent(id, SpriteUiComponent.class);

            if (suc != null && suc.image != null && !suc.image.isEmpty()) {
                Vector2 pos = suc.offset == null ? t.position : t.position.add(suc.offset);
                renderer.drawUISprite(suc.image, pos, t.worldScale, t.rotation, suc.inverted);
            }

            if (te != null && te.text != null)
                renderer.drawUIText(te.text, t.position, te.fontSize, te.color);
				}

				renderer.endUI();
				renderer.end();
		}

		private int uiOrder(ECS ecs, UUID id) {
				TextElement te = ecs.getComponent(id, TextElement.class);
				SpriteUiComponent suc = ecs.getComponent(id, SpriteUiComponent.class);
				int order = Integer.MIN_VALUE;
				if (te != null) order = Math.max(order, te.order);
				if (suc != null) order = Math.max(order, suc.order);
				return order == Integer.MIN_VALUE ? 0 : order;
		}
		
}
