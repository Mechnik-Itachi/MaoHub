package com.maohub.ui.activity;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.maohub.ui.fragment.ImageViewerFragment;

/** Просмотрщик картинок поверх редактора, чтобы не закрывать его. */
public class ImageViewerActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        View content = findViewById(android.R.id.content);
        content.setBackgroundColor(0xFF000000);
        ViewCompat.setOnApplyWindowInsetsListener(content, (v, insets) -> {
            androidx.core.graphics.Insets bars =
                    insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        if (state == null) {
            getSupportFragmentManager().beginTransaction()
                    .add(android.R.id.content, ImageViewerFragment.create(getIntent().getExtras()))
                    .commit();
        }
    }
}
