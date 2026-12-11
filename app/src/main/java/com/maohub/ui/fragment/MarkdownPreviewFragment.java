package com.maohub.ui.fragment;

import com.maohub.databinding.FragmentMarkdownPreviewBinding;

import android.os.Bundle;
import android.widget.TextView;

import com.maohub.R;
import com.maohub.inject.component.AppComponent;
import com.maohub.ui.activity.MarkdownEditorCallback;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.util.StringUtils;
import com.zzhoujay.richtext.RichText;


/**
 * Created by ThirtyDegreesRay on 2017/9/29 11:52:42
 */
//FIXME click link cause exception
public class MarkdownPreviewFragment extends BaseFragment{

    public static MarkdownPreviewFragment create(){
        MarkdownPreviewFragment fragment = new MarkdownPreviewFragment();
        return fragment;
    }

    TextView previewText;

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_markdown_preview;
    }

    @Override
    protected void setupFragmentComponent(AppComponent appComponent) {

    }

    @Override
    protected void initFragment(Bundle savedInstanceState) {
        previewText.setText(R.string.nothing_to_preview);
    }

    private MarkdownEditorCallback getMarkdownEditorCallback(){
        return (MarkdownEditorCallback) getActivity();
    }

    @Override
    public void onFragmentShowed() {
        super.onFragmentShowed();
        if(getMarkdownEditorCallback().isTextChanged()){
            if(StringUtils.isBlank(getMarkdownEditorCallback().getText())){
                previewText.setText(R.string.nothing_to_preview);
            }else{
                RichText.fromMarkdown(getMarkdownEditorCallback().getText()).into(previewText);
            }
        }
    }


    @Override
    protected void onBindViews(android.view.View root) {
        super.onBindViews(root);
        FragmentMarkdownPreviewBinding binding = FragmentMarkdownPreviewBinding.bind(root);
        previewText = binding.previewText;
    }
}
