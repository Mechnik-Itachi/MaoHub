package com.maohub.ui.fragment;

import android.content.Context;
import android.graphics.BitmapFactory;
import android.graphics.Picture;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.PictureDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.format.Formatter;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;

import com.caverock.androidsvg.SVG;

import com.github.chrisbanes.photoview.PhotoView;

import com.maohub.AppConfig;
import com.maohub.AppData;
import com.maohub.R;
import com.maohub.http.RepoService;
import com.maohub.http.core.AppRetrofit;
import com.maohub.http.model.ContentsRequestModel;
import com.maohub.mvp.model.FileModel;
import com.maohub.ui.activity.MainActivity;
import com.maohub.ui.activity.ViewerActivity;
import com.maohub.ui.widget.CommitDialog;
import com.maohub.ui.widget.ProgressRing;
import com.maohub.util.AppOpener;
import com.maohub.util.AppUtils;
import com.maohub.util.GitHubHelper;
import com.maohub.util.StringUtils;

import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.schedulers.Schedulers;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/** Просмотр картинки: прогресс загрузки, зум, тап скрывает панели. */
public class ImageViewerFragment extends Fragment {

    private static final OkHttpClient CLIENT = new OkHttpClient();
    
    public static final String FILE_DELETED = "file_deleted";
    
    private String url, pageUrl, name, downloadName;
    private Call call;
    private File file;

    private PhotoView photo;
    private Toolbar toolbar;
    private TextView info, status;
    private ProgressRing ring;
    private View loading, error;

    /** Аргументы из extras ViewerActivity; null, если это не картинка. */
    @Nullable
    public static Bundle argsFrom(@NonNull Bundle extras) {
        Object type = extras.getSerializable("viewerType");
        String url, page, name, downloadName;
        if (type == ViewerActivity.ViewerType.Image) {
            url = page = extras.getString("imageUrl");
            String title = extras.getString("title");
            name = downloadName = title == null ? null : title.split("[?#]")[0];
        } else if (type == ViewerActivity.ViewerType.RepoFile) {
            FileModel model = extras.getParcelable("fileModel");
            if (model == null || !GitHubHelper.isImage(model.getName())) return null;
            page = model.getHtmlUrl();
            url = model.getDownloadUrl();
            if (StringUtils.isBlank(url) && !StringUtils.isBlank(page)) url = page + "?raw=true";
            name = downloadName = model.getName();
            String repo = extras.getString("repoName");
            if (!StringUtils.isBlank(repo)) downloadName = repo + "-" + name;
        } else {
            return null;
        }
        if (StringUtils.isBlank(url)) return null;
        Bundle args = new Bundle();
        args.putString("url", url);
        args.putString("pageUrl", StringUtils.isBlank(page) ? url : page);
        args.putString("name", name);
        args.putString("downloadName", downloadName);
        args.putBoolean("canDelete", extras.getBoolean("canDelete"));
        args.putParcelable("fileModel", extras.getParcelable("fileModel"));
        return args;
    }

    public static ImageViewerFragment create(@NonNull Bundle args) {
        ImageViewerFragment fragment = new ImageViewerFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.fragment_image_viewer, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        Bundle args = requireArguments();
        url = args.getString("url");
        pageUrl = args.getString("pageUrl");
        name = args.getString("name");
        downloadName = args.getString("downloadName");

        photo = view.findViewById(R.id.photo);
        toolbar = view.findViewById(R.id.image_toolbar);
        info = view.findViewById(R.id.image_info);
        status = view.findViewById(R.id.image_status);
        ring = view.findViewById(R.id.image_progress);
        loading = view.findViewById(R.id.image_loading);
        error = view.findViewById(R.id.image_error);

        toolbar.setTitle(name);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> close());
        toolbar.inflateMenu(R.menu.menu_image_viewer);
        toolbar.getMenu().findItem(R.id.action_delete_file).setVisible(args.getBoolean("canDelete"));
        toolbar.setOnMenuItemClickListener(this::onMenuClick);

        photo.setMaximumScale(10f);
        photo.setMediumScale(3f);
        photo.setOnViewTapListener((v, x, y) -> togglePanels());
        view.findViewById(R.id.image_retry).setOnClickListener(v -> load());

        setBottomBar(View.GONE);
        load();
    }

    @Override
    public void onDestroyView() {
        if (call != null) call.cancel();
        if (file != null) file.delete();
        setBottomBar(View.VISIBLE);
        super.onDestroyView();
    }

    private void setBottomBar(int visibility) {
        View bar = requireActivity().findViewById(R.id.bottom_bar);
        if (bar != null) bar.setVisibility(visibility);
    }

    private void close() {
        if (requireActivity() instanceof MainActivity) getParentFragmentManager().popBackStack();
        else requireActivity().finish();
    }

    private void togglePanels() {
        int visibility = toolbar.getVisibility() == View.VISIBLE ? View.INVISIBLE : View.VISIBLE;
        toolbar.setVisibility(visibility);
        info.setVisibility(visibility);
    }

    private void load() {
        error.setVisibility(View.GONE);
        loading.setVisibility(View.VISIBLE);
        ring.setProgress(-1);
        status.setText(null);

        Request.Builder request = new Request.Builder().url(url);
        Uri uri = Uri.parse(url);
        String host = uri.getHost(), token = AppData.INSTANCE.getAccessToken();
        // токен только на GitHub, чтобы не утёк на чужие серверы
        if ("https".equals(uri.getScheme()) && !StringUtils.isBlank(token)
                && ("github.com".equals(host) || "api.github.com".equals(host)
                || "raw.githubusercontent.com".equals(host))) {
            request.header("Authorization", token.startsWith("Basic") ? token : "token " + token);
        }

        View root = requireView();
        File target = new File(requireContext().getCacheDir(), "viewer_" + System.nanoTime());
        file = target;
        call = CLIENT.newCall(request.build());
        call.enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call c, @NonNull IOException e) {
                fail(root, c, e.getMessage());
            }

            @Override
            public void onResponse(@NonNull Call c, @NonNull Response response) {
                try (ResponseBody body = response.body()) {
                    if (!response.isSuccessful() || body == null) {
                        fail(root, c, "HTTP " + response.code());
                        return;
                    }
                    save(root, c, body, target);
                    String type = String.valueOf(body.contentType());
                    boolean svg = type.startsWith("image/svg")
                            || (name != null && name.toLowerCase().endsWith(".svg"));
                    if (svg) {
                        Drawable drawable = renderSvg(target);
                        post(root, c, () -> showSvg(drawable, target.length()));
                    } else {
                        post(root, c, () -> showBitmap(target));
                    }
                } catch (Exception e) {
                    fail(root, c, e.getMessage());
                }
            }
        });
    }

    private void save(View root, Call c, ResponseBody body, File target) throws IOException {
        long total = body.contentLength(), done = 0, shown = 0;
        byte[] buffer = new byte[16 * 1024];
        try (InputStream in = body.byteStream(); OutputStream out = new FileOutputStream(target)) {
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
                done += read;
                long now = System.currentTimeMillis();
                if (now - shown < 100 && done != total) continue;
                shown = now;
                long current = done;
                post(root, c, () -> showProgress(current, total));
            }
        }
    }

    private static Drawable renderSvg(File source) throws Exception {
        try (InputStream in = new FileInputStream(source)) {
            SVG svg = SVG.getFromInputStream(in);
            RectF box = svg.getDocumentViewBox();
            float width = svg.getDocumentWidth(), height = svg.getDocumentHeight();
            if (width <= 0 || height <= 0) {
                width = box != null ? box.width() : 1024;
                height = box != null ? box.height() : 1024;
            }
            if (box == null) svg.setDocumentViewBox(0, 0, width, height);
            svg.setDocumentWidth("100%");
            svg.setDocumentHeight("100%");
            Picture picture = svg.renderToPicture((int) Math.ceil(width), (int) Math.ceil(height));
            return new PictureDrawable(picture);
        }
    }

    /** Выполняет на главном потоке, если экран жив и загрузка та же. */
    private void post(View root, Call c, Runnable action) {
        root.post(() -> {
            if (getView() == root && call == c) action.run();
        });
    }

    private void fail(View root, Call c, String message) {
        post(root, c, () -> showError(message));
    }

    private void showProgress(long done, long total) {
        String loaded = Formatter.formatShortFileSize(requireContext(), done);
        if (total > 0) {
            ring.setProgress((int) (done * 100 / total));
            loaded += " / " + Formatter.formatShortFileSize(requireContext(), total);
        }
        status.setText(loaded);
    }

    private void showSvg(Drawable drawable, long size) {
        // векторный слой перерисовывается при зуме без потери чёткости
        photo.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        photo.setImageDrawable(drawable);
        showLoaded("SVG", size);
    }

    private void showBitmap(File source) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(source.getPath(), bounds);
        Glide.with(this)
                .load(source)
                .placeholder((Drawable) null)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .skipMemoryCache(true)
                .downsample(DownsampleStrategy.AT_MOST)
                .override(4096)
                .listener(new RequestListener<Drawable>() {
                    @Override
                    public boolean onLoadFailed(@Nullable GlideException e, Object model,
                                                Target<Drawable> target, boolean first) {
                        showError(getString(R.string.image_load_failed));
                        return false;
                    }

                    @Override
                    public boolean onResourceReady(Drawable resource, Object model,
                                                   Target<Drawable> target, DataSource from,
                                                   boolean first) {
                        showLoaded(bounds.outWidth + " × " + bounds.outHeight, source.length());
                        return false;
                    }
                })
                .into(photo);
    }

    private void showLoaded(String what, long size) {
        loading.setVisibility(View.GONE);
        info.setText(what + " · " + Formatter.formatShortFileSize(requireContext(), size));
    }

    private void showError(String message) {
        loading.setVisibility(View.GONE);
        error.setVisibility(View.VISIBLE);
        ((TextView) error.findViewById(R.id.image_error_text)).setText(
                StringUtils.isBlank(message) ? getString(R.string.image_load_failed) : message);
    }

    private boolean onMenuClick(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_share) {
            AppOpener.shareText(requireActivity(), pageUrl);
        } else if (id == R.id.action_download) {
            AppOpener.startDownload(requireActivity(), url, downloadName);
        } else if (id == R.id.action_open_in_browser) {
            AppOpener.openInCustomTabsOrBrowser(requireActivity(), pageUrl);
        } else if (id == R.id.action_copy_url) {
            AppUtils.copyToClipboard(requireActivity(), pageUrl);
        } else if (id == R.id.action_delete_file) {
            confirmDelete();
        } else {
            return false;
        }
        return true;
    }
    
    private void confirmDelete() {
        FileModel model = requireArguments().getParcelable("fileModel");
        new CommitDialog(requireActivity(), R.string.delete_file,
                getString(R.string.delete_file_confirm) + "\n" + model.getPath(),
                "Delete " + model.getName(),
                R.string.delete, message -> delete(model, message)).show();
    }
    
    private void delete(FileModel model, String message) {
        Uri uri = Uri.parse(model.getUrl());
        Context context = requireContext().getApplicationContext();
        AppRetrofit.INSTANCE
                .getRetrofit(AppConfig.GITHUB_API_BASE_URL, AppData.INSTANCE.getAccessToken())
                .create(RepoService.class)
                .deleteFile(uri.getPathSegments().get(1), uri.getPathSegments().get(2),
                        Uri.encode(model.getPath(), "/"),
                        ContentsRequestModel.forDelete(message, model.getSha(),
                                uri.getQueryParameter("ref")))
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(response -> {
                    if (!response.isSuccessful()) {
                        Toast.makeText(context, "HTTP " + response.code(), Toast.LENGTH_LONG).show();
                        return;
                    }
                    Toast.makeText(context, R.string.delete_success, Toast.LENGTH_SHORT).show();
                    if (!isAdded()) return;
                    requireActivity().getSupportFragmentManager()
                            .setFragmentResult(FILE_DELETED, new Bundle());
                    if (!getParentFragmentManager().isStateSaved()) close();
                }, e -> Toast.makeText(context, e.getMessage(), Toast.LENGTH_LONG).show());
    }
}
