package com.github.spynets.speler.ecs.components.ui;

import java.awt.Color;

import com.github.spynets.speler.ecs.ECS.Component;

public class TextElement implements Component {

		public String text;
		public int fontSize = 10;
    public Color color = new Color(225,225,225);
    /** Lower values draw first. */
    public int order = 0;

		public TextElement(String text, int fontSize) {
				this.text = text;
				this.fontSize = fontSize;
		}
		
}
