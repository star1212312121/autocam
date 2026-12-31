package com.seaz.wdmlib.client.model;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.joml.Vector2f;
import org.joml.Vector3f;

/** The parts of the OBJ and MTL text formats that model exporters write: v, vt, vn, f, usemtl, mtllib. */
final class ObjFile {

    /** One corner of a face. */
    record Corner(Vector3f position, Vector2f texture, Vector3f normal) {
    }

    record Face(String material, List<Corner> corners) {
    }

    /** What a material says about its faces: texture slot, vertex color (ARGB) and how much it glows (0 to 15). */
    record Look(String texture, int color, int glow) {

        static final Look PLAIN = new Look("#particle", -1, 0);
    }

    final List<Face> faces = new ArrayList<>();
    String materialFile;

    static ObjFile read(BufferedReader reader) throws IOException {
        ObjFile file = new ObjFile();
        List<Vector3f> positions = new ArrayList<>();
        List<Vector2f> textures = new ArrayList<>();
        List<Vector3f> normals = new ArrayList<>();
        String material = "";
        String line;

        while ((line = reader.readLine()) != null) {
            String[] words = line.trim().split("\\s+");

            switch (words[0]) {
                case "v" -> positions.add(vector(words));
                case "vt" -> textures.add(new Vector2f(Float.parseFloat(words[1]), Float.parseFloat(words[2])));
                case "vn" -> normals.add(vector(words));
                case "usemtl" -> material = words[1];
                case "mtllib" -> file.materialFile = words[1];
                case "f" -> file.faces.add(new Face(material, corners(words, positions, textures, normals)));
                default -> {
                }
            }
        }

        return file;
    }

    static Map<String, Look> readMaterials(BufferedReader reader) throws IOException {
        Map<String, Look> looks = new HashMap<>();
        String name = null;
        String line;

        while ((line = reader.readLine()) != null) {
            String[] words = line.trim().split("\\s+");
            Look look = looks.getOrDefault(name, Look.PLAIN);

            switch (words[0]) {
                case "newmtl" -> {
                    name = words[1];
                    looks.put(name, Look.PLAIN);
                }
                case "map_Kd" -> looks.put(name, new Look(words[words.length - 1], look.color(), look.glow()));
                case "Kd" -> {
                    Vector3f color = vector(words);
                    int rgb = channel(color.x) << 16 | channel(color.y) << 8 | channel(color.z);
                    looks.put(name, new Look(look.texture(), look.color() & 0xFF000000 | rgb, look.glow()));
                }
                case "d" -> looks.put(name, new Look(look.texture(),
                        channel(Float.parseFloat(words[1])) << 24 | look.color() & 0xFFFFFF, look.glow()));
                case "Ka" -> {
                    Vector3f ambient = vector(words);
                    int glow = (int) ((ambient.x + ambient.y + ambient.z) * 15.0F / 3.0F);
                    looks.put(name, new Look(look.texture(), look.color(), Math.clamp(glow, 0, 15)));
                }
                default -> {
                }
            }
        }

        return looks;
    }

    private static List<Corner> corners(String[] words, List<Vector3f> positions, List<Vector2f> textures,
                                        List<Vector3f> normals) {
        List<Corner> corners = new ArrayList<>();

        for (int i = 1; i < words.length; i++) {
            String[] numbers = words[i].split("/");
            corners.add(new Corner(at(positions, numbers, 0), at(textures, numbers, 1), at(normals, numbers, 2)));
        }

        return corners;
    }

    /** Numbers start at 1, negative ones count back from the last. */
    private static <T> T at(List<T> list, String[] numbers, int place) {
        if (place >= numbers.length || numbers[place].isEmpty()) {
            return null;
        }

        int number = Integer.parseInt(numbers[place]);
        return list.get(number < 0 ? list.size() + number : number - 1);
    }

    private static Vector3f vector(String[] words) {
        return new Vector3f(Float.parseFloat(words[1]), Float.parseFloat(words[2]), Float.parseFloat(words[3]));
    }

    private static int channel(float value) {
        return Math.clamp((int) (value * 255.0F), 0, 255);
    }
}
