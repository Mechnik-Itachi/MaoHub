package com.maohub.util;

import org.w3c.dom.Element;
import org.w3c.dom.Node;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import javax.xml.parsers.DocumentBuilderFactory;

/** Android <vector> → SVG. */
public class VectorToSvg {

    private final StringBuilder defs = new StringBuilder();
    private String tint;
    private int ids;

    public static boolean isVector(String xml) {
        return xml != null && xml.replaceAll("(?s)<\\?.*?\\?>|<!--.*?-->", "")
                .trim().startsWith("<vector");
    }

    public static String convert(String xml) throws Exception {
        Element root = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)))
                .getDocumentElement();
        return new VectorToSvg().svg(root);
    }

    private String svg(Element root) {
        float vw = num(root, "android:viewportWidth", 24);
        float vh = num(root, "android:viewportHeight", 24);
        String t = root.getAttribute("android:tint");
        if (t.startsWith("#")) tint = t;
        String body = children(root);
        return "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\""
                + num(root, "android:width", vw) + "\" height=\""
                + num(root, "android:height", vh) + "\" viewBox=\"0 0 " + vw + " " + vh
                + "\" preserveAspectRatio=\"none\" opacity=\"" + num(root, "android:alpha", 1) + "\"><defs>" + defs
                + "</defs>" + body + "</svg>";
    }

    private String children(Element parent) {
        StringBuilder out = new StringBuilder();
        int clips = 0;
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (!(n instanceof Element)) continue;
            Element e = (Element) n;
            switch (e.getTagName()) {
                case "group":
                    out.append(group(e));
                    break;
                case "path":
                    out.append(path(e));
                    break;
                case "clip-path":
                    String id = "c" + ids++;
                    defs.append("<clipPath id=\"").append(id).append("\"><path d=\"")
                            .append(e.getAttribute("android:pathData")).append("\"/></clipPath>");
                    out.append("<g clip-path=\"url(#").append(id).append(")\">");
                    clips++;
                    break;
            }
        }
        while (clips-- > 0) out.append("</g>");
        return out.toString();
    }

    private String group(Element e) {
        float px = num(e, "android:pivotX", 0), py = num(e, "android:pivotY", 0);
        return "<g transform=\"translate(" + (num(e, "android:translateX", 0) + px) + " "
                + (num(e, "android:translateY", 0) + py) + ") rotate("
                + num(e, "android:rotation", 0) + ") scale(" + num(e, "android:scaleX", 1) + " "
                + num(e, "android:scaleY", 1) + ") translate(" + (-px) + " " + (-py) + ")\">"
                + children(e) + "</g>";
    }

    private String path(Element e) {
        String data = e.getAttribute("android:pathData");
        if (data.startsWith("@")) return "";
        StringBuilder out = new StringBuilder("<path d=\"").append(data).append('"');
        paint(out, e, "fill");
        paint(out, e, "stroke");
        out.append(" stroke-width=\"").append(num(e, "android:strokeWidth", 0)).append('"');
        copy(out, e, "android:strokeLineCap", "stroke-linecap");
        copy(out, e, "android:strokeLineJoin", "stroke-linejoin");
        copy(out, e, "android:strokeMiterLimit", "stroke-miterlimit");
        if ("evenOdd".equals(e.getAttribute("android:fillType"))) {
            out.append(" fill-rule=\"evenodd\"");
        }
        return out.append("/>").toString();
    }

    private void paint(StringBuilder out, Element path, String kind) {
        String name = "android:" + kind + "Color";
        String value = path.getAttribute(name);
        float alpha = num(path, "android:" + kind + "Alpha", 1);
        for (Node n = path.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element && name.equals(((Element) n).getAttribute("name"))) {
                String id = gradient((Element) n);
                if (id != null) {
                    out.append(' ').append(kind).append("=\"url(#").append(id).append(")\" ")
                            .append(kind).append("-opacity=\"").append(alpha).append('"');
                    return;
                }
            }
        }
        if (value.isEmpty()) {
            out.append(' ').append(kind).append("=\"none\"");
            return;
        }
                long argb = tinted(argb(value));
        out.append(' ').append(kind).append("=\"").append(rgb(argb)).append("\" ")
                .append(kind).append("-opacity=\"")
                .append(alpha * (argb >>> 24) / 255f).append('"');
    }

    private String gradient(Element attr) {
        Element g = (Element) attr.getElementsByTagName("gradient").item(0);
        if (g == null) return null;
        String id = "g" + ids++;
        boolean radial = "radial".equals(g.getAttribute("android:type"));
        String tag = radial ? "radialGradient" : "linearGradient";
        defs.append('<').append(tag).append(" id=\"").append(id)
                .append("\" gradientUnits=\"userSpaceOnUse\"");
        if (radial) {
            copy(defs, g, "android:centerX", "cx");
            copy(defs, g, "android:centerY", "cy");
            copy(defs, g, "android:gradientRadius", "r");
        } else {
            copy(defs, g, "android:startX", "x1");
            copy(defs, g, "android:startY", "y1");
            copy(defs, g, "android:endX", "x2");
            copy(defs, g, "android:endY", "y2");
        }
        defs.append('>');
        org.w3c.dom.NodeList items = g.getElementsByTagName("item");
        for (int i = 0; i < items.getLength(); i++) {
            Element item = (Element) items.item(i);
            stop(num(item, "android:offset", 0), item.getAttribute("android:color"));
        }
        if (items.getLength() == 0) {
            stop(0, g.getAttribute("android:startColor"));
            if (g.hasAttribute("android:centerColor")) {
                stop(0.5f, g.getAttribute("android:centerColor"));
            }
            stop(1, g.getAttribute("android:endColor"));
        }
        defs.append("</").append(tag).append('>');
        return id;
    }

    private void stop(float offset, String color) {
        long argb = tinted(argb(color));
        defs.append("<stop offset=\"").append(offset).append("\" stop-color=\"")
                .append(rgb(argb)).append("\" stop-opacity=\"")
                .append((argb >>> 24) / 255f).append("\"/>");
    }

    private static String rgb(long argb) {
        return String.format("#%06x", argb & 0xFFFFFF);
    }

    private static long argb(String c) {
        if (c.equals("@android:color/white")) return 0xFFFFFFFFL;
        if (c.equals("@android:color/black")) return 0xFF000000L;
        if (c.equals("@android:color/transparent")) return 0;
        if (!c.matches("#([0-9a-fA-F]{3,4}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8})")) return 0xFF00C853L;
        String h = c.substring(1);
        if (h.length() < 6) h = h.replaceAll(".", "$0$0");
        if (h.length() == 6) h = "FF" + h;
        return Long.parseLong(h, 16);
    }

    private static float num(Element e, String name, float def) {
        String v = e.getAttribute(name).replaceAll("(dp|dip|px|sp)$", "");
        try {
            return Float.parseFloat(v);
        } catch (NumberFormatException ex) {
            return def;
        }
    }

    private static void copy(StringBuilder out, Element e, String from, String to) {
        String v = e.getAttribute(from);
        if (!v.isEmpty()) out.append(' ').append(to).append("=\"").append(v).append('"');
    }
    
    private long tinted(long color) {
        if (tint == null) return color;
        long t = argb(tint);
        long alpha = (color >>> 24) * (t >>> 24) / 255;
        return (alpha << 24) | (t & 0xFFFFFF);
    }
}