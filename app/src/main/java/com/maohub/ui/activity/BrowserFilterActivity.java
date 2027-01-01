

package com.maohub.ui.activity;

import com.maohub.ui.Screens;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.maohub.AppData;
import com.maohub.util.AppOpener;

/**
 * Created by ThirtyDegreesRay on 2017/10/19 17:31:18
 */

public class BrowserFilterActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(AppData.INSTANCE.getLoggedUser() != null){
            startActivity(new Intent(this, MainActivity.class)
                    .setData(getIntent().getData()));
        } else {
            Intent intent = new Intent(this, SplashActivity.class);
            intent.setData(getIntent().getData());
            startActivity(intent);
        }
        finish();
    }

    public static void handleBrowserUri(@NonNull Activity activity, @NonNull Uri uri){
        if (uri.toString().equals("trending")){
            Screens.trending(activity);
        } else if (uri.toString().equals("search")){
            Screens.search(activity);
        } else {
            AppOpener.launchUrl(activity, uri);
        }
    }

}
