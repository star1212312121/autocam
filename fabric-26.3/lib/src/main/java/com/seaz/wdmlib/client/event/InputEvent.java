package com.seaz.wdmlib.client.event;

import com.seaz.wdmlib.event.Event;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/** Keys and buttons, after the game has used them if nothing else is said. The numbers are those of {@link com.seaz.wdmlib.gui.GLFW}. */
public abstract class InputEvent extends Event {

    public static final class Key extends InputEvent {

        private final KeyEvent event;
        private final int action;

        public Key(KeyEvent event, int action) {
            this.event = event;
            this.action = action;
        }

        /** For {@code KeyMapping.matches}. */
        public KeyEvent getKeyEvent() {
            return event;
        }

        public int getKey() {
            return event.key();
        }

        public int getScanCode() {
            return event.keycode();
        }

        public int getModifiers() {
            return event.modifiers();
        }

        public int getAction() {
            return action;
        }
    }

    public static class MouseButton extends InputEvent {

        private final MouseButtonEvent event;
        private final int action;

        public MouseButton(MouseButtonEvent event, int action) {
            this.event = event;
            this.action = action;
        }

        /** For {@code KeyMapping.matchesMouse}. */
        public MouseButtonEvent getMouseEvent() {
            return event;
        }

        public int getButton() {
            return event.button();
        }

        public int getAction() {
            return action;
        }

        /** Before the game uses the button. Canceled, the game never hears of it. */
        public static final class Pre extends MouseButton {

            public Pre(MouseButtonEvent event, int action) {
                super(event, action);
            }
        }
    }

    /** The attack or the use key goes down in the world. Canceled, the click does nothing. */
    public static final class InteractionKeyMappingTriggered extends InputEvent {

        private final boolean attack;
        private boolean swingHand = true;

        public InteractionKeyMappingTriggered(boolean attack) {
            this.attack = attack;
        }

        public boolean isAttack() {
            return attack;
        }

        public boolean isUseItem() {
            return !attack;
        }

        public boolean shouldSwingHand() {
            return swingHand;
        }

        /** Whether the arm swings although the click is canceled. */
        public void setSwingHand(boolean swingHand) {
            this.swingHand = swingHand;
        }
    }
}
