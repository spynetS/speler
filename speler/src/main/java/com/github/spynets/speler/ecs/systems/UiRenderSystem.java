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
				// Collect only actual UI entities and compute their order once so
				// worlds with thousands of non-UI entities are not sorted every frame.
				List<UiDrawable> drawables = new ArrayList<>();
				for (UUID id : ecs.getEntities()) {
						Transform t = ecs.getComponent(id, Transform.class);
						if (t == null) continue;

						TextElement te = ecs.getComponent(id, TextElement.class);
						SpriteUiComponent suc = ecs.getComponent(id, SpriteUiComponent.class);
						if (te == null && suc == null) continue;

						int order = 0;
						if (te != null) order = Math.max(order, te.order);
						if (suc != null) order = Math.max(order, suc.order);
						drawables.add(new UiDrawable(order, t, te, suc));
				}

				// List.sort is stable, so equal orders keep entity insertion order.
				drawables.sort(Comparator.comparingInt(d -> d.order));

				for (UiDrawable d : drawables) {
            SpriteUiComponent suc = d.sprite;
            if (suc != null && suc.image != null && !suc.image.isEmpty()) {
                Vector2 pos = suc.offset == null ? d.transform.position : d.transform.position.add(suc.offset);
                renderer.drawUISprite(suc.image, pos, d.transform.worldScale, d.transform.rotation, suc.inverted);
            }

            if (d.text != null && d.text.text != null)
                renderer.drawUIText(d.text.text, d.transform.position, d.text.fontSize, d.text.color);
				}

				renderer.endUI();
				renderer.end();
		}

		private static final class UiDrawable {
				final int order;
				final Transform transform;
				final TextElement text;
				final SpriteUiComponent sprite;

				UiDrawable(int order, Transform transform, TextElement text, SpriteUiComponent sprite) {
						this.order = order;
						this.transform = transform;
						this.text = text;
						this.sprite = sprite;
				}
		}
		
}
