

package com.maohub.ui.activity;

import com.maohub.databinding.ActivityLoginNewBinding;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import com.maohub.R;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerActivityComponent;
import com.maohub.inject.module.ActivityModule;
import com.maohub.mvp.contract.ILoginContract;
import com.maohub.mvp.model.BasicToken;
import com.maohub.mvp.presenter.LoginPresenter;
import com.maohub.ui.activity.base.BaseActivity;
import com.maohub.util.AppOpener;
import com.maohub.util.StringUtils;
import com.maohub.util.ViewUtils;
import com.unstoppable.submitbuttonview.SubmitButton;

import es.dmoral.toasty.Toasty;

/**
 * Created on 2017/7/12.
 *
 * @author ThirtyDegreesRay
 */

public class LoginActivity extends BaseActivity<LoginPresenter>
        implements ILoginContract.View {

    private final String TAG = LoginActivity.class.getSimpleName();

    SubmitButton loginBn;

//    private String userName;
//    private String password;

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        mPresenter.handleOauth(intent);
        setIntent(null);
    }

    @Override
    public void onGetTokenSuccess(BasicToken basicToken) {
        loginBn.doResult(true);
        mPresenter.getUserInfo(basicToken);
    }

    @Override
    public void onGetTokenError(String errorMsg) {
        loginBn.doResult(false);
        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                loginBn.reset();
                loginBn.setEnabled(true);
            }
        }, 1000);

        Toasty.error(getApplicationContext(), errorMsg).show();
    }

    @Override
    public void onLoginComplete() {
        delayFinish();
        startActivity(new Intent(getActivity(), MainActivity.class));
    }

    /**
     * 依赖注入的入口
     *
     * @param appComponent appComponent
     */
    @Override
    protected void setupActivityComponent(AppComponent appComponent) {
        DaggerActivityComponent.builder()
                .appComponent(appComponent)
                .activityModule(new ActivityModule(getActivity()))
                .build()
                .inject(this);
    }

    /**
     * 获取ContentView id
     *
     * @return
     */
    @Override
    protected int getContentView() {
        return R.layout.activity_login_new;
    }

    /**
     * 初始化view
     *
     * @param savedInstanceState
     */
    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
//        loginBn.setOnResultEndListener(new SubmitButton.OnResultEndListener() {
//            @Override
//            public void onResultEnd() {
//
//            }
//        });


//        passwordEt.setOnEditorActionListener(new TextView.OnEditorActionListener() {
//            @Override
//            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
//                if(actionId == EditorInfo.IME_ACTION_SEND
//                        || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER &&
//                        event.getAction() == KeyEvent.ACTION_DOWN)){
//                    if(loginBn.isEnabled())
//                        ViewUtils.virtualClick(loginBn);
//                }
//                return false;
//            }
//        });

    }


    public void onOauthLoginClick(){
        AppOpener.openInCustomTabsOrBrowser(getActivity(), mPresenter.getOAuth2Url());
    }

//    public void onLoginClick(){
//        if(loginCheck()){
//            loginBn.setEnabled(false);
//            mPresenter.basicLogin(userName, password);
//        }else{
//            loginBn.reset();
//        }
//    }

//    private boolean loginCheck(){
//        boolean valid = true;
//        userName = userNameEt.getText().toString();
//        password = passwordEt.getText().toString();
//        if(StringUtils.isBlank(userName)){
//            valid = false;
//            userNameLayout.setError(getString(R.string.user_name_warning));
//        }else{
//            userNameLayout.setErrorEnabled(false);
//        }
//        if(StringUtils.isBlank(password)){
//            valid = false;
//            passwordLayout.setError(getString(R.string.password_warning));
//        }else{
//            passwordLayout.setErrorEnabled(false);
//        }
//        return valid;
//    }

    @Override
    protected void onBindViews() {
        super.onBindViews();
        ActivityLoginNewBinding binding = ActivityLoginNewBinding.bind(((android.view.ViewGroup) findViewById(android.R.id.content)).getChildAt(0));
        loginBn = binding.loginBn;
        binding.loginBn.setOnClickListener(v -> onOauthLoginClick());
    }
}
