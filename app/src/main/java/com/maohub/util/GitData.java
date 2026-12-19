package com.maohub.util;

import android.content.ContentResolver;
import android.net.Uri;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Response;
import io.reactivex.rxjava3.core.Observable;

public class GitData {

    private static final int MAX_FILE_SIZE = 5 * 1024 * 1024;

    public static <T> Observable<T> bodyOrError(Response<T> r) {
        return r.isSuccessful() ? Observable.just(r.body())
                : Observable.<T>error(new RuntimeException(r.message()));
    }

    public static String jsonString(ResponseBody rb, String... keys) {
        try {
            JSONObject o = new JSONObject(rb.string());
            for (int i = 0; i < keys.length - 1; i++) o = o.getJSONObject(keys[i]);
            return o.getString(keys[keys.length - 1]);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static RequestBody jsonBody(JSONObject o) {
        return RequestBody.create(MediaType.parse("application/json"), o.toString());
    }

    public static RequestBody blobBody(String base64) {
        try {
            return jsonBody(new JSONObject().put("content", base64).put("encoding", "base64"));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /** entries: {path, blobSha} */
    public static RequestBody treeBody(String baseTree, List<String[]> entries) {
        try {
            JSONArray tree = new JSONArray();
            for (String[] e : entries) {
                tree.put(new JSONObject().put("path", e[0]).put("mode", "100644")
                        .put("type", "blob").put("sha", e[1]));
            }
            return jsonBody(new JSONObject().put("base_tree", baseTree).put("tree", tree));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static RequestBody commitBody(String message, String tree, String parent) {
        try {
            return jsonBody(new JSONObject().put("message", message).put("tree", tree)
                    .put("parents", new JSONArray().put(parent)));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static RequestBody refBody(String sha) {
        try {
            return jsonBody(new JSONObject().put("sha", sha));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static String readBase64(ContentResolver resolver, Uri uri, String tooLargeMessage) {
        InputStream in = null;
        try {
            in = resolver.openInputStream(uri);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
                if (out.size() > MAX_FILE_SIZE) throw new RuntimeException(tooLargeMessage);
            }
            return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            try { if (in != null) in.close(); } catch (Exception ignored) { }
        }
    }
}