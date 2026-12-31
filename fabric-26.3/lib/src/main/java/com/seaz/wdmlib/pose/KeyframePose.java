package com.seaz.wdmlib.pose;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** An animation of the player model from an emote file (the JSON of Emotecraft and Player Animator). */
public final class KeyframePose {

    /** The parts of the model with their usual place, by the names of the file. */
    public enum Part {
        HEAD("head", 0.0F, 0.0F, 0.0F),
        TORSO("torso", 0.0F, 0.0F, 0.0F),
        RIGHT_ARM("rightArm", -5.0F, 2.0F, 0.0F),
        LEFT_ARM("leftArm", 5.0F, 2.0F, 0.0F),
        RIGHT_LEG("rightLeg", -1.9F, 12.0F, 0.1F),
        LEFT_LEG("leftLeg", 1.9F, 12.0F, 0.1F);

        private final String key;
        private final float x;
        private final float y;
        private final float z;

        Part(String key, float x, float y, float z) {
            this.key = key;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    public enum Axis {
        X("x", false),
        Y("y", false),
        Z("z", false),
        PITCH("pitch", true),
        YAW("yaw", true),
        ROLL("roll", true),
        BEND("bend", true);

        private final String key;
        private final boolean angle;

        Axis(String key, boolean angle) {
            this.key = key;
            this.angle = angle;
        }

        boolean isAngle() {
            return angle;
        }
    }

    private record Key(int tick, float value, Easing easing) {
    }

    private static final Easing LINEAR = Easing.named("linear");

    private final Map<Part, Map<Axis, List<Key>>> keys = new EnumMap<>(Part.class);
    private final int beginTick;
    private final int endTick;
    private final int stopTick;
    private final int returnTick;
    private final boolean loop;

    private KeyframePose(JsonObject emote) {
        beginTick = number(emote, "beginTick", 0);
        endTick = number(emote, "endTick", 0);
        stopTick = Math.max(number(emote, "stopTick", 0), endTick + 1);
        returnTick = number(emote, "returnTick", 0);
        loop = emote.has("isLoop") && emote.get("isLoop").getAsBoolean();
        boolean degrees = !emote.has("degrees") || emote.get("degrees").getAsBoolean();

        for (JsonElement move : emote.getAsJsonArray("moves")) {
            readMove(move.getAsJsonObject(), degrees);
        }

        for (Map<Axis, List<Key>> axes : keys.values()) {
            axes.values().forEach(list -> list.sort((one, other) -> Integer.compare(one.tick(), other.tick())));
        }
    }

    /** @throws RuntimeException when the file is not an emote */
    public static KeyframePose read(Reader reader) {
        JsonElement file = JsonParser.parseReader(reader);
        JsonArray moves = file.getAsJsonObject().getAsJsonObject("emote").getAsJsonArray("moves");

        if (moves.isEmpty()) {
            throw new IllegalArgumentException("an emote without moves");
        }

        return new KeyframePose(file.getAsJsonObject().getAsJsonObject("emote"));
    }

    private static int number(JsonObject from, String key, int otherwise) {
        return from.has(key) ? from.get(key).getAsInt() : otherwise;
    }

    private void readMove(JsonObject move, boolean degrees) {
        int tick = move.get("tick").getAsInt();
        Easing easing = move.has("easing") ? Easing.named(move.get("easing").getAsString()) : LINEAR;
        float turns = move.has("turn") ? move.get("turn").getAsFloat() : 0.0F;

        for (Part part : Part.values()) {
            if (!move.has(part.key)) {
                continue;
            }

            JsonObject values = move.getAsJsonObject(part.key);

            for (Axis axis : Axis.values()) {
                if (!values.has(axis.key)) {
                    continue;
                }

                float value = values.get(axis.key).getAsFloat();

                if (axis.angle) {
                    value = (degrees ? (float) Math.toRadians(value) : value) + turns * (float) (2.0 * Math.PI);
                }

                keys.computeIfAbsent(part, one -> new EnumMap<>(Axis.class))
                        .computeIfAbsent(axis, one -> new ArrayList<>())
                        .add(new Key(tick, value, easing));
            }
        }
    }

    /** Where one player is in the animation. */
    public final class Playing {

        private int tick;
        private boolean looped;
        private boolean ended;

        public void tick() {
            if (ended) {
                return;
            }

            tick++;

            if (loop && tick > endTick) {
                tick = returnTick;
                looped = true;
            }

            ended = tick >= stopTick;
        }

        public boolean isEnded() {
            return ended;
        }

        /** The value of the animation, or {@code current} where it has none. */
        public float value(Part part, Axis axis, float partialTick, float current) {
            Map<Axis, List<Key>> axes = keys.get(part);
            List<Key> list = axes == null || ended ? null : axes.get(axis);

            if (list == null) {
                return current;
            }

            float usual = usual(part, axis);
            int index = lastBefore(list, tick);
            Key before = before(list, index, usual);

            if (looped && before.tick() < returnTick) {
                before = before(list, lastBefore(list, endTick), usual);
            }

            Key after = after(list, index, usual);

            if (loop && after.tick() > endTick) {
                after = after(list, lastBefore(list, returnTick - 1), usual);
            }

            return between(before, after, tick, partialTick);
        }
    }

    private static float usual(Part part, Axis axis) {
        return switch (axis) {
            case X -> part.x;
            case Y -> part.y;
            case Z -> part.z;
            default -> 0.0F;
        };
    }

    private static int lastBefore(List<Key> list, int tick) {
        int found = -1;

        for (int index = 0; index < list.size() && list.get(index).tick() <= tick; index++) {
            found = index;
        }

        return found;
    }

    private Key before(List<Key> list, int index, float usual) {
        return index < 0 ? new Key(beginTick, usual, LINEAR) : list.get(index);
    }

    private Key after(List<Key> list, int index, float usual) {
        if (index + 1 < list.size()) {
            return list.get(index + 1);
        }

        if (loop) {
            return new Key(endTick + 1, usual, LINEAR);
        }

        Key last = list.get(list.size() - 1);
        return new Key(Math.max(endTick, last.tick()), last.value(), last.easing());
    }

    private float between(Key before, Key after, int tick, float partialTick) {
        int from = before.tick();
        int to = after.tick();

        if (from >= to) {
            int length = endTick - returnTick + 1;

            if (tick < from) {
                from -= length;
            } else {
                to += length;
            }
        }

        if (from == to) {
            return before.value();
        }

        float progress = Math.clamp((tick + partialTick - from) / (to - from), 0.0F, 1.0F);
        return before.value() + (after.value() - before.value()) * before.easing().at(progress);
    }
}
